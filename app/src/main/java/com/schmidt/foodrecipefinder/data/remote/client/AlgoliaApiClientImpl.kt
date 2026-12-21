package com.schmidt.foodrecipefinder.data.remote.client

import com.algolia.client.api.SearchClient
import com.algolia.client.configuration.ClientOptions
import com.algolia.client.model.search.Hit
import com.algolia.client.model.search.SearchParamsObject
import com.schmidt.foodrecipefinder.data.remote.config.AlgoliaConfig
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaRecipeDto
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaSearchResponseDto
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * [AlgoliaApiClient] backed by Algolia's official Kotlin [SearchClient], which handles
 * hosts, auth headers, retries and failover.
 *
 * @param clientOptions Passed to [SearchClient]; lets tests inject a mock Ktor engine.
 */
class AlgoliaApiClientImpl(
    private val config: AlgoliaConfig,
    clientOptions: ClientOptions = ClientOptions()
) : AlgoliaApiClient {

    // SearchClient rejects blank credentials, so it only exists when the app is configured.
    private val searchClient: SearchClient? =
        if (config.isConfigured) {
            SearchClient(appId = config.applicationId, apiKey = config.apiKey, options = clientOptions)
        } else {
            null
        }

    override suspend fun searchRecipes(
        query: String,
        ingredientIds: List<String>,
        categoryIds: List<String>,
        page: Int,
        hitsPerPage: Int
    ): AlgoliaSearchResponseDto<AlgoliaRecipeDto> {
        // Unconfigured client returns an empty response rather than crashing.
        val client = searchClient ?: return AlgoliaSearchResponseDto()

        val response = client.searchSingleIndex(
            indexName = config.indexName,
            searchParams = SearchParamsObject(
                query = query,
                filters = AlgoliaRecipeFilters.build(ingredientIds, categoryIds),
                page = page,
                hitsPerPage = hitsPerPage
            )
        )

        return AlgoliaSearchResponseDto(
            hits = response.hits.map { it.toRecipeDto() },
            page = response.page ?: page,
            nbPages = response.nbPages ?: 0,
            nbHits = response.nbHits ?: 0,
            hitsPerPage = response.hitsPerPage ?: hitsPerPage
        )
    }

    override suspend fun getRecipeById(objectId: String): AlgoliaRecipeDto? {
        val client = searchClient ?: return null

        return runCatching {
            client.getObject(indexName = config.indexName, objectID = objectId)
        }.getOrNull()?.let { record ->
            json.decodeFromJsonElement(AlgoliaRecipeDto.serializer(), JsonObject(record))
        }
    }

    // Hit.additionalProperties excludes objectID, so it must be added back before decoding.
    private fun Hit.toRecipeDto(): AlgoliaRecipeDto {
        val fields: Map<String, JsonElement> =
            additionalProperties.orEmpty() + ("objectID" to JsonPrimitive(objectID))
        return json.decodeFromJsonElement(AlgoliaRecipeDto.serializer(), JsonObject(fields))
    }

    private companion object {
        val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }
    }
}
