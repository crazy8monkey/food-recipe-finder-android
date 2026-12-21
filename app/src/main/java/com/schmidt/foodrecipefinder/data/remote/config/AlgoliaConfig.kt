package com.schmidt.foodrecipefinder.data.remote.config

import com.schmidt.foodrecipefinder.BuildConfig

/**
 * Algolia connection settings.
 *
 * Credentials come from [BuildConfig], which the Secrets Gradle Plugin generates from the
 * git-ignored `secrets.properties` (falling back to `local.defaults.properties`).
 */
data class AlgoliaConfig(
    val applicationId: String = BuildConfig.APP_ID,
    val apiKey: String = BuildConfig.APP_KEY,
    val indexName: String = DEFAULT_INDEX_NAME
) {
    val isConfigured: Boolean
        get() = applicationId.isNotBlank() && apiKey.isNotBlank()

    companion object {
        const val DEFAULT_INDEX_NAME = "recipes"
    }
}
