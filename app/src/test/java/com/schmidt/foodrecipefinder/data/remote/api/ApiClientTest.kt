package com.schmidt.foodrecipefinder.data.remote.api

import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test

class ApiClientTest {

    /** Answers every request with [body] instead of going to the network, and records the request. */
    private class FakeBackend(private val body: String) : Interceptor {
        var request: Request? = null

        override fun intercept(chain: Interceptor.Chain): Response {
            request = chain.request()
            return Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(body.toResponseBody("application/json".toMediaType()))
                .build()
        }
    }

    @Test
    fun `getAlgoliaConfig sends the mobile key header and parses the response`() = runTest {
        val backend = FakeBackend(
            """{"app_id":"APP","search_api_key":"k","indices":{"recipes":"r"},"expires_at":5,"unknown":true}"""
        )
        val api = createMobileApi(
            baseUrl = "https://example.test/",
            apiKey = "test-mobile-key",
            client = OkHttpClient.Builder().addInterceptor(backend).build(),
        )

        val config = api.getAlgoliaConfig()

        val request = checkNotNull(backend.request) { "no request was sent" }
        assertEquals("https://example.test/mobile/algolia", request.url.toString())
        assertEquals("GET", request.method)
        assertEquals("test-mobile-key", request.header(MOBILE_API_KEY_HEADER))
        assertEquals("APP", config.applicationId)
        assertEquals("r", config.indexName)
        assertEquals(5L, config.expiresAtEpochSeconds)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `base url without a trailing slash is rejected up front`() {
        createMobileApi(baseUrl = "https://example.test/api", apiKey = "k")
    }
}
