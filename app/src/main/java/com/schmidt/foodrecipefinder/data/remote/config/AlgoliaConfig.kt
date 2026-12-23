package com.schmidt.foodrecipefinder.data.remote.config

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Algolia connection settings, served by the backend at `GET mobile/algolia`
 * (see [com.schmidt.foodrecipefinder.data.remote.api.MobileApi]):
 *
 * ```json
 * {
 *   "app_id": "...",
 *   "search_api_key": "<secured search key>",
 *   "indices": { "recipes": "...", "ingredients": "...", "categories": "..." },
 *   "expires_at": 1767225600
 * }
 * ```
 *
 * The keys are not stored in the app; they're fetched at runtime so the backend can rotate
 * them without an app update. [expiresAtEpochSeconds] is Unix time in seconds.
 */
@Serializable
data class AlgoliaConfig(
    @SerialName("app_id") val applicationId: String = "",
    @SerialName("search_api_key") val apiKey: String = "",
    @SerialName("indices") val indices: Indices = Indices(),
    @SerialName("expires_at") val expiresAtEpochSeconds: Long? = null
) {
    @Serializable
    data class Indices(
        @SerialName("recipes") val recipes: String = DEFAULT_INDEX_NAME,
        @SerialName("ingredients") val ingredients: String = DEFAULT_INGREDIENTS_INDEX_NAME,
        @SerialName("categories") val categories: String = DEFAULT_CATEGORIES_INDEX_NAME
    )

    val indexName: String get() = indices.recipes
    val ingredientsIndexName: String get() = indices.ingredients
    val categoriesIndexName: String get() = indices.categories

    val isConfigured: Boolean
        get() = applicationId.isNotBlank() && apiKey.isNotBlank()

    /** True when the key expires within [skewSeconds], so it's refreshed slightly early. */
    fun isExpired(nowEpochSeconds: Long, skewSeconds: Long = EXPIRY_SKEW_SECONDS): Boolean =
        expiresAtEpochSeconds != null && nowEpochSeconds + skewSeconds >= expiresAtEpochSeconds

    // Never log the key.
    override fun toString(): String =
        "AlgoliaConfig(applicationId=$applicationId, apiKey=***, indices=$indices, " +
            "expiresAt=$expiresAtEpochSeconds)"

    companion object {
        const val DEFAULT_INDEX_NAME = "recipes"
        const val DEFAULT_INGREDIENTS_INDEX_NAME = "ingredients"
        const val DEFAULT_CATEGORIES_INDEX_NAME = "categories"
        const val EXPIRY_SKEW_SECONDS = 60L
    }
}
