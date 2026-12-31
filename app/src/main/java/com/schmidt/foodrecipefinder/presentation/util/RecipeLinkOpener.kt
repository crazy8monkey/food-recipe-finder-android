package com.schmidt.foodrecipefinder.presentation.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.widget.Toast
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.ui.graphics.toArgb
import androidx.core.net.toUri
import com.schmidt.foodrecipefinder.ui.theme.HeaderNavyBlue

/**
 * Opens [url] in a Custom Tab: a browser tab that slides over the app, with a close button and
 * back gesture that return to the results. Browsers without Custom Tabs support open it as a
 * normal page.
 *
 * @return false if [url] isn't a web link or no app on the device can open it.
 */
fun openRecipeUrl(context: Context, url: String): Boolean {
    val uri = webUriOrNull(url)?.toUri() ?: return false

    val customTab = CustomTabsIntent.Builder()
        .setDefaultColorSchemeParams(
            CustomTabColorSchemeParams.Builder()
                .setToolbarColor(HeaderNavyBlue.toArgb())
                .build()
        )
        .setShowTitle(true)
        .setShareState(CustomTabsIntent.SHARE_STATE_ON)
        .build()

    return try {
        customTab.launchUrl(context, uri)
        true
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, NO_BROWSER_MESSAGE, Toast.LENGTH_SHORT).show()
        false
    }
}

internal const val NO_BROWSER_MESSAGE = "No app available to open this recipe"

/** Returns the trimmed [url] if it's an http(s) link, otherwise null (blank, other schemes). */
internal fun webUriOrNull(url: String): String? {
    val trimmed = url.trim()
    val scheme = trimmed.substringBefore("://", missingDelimiterValue = "").lowercase()
    return trimmed.takeIf { scheme == "http" || scheme == "https" }
}
