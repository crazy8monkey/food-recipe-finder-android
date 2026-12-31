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
    val mobileApi: MobileApi by lazy {
        createMobileApi(baseUrl = BuildConfig.API_BASE_URL, apiKey = BuildConfig.MOBILE_APP_API_KEY)
    }
}

private val json = Json { ignoreUnknownKeys = true }

/**
 * Builds a [MobileApi] that sends [apiKey] in the `X-Mobile-API-Key` header of every request.
 *
 * @param baseUrl Must end with "/".
 * @param client Base client; the key header is added before any of its own interceptors run.
 */
internal fun createMobileApi(baseUrl: String, apiKey: String, client: OkHttpClient = OkHttpClient()): MobileApi {
    val mobileKeyInterceptor = Interceptor { chain ->
        chain.proceed(chain.request().newBuilder().header(MOBILE_API_KEY_HEADER, apiKey).build())
    }
    return Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client.newBuilder().apply { interceptors().add(0, mobileKeyInterceptor) }.build())
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(MobileApi::class.java)
}

internal const val MOBILE_API_KEY_HEADER = "X-Mobile-API-Key"
