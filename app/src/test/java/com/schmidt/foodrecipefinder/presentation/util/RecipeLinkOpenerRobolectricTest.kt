package com.schmidt.foodrecipefinder.presentation.util

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.browser.customtabs.CustomTabsIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
class RecipeLinkOpenerRobolectricTest {

    private val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()

    @Test
    fun webLink_opensACustomTab() {
        val opened = openRecipeUrl(activity, " https://damndelicious.net/fajitas ")

        assertTrue(opened)
        val intent = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals("https://damndelicious.net/fajitas", intent.dataString)
        // Marks the intent as a Custom Tab rather than a plain browser launch.
        assertTrue(intent.hasExtra(CustomTabsIntent.EXTRA_SESSION))
        assertEquals(CustomTabsIntent.SHARE_STATE_ON, intent.getIntExtra(CustomTabsIntent.EXTRA_SHARE_STATE, -1))
    }

    @Test
    fun nonWebLink_opensNothing() {
        assertFalse(openRecipeUrl(activity, ""))
        assertFalse(openRecipeUrl(activity, "javascript:alert(1)"))

        assertNull(shadowOf(activity).nextStartedActivity)
    }

    @Test
    fun noBrowserInstalled_showsAMessage() {
        // Make startActivity fail like a device with no app that can open web links.
        shadowOf(activity.application).checkActivities(true)

        val opened = openRecipeUrl(activity, "https://example.com/recipe")

        assertFalse(opened)
        assertEquals(NO_BROWSER_MESSAGE, ShadowToast.getTextOfLatestToast())
    }
}
