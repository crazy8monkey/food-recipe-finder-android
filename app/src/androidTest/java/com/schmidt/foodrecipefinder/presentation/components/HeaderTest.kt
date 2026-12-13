package com.schmidt.foodrecipefinder.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import com.schmidt.foodrecipefinder.R
import org.junit.Rule
import org.junit.Test

class HeaderTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun header_displaysLogo() {
        composeTestRule.setContent {
            MaterialTheme {
                Header(headerLogoRes = R.drawable.logo)
            }
        }

        composeTestRule
            .onNodeWithContentDescription("FoodRecipeFinder logo")
            .assertIsDisplayed()
    }

    @Test
    fun header_logoMatchesExpectedWidth() {
        composeTestRule.setContent {
            MaterialTheme {
                Header(headerLogoRes = R.drawable.logo)
            }
        }

        composeTestRule
            .onNodeWithContentDescription("FoodRecipeFinder logo")
            .assertIsDisplayed()
            .assertWidthIsEqualTo(260.dp)
    }
}