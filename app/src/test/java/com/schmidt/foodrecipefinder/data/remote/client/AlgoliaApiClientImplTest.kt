package com.schmidt.foodrecipefinder.data.remote.client

import com.algolia.client.configuration.ClientOptions
import com.schmidt.foodrecipefinder.data.remote.config.AlgoliaConfig
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AlgoliaApiClientImplTest {

    @Test
    fun `unconfigured client returns empty search response without making network calls`() = runTest {
        val client = AlgoliaApiClientImpl(config = AlgoliaConfig(applicationId = "", apiKey = ""))

        val response = client.searchRecipes(query = "pizza")

        assertEquals(0, response.hits.size)
        assertEquals(0, response.nbHits)
    }

    @Test
    fun `unconfigured client returns null for getRecipeById`() = runTest {
        val client = AlgoliaApiClientImpl(config = AlgoliaConfig(applicationId = "", apiKey = ""))

        val recipe = client.getRecipeById(objectId = "123")

        assertNull(recipe)
    }

    @Test
    fun `searchRecipes sends correct Algolia headers and parses JSON response`() = runTest {
        var capturedAppId: String? = null
        var capturedApiKey: String? = null
        var capturedBody: String? = null

        val mockEngine = MockEngine { request ->
            capturedAppId = request.headers["X-Algolia-Application-Id"]
            capturedApiKey = request.headers["X-Algolia-API-Key"]
            capturedBody = request.body.toByteArray().decodeToString()

            val responseJson = """
                {
                    "hits": [
                        {
                            "objectID": "rec-99",
                            "name": "Margherita Pizza",
                            "url": "https://example.com/pizza",
                            "image": "https://example.com/pizza.jpg",
                            "attribution": "Example Kitchen",
                            "image_width": 800,
                            "image_height": 600,
                            "ingredientIds": [101, "102", 103],
                            "categoryIds": [7]
                        }
                    ],
                    "page": 0,
                    "nbPages": 1,
                    "nbHits": 1,
                    "hitsPerPage": 20,
                    "processingTimeMS": 1,
                    "query": "pizza",
                    "params": "query=pizza"
                }
            """.trimIndent()

            respond(
                content = responseJson,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val config = AlgoliaConfig(applicationId = "TEST_APP_ID", apiKey = "TEST_API_KEY", indexName = "recipes")
        val client = AlgoliaApiClientImpl(config = config, clientOptions = ClientOptions(engine = mockEngine))

        val response = client.searchRecipes(
            query = "pizza",
            ingredientIds = listOf("101", "103"),
            categoryIds = listOf("7", "9")
        )

        assertEquals("TEST_APP_ID", capturedAppId)
        assertEquals("TEST_API_KEY", capturedApiKey)
        val sentFilters = Json.parseToJsonElement(capturedBody!!).jsonObject["filters"]?.jsonPrimitive?.content
        assertEquals(
            "ingredientIds:101 AND ingredientIds:103 AND (categoryIds:7 OR categoryIds:9)",
            sentFilters
        )
        assertEquals(1, response.hits.size)
        assertEquals("rec-99", response.hits[0].objectId)
        val hit = response.hits[0]
        assertEquals("Margherita Pizza", hit.name)
        assertEquals("https://example.com/pizza", hit.url)
        assertEquals("https://example.com/pizza.jpg", hit.image)
        assertEquals("Example Kitchen", hit.attribution)
        assertEquals(800, hit.imageWidth)
        assertEquals(600, hit.imageHeight)
        // Numeric and string IDs are both normalized to strings
        assertEquals(listOf("101", "102", "103"), hit.ingredientIds)
        assertEquals(listOf("7"), hit.categoryIds)
    }
}
