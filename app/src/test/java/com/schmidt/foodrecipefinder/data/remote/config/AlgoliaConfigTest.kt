package com.schmidt.foodrecipefinder.data.remote.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlgoliaConfigTest {

    private val config = AlgoliaConfig(applicationId = "APP", apiKey = "test-key", expiresAtEpochSeconds = 1_000)

    @Test
    fun `configured only with both an app id and a key`() {
        assertTrue(config.isConfigured)
        assertFalse(config.copy(apiKey = " ").isConfigured)
        assertFalse(config.copy(applicationId = "").isConfigured)
        assertFalse(AlgoliaConfig().isConfigured)
    }

    @Test
    fun `expires shortly before expires_at`() {
        assertFalse(config.isExpired(nowEpochSeconds = 1_000 - AlgoliaConfig.EXPIRY_SKEW_SECONDS - 1))
        assertTrue(config.isExpired(nowEpochSeconds = 1_000 - AlgoliaConfig.EXPIRY_SKEW_SECONDS))
        assertTrue(config.isExpired(nowEpochSeconds = 2_000))
        assertFalse(config.isExpired(nowEpochSeconds = 999, skewSeconds = 0))
    }

    @Test
    fun `without expires_at it never expires`() {
        assertFalse(config.copy(expiresAtEpochSeconds = null).isExpired(Long.MAX_VALUE / 2))
    }

    @Test
    fun `index names default when the backend omits them`() {
        val defaults = AlgoliaConfig()
        assertEquals(AlgoliaConfig.DEFAULT_INDEX_NAME, defaults.indexName)
        assertEquals(AlgoliaConfig.DEFAULT_INGREDIENTS_INDEX_NAME, defaults.ingredientsIndexName)
        assertEquals(AlgoliaConfig.DEFAULT_CATEGORIES_INDEX_NAME, defaults.categoriesIndexName)

        val custom = AlgoliaConfig(indices = AlgoliaConfig.Indices("r", "i", "c"))
        assertEquals(listOf("r", "i", "c"), listOf(custom.indexName, custom.ingredientsIndexName, custom.categoriesIndexName))
    }

    @Test
    fun `toString never includes the key`() {
        assertFalse(config.toString().contains("test-key"))
        assertTrue(config.toString().contains("apiKey=***"))
    }
}
