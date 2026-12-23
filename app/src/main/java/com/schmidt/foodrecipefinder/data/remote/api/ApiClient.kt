package com.schmidt.foodrecipefinder.data.remote.api

import com.schmidt.foodrecipefinder.BuildConfig
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Retrofit client for the Food Recipe Finder backend.
 *
 * [BuildConfig.API_BASE_URL] and [BuildConfig.MOBILE_APP_API_KEY] come from the git-ignored
 * `local.properties`.
 */
object ApiClient {
    private val json = Json { ignoreUnknownKeys = true }

    // Adds the secret header to every request
    private val mobileKeyInterceptor = Interceptor { chain ->
        chain.proceed(
            chain.request().newBuilder()
                .addHeader("X-Mobile-API-Key", BuildConfig.MOBILE_APP_API_KEY)
                .build()
        )
    }

    private val okHttp = OkHttpClient.Builder()
        .addInterceptor(mobileKeyInterceptor)
        .build()

    val mobileApi: MobileApi = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL) // must end with "/"
        .client(okHttp)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(MobileApi::class.java)
}
