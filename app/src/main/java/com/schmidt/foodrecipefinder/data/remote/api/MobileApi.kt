package com.schmidt.foodrecipefinder.data.remote.api

import com.schmidt.foodrecipefinder.data.remote.config.AlgoliaConfig
import retrofit2.http.GET

/** Food Recipe Finder backend endpoints used by the mobile app. */
interface MobileApi {
    @GET("mobile/algolia")
    suspend fun getAlgoliaConfig(): AlgoliaConfig
}
