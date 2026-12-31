package com.schmidt.foodrecipefinder.data.remote.client

import com.algolia.client.configuration.ClientOptions
import com.schmidt.foodrecipefinder.data.remote.config.AlgoliaConfig
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** Recipe search with first-page defaults, so each test only spells out what it checks. */
private suspend fun AlgoliaApiClient.search(
    query: String = "",
    ingredientIds: List<String> = emptyList(),
    categoryIds: List<String> = emptyList(),
    page: Int = 0,
    hitsPerPage: Int = 20,
) = searchRecipes(query, ingredientIds, categoryIds, page, hitsPerPage)

class AlgoliaApiClientImplTest {

    private val testConfig = AlgoliaConfig(applicationId = "TEST_APP_ID", apiKey = "TEST_API_KEY")

    /** Routes the Algolia SDK's HTTP calls to [handler]. */
    private fun mockOptions(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        ClientOptions(engine = MockEngine(handler))

    /** A search response containing every field the SDK requires. */
    private fun MockRequestHandleScope.searchResponse(hits: String = "", page: Int = 0, nbPages: Int = 1) = respond(
        content = """
            {"hits": [$hits], "page": $page, "nbPages": $nbPages, "nbHits": 0, "hitsPerPage": 20,
             "processingTimeMS": 1, "query": "", "params": ""}
        """.trimIndent(),
        status = HttpStatusCode.OK,
        headers = headersOf(HttpHeaders.ContentType, "application/json")
    )

    private fun HttpRequestData.jsonBody(field: String): String? =
        Json.parseToJsonElement(kotlinx.coroutines.runBlocking { body.toByteArray() }.decodeToString())
            .jsonObject[field]?.jsonPrimitive?.content

    @Test
    fun `backend without usable credentials returns empty search response without calling Algolia`() = runTest {
        var requests = 0
        val client = AlgoliaApiClientImpl(
            configProvider = { AlgoliaConfig() },
            clientOptions = mockOptions { requests++; searchResponse() }
        )

        val response = client.search(query = "pizza")

        assertEquals(0, response.hits.size)
        assertEquals(0, requests)
    }

    @Test
    fun `searchRecipes uses fetched config, sends filters, and parses response`() = runTest {
        var capturedHost: String? = null
        var capturedPath: String? = null
        var capturedAppId: String? = null
        var capturedApiKey: String? = null
        var capturedFilters: String? = null

        val client = AlgoliaApiClientImpl(
            configProvider = { testConfig },
            clientOptions = mockOptions { request ->
                capturedHost = request.url.host
                capturedPath = request.url.encodedPath
                capturedAppId = request.headers["X-Algolia-Application-Id"]
                capturedApiKey = request.headers["X-Algolia-API-Key"]
                capturedFilters = request.jsonBody("filters")
                searchResponse(
                    // Dimensions are floats in the live index (e.g. 640.0).
                    """{"objectID": "rec-99", "name": "Margherita Pizza", "image_width": 640.0, "image_height": 480.0, "ingredientIds": [101, "103"], "categoryIds": [7]}"""
                )
            }
        )

        val response = client.search(
            query = "pizza",
            ingredientIds = listOf("101", "103"),
            categoryIds = listOf("7", "9")
        )

        assertEquals("TEST_APP_ID-dsn.algolia.net", capturedHost)
        assertEquals("/1/indexes/recipes/query", capturedPath)
        assertEquals("TEST_APP_ID", capturedAppId)
        assertEquals("TEST_API_KEY", capturedApiKey)
        assertEquals("ingredientIds:101 AND ingredientIds:103 AND (categoryIds:7 OR categoryIds:9)", capturedFilters)
        val hit = response.hits.single()
        assertEquals("rec-99", hit.objectId)
        assertEquals("Margherita Pizza", hit.name)
        assertEquals(640, hit.imageWidth)
        assertEquals(480, hit.imageHeight)
        assertEquals(listOf("101", "103"), hit.ingredientIds)
        assertEquals(listOf("7"), hit.categoryIds)
    }

    @Test
    fun `config is fetched once and reused across requests`() = runTest {
        var configFetches = 0
        val client = AlgoliaApiClientImpl(
            configProvider = { configFetches++; testConfig },
            clientOptions = mockOptions { searchResponse() }
        )

        client.search(query = "a")
        client.search(query = "b")

        assertEquals(1, configFetches)
    }

    @Test
    fun `rejected key refetches config and retries once`() = runTest {
        var configFetches = 0
        val usedKeys = mutableListOf<String?>()

        val client = AlgoliaApiClientImpl(
            configProvider = {
                configFetches++
                testConfig.copy(apiKey = if (configFetches == 1) "OLD_KEY" else "NEW_KEY")
            },
            clientOptions = mockOptions { request ->
                val key = request.headers["X-Algolia-API-Key"]
                usedKeys += key
                if (key == "OLD_KEY") {
                    respond(
                        """{"message":"Invalid API key","status":403}""",
                        HttpStatusCode.Forbidden,
                        headersOf(HttpHeaders.ContentType, "application/json")
                    )
                } else {
                    searchResponse()
                }
            }
        )

        val response = client.search(query = "pizza")

        assertEquals(0, response.nbHits)
        assertEquals(2, configFetches)
        assertEquals(listOf("OLD_KEY", "NEW_KEY"), usedKeys)
    }

    @Test
    fun `config deserializes the real mobile-algolia response and hides the key`() {
        val json = Json { ignoreUnknownKeys = true }

        // Same shape as GET mobile/algolia returns.
        val config = json.decodeFromString<AlgoliaConfig>(
            """
            {
              "app_id": "APP",
              "search_api_key": "SECRET",
              "indices": {"recipes": "recipes_prod", "ingredients": "ingredients_prod", "categories": "categories_prod"},
              "expires_at": 1767225600
            }
            """.trimIndent()
        )

        assertEquals("APP", config.applicationId)
        assertEquals("SECRET", config.apiKey)
        assertEquals("recipes_prod", config.indexName)
        assertEquals("ingredients_prod", config.ingredientsIndexName)
        assertEquals("categories_prod", config.categoriesIndexName)
        assertEquals(1767225600L, config.expiresAtEpochSeconds)
        assertFalse("SECRET" in config.toString())
    }

    @Test
    fun `expired config is refetched before the next request`() = runTest {
        var now = 1_000L
        var configFetches = 0
        val client = AlgoliaApiClientImpl(
            configProvider = { configFetches++; testConfig.copy(expiresAtEpochSeconds = now + 3_600) },
            clientOptions = mockOptions { searchResponse() },
            clock = { now }
        )

        client.search(query = "a")
        client.search(query = "b")
        assertEquals(1, configFetches)

        // Within the 60s skew of expires_at -> a new key is fetched first.
        now += 3_550
        client.search(query = "c")
        assertEquals(2, configFetches)
    }

    @Test
    fun `getAllCategories pages through the categories index`() = runTest {
        val requestedPaths = mutableListOf<String>()
        val requestedPages = mutableListOf<Int>()

        val client = AlgoliaApiClientImpl(
            configProvider = { testConfig },
            clientOptions = mockOptions { request ->
                requestedPaths += request.url.encodedPath
                val page = request.jsonBody("page")?.toInt() ?: 0
                requestedPages += page
                val hits = if (page == 0) {
                    """{"objectID": "1", "name": "Breakfast"}, {"objectID": "2", "name": "Dinner"}"""
                } else {
                    """{"objectID": "3", "name": "Dessert"}"""
                }
                searchResponse(hits, page = page, nbPages = 2)
            }
        )

        val categories = client.getAllCategories()

        assertEquals(listOf("1", "2", "3"), categories.map { it.objectId })
        assertEquals(listOf("Breakfast", "Dinner", "Dessert"), categories.map { it.name })
        assertEquals(listOf(0, 1), requestedPages)
        assertEquals(List(2) { "/1/indexes/categories/query" }, requestedPaths)
    }

    @Test
    fun `lookups return empty lists without usable credentials`() = runTest {
        val client = AlgoliaApiClientImpl(configProvider = { AlgoliaConfig() })

        assertEquals(emptyList<Any>(), client.getAllCategories())
        assertEquals(emptyList<Any>(), client.searchIngredients("gar", hitsPerPage = 10))
    }

    @Test
    fun `searchIngredients queries the ingredients index with the typed text`() = runTest {
        var requestedPath: String? = null
        var sentQuery: String? = null
        var sentHitsPerPage: String? = null
        val client = AlgoliaApiClientImpl(
            configProvider = { testConfig },
            clientOptions = mockOptions { request ->
                requestedPath = request.url.encodedPath
                sentQuery = request.jsonBody("query")
                sentHitsPerPage = request.jsonBody("hitsPerPage")
                searchResponse("""{"objectID": "g", "name": "Garlic"}, {"objectID": "gp", "name": "Garlic Powder"}""")
            }
        )

        val results = client.searchIngredients("garlc", hitsPerPage = 8)

        assertEquals("/1/indexes/ingredients/query", requestedPath)
        assertEquals("garlc", sentQuery)
        assertEquals("8", sentHitsPerPage)
        assertEquals(listOf("g", "gp"), results.map { it.objectId })
    }
}
