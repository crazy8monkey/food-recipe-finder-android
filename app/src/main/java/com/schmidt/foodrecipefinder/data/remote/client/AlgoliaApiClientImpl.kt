package com.schmidt.foodrecipefinder.data.remote.client

import com.algolia.client.api.SearchClient
import com.algolia.client.configuration.ClientOptions
import com.algolia.client.exception.AlgoliaApiException
import com.algolia.client.model.search.Hit
import com.algolia.client.model.search.SearchParamsObject
import com.schmidt.foodrecipefinder.data.remote.config.AlgoliaConfig
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaCategoryDto
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaIngredientDto
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaRecipeDto
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaSearchResponseDto
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * [AlgoliaApiClient] backed by Algolia's official Kotlin SDK ([SearchClient]), which handles
 * hosts, auth headers, retries and host failover.
 *
 * Credentials are fetched at runtime via [configProvider] (in the app:
 * `ApiClient.mobileApi.getAlgoliaConfig()`), not stored in the app. The config is fetched on
 * first use and cached with its [SearchClient] until shortly before its `expires_at`. If Algolia
 * rejects the key anyway (401/403, e.g. rotated on the backend), the config is fetched again and
 * the request retried once.
 *
 * @param clientOptions Passed to [SearchClient]; lets tests inject a mock Ktor engine.
 * @param clock Current Unix time in seconds; injectable for tests.
 */
class AlgoliaApiClientImpl(
    private val configProvider: suspend () -> AlgoliaConfig,
    private val clientOptions: ClientOptions = ClientOptions(),
    private val clock: () -> Long = { System.currentTimeMillis() / 1000 }
) : AlgoliaApiClient {

    private val clientMutex = Mutex()
    private var cached: Pair<AlgoliaConfig, SearchClient>? = null

    override suspend fun searchRecipes(
        query: String,
        ingredientIds: List<String>,
        categoryIds: List<String>,
        page: Int,
        hitsPerPage: Int
    ): AlgoliaSearchResponseDto<AlgoliaRecipeDto> {
        return withSearchClient { client, config ->
            val response = client.searchSingleIndex(
                indexName = config.indexName,
                searchParams = SearchParamsObject(
                    query = query,
                    filters = AlgoliaRecipeFilters.build(ingredientIds, categoryIds),
                    page = page,
                    hitsPerPage = hitsPerPage
                )
            )

            AlgoliaSearchResponseDto(
                hits = response.hits.map { it.decode(AlgoliaRecipeDto.serializer()) },
                page = response.page ?: page,
                nbPages = response.nbPages ?: 0,
                nbHits = response.nbHits ?: 0,
                hitsPerPage = response.hitsPerPage ?: hitsPerPage
            )
        } ?: AlgoliaSearchResponseDto() // Backend returned no usable credentials.
    }

    override suspend fun searchIngredients(query: String, hitsPerPage: Int): List<AlgoliaIngredientDto> =
        withSearchClient { client, config ->
            client.searchSingleIndex(
                indexName = config.ingredientsIndexName,
                searchParams = SearchParamsObject(query = query, hitsPerPage = hitsPerPage)
            ).hits.map { it.decode(AlgoliaIngredientDto.serializer()) }
        }.orEmpty()

    override suspend fun getAllCategories(): List<AlgoliaCategoryDto> =
        fetchAll(AlgoliaCategoryDto.serializer()) { it.categoriesIndexName }

    /**
     * Reads every record of a small lookup index by paging through an empty-query search.
     *
     * Uses search rather than `browse` because mobile keys are search-only and have no `browse`
     * ACL. Search is capped by the index's `paginationLimitedTo` setting (1,000 hits by default).
     */
    private suspend fun <T> fetchAll(
        serializer: KSerializer<T>,
        indexName: (AlgoliaConfig) -> String
    ): List<T> = withSearchClient { client, config ->
        val results = mutableListOf<T>()
        var page = 0
        do {
            val response = client.searchSingleIndex(
                indexName = indexName(config),
                searchParams = SearchParamsObject(query = "", page = page, hitsPerPage = MAX_HITS_PER_PAGE)
            )
            response.hits.mapTo(results) { it.decode(serializer) }
            page++
        } while (page < (response.nbPages ?: 0) && response.hits.isNotEmpty())
        results
    }.orEmpty()

    /**
     * Runs [block] with a [SearchClient] for the current config, or returns `null` when the
     * backend provided no usable credentials. Retries once with a fresh config if Algolia
     * rejects the key.
     */
    private suspend fun <T> withSearchClient(block: suspend (SearchClient, AlgoliaConfig) -> T): T? {
        val (config, client) = searchClient(forceRefresh = false) ?: return null
        return try {
            block(client, config)
        } catch (e: AlgoliaApiException) {
            if (e.httpErrorCode !in KEY_REJECTED_CODES) throw e
            val (freshConfig, freshClient) = searchClient(forceRefresh = true) ?: throw e
            block(freshClient, freshConfig)
        }
    }

    private suspend fun searchClient(forceRefresh: Boolean): Pair<AlgoliaConfig, SearchClient>? =
        // The mutex makes concurrent first calls share a single backend request.
        clientMutex.withLock {
            cached?.takeIf { !forceRefresh && !it.first.isExpired(clock()) }?.let { return@withLock it }

            val config = configProvider().takeIf { it.isConfigured }
            // SearchClient rejects blank credentials, so only build one for a usable config.
            val fresh = config?.let {
                it to SearchClient(appId = it.applicationId, apiKey = it.apiKey, options = clientOptions)
            }
            cached = fresh
            fresh
        }

    // Hit.additionalProperties excludes objectID, so it must be added back before decoding.
    private fun <T> Hit.decode(serializer: KSerializer<T>): T {
        val fields: Map<String, JsonElement> =
            additionalProperties.orEmpty() + ("objectID" to JsonPrimitive(objectID))
        return json.decodeFromJsonElement(serializer, JsonObject(fields))
    }

    private companion object {
        /** Algolia's maximum page size. */
        const val MAX_HITS_PER_PAGE = 1000

        /** Algolia returns these when a key is invalid, expired, or lacks permission. */
        val KEY_REJECTED_CODES = setOf(401, 403)

        val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }
    }
}
