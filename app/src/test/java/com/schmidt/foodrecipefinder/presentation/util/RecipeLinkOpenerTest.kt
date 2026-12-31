package com.schmidt.foodrecipefinder.presentation.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecipeLinkOpenerTest {

    @Test
    fun `web links are accepted and trimmed`() {
        assertEquals("https://example.com/r/1", webUriOrNull("  https://example.com/r/1 "))
        assertEquals("http://example.com", webUriOrNull("http://example.com"))
        assertEquals("HTTPS://example.com", webUriOrNull("HTTPS://example.com"))
    }

    @Test
    fun `blank and non-web links are rejected`() {
        assertNull(webUriOrNull(""))
        assertNull(webUriOrNull("   "))
        assertNull(webUriOrNull("example.com/recipe"))
        assertNull(webUriOrNull("javascript:alert(1)"))
        assertNull(webUriOrNull("file:///sdcard/x"))
        assertNull(webUriOrNull("intent://scan/#Intent;end"))
    }
}
