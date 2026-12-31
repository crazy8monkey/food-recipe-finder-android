package com.schmidt.foodrecipefinder.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.schmidt.foodrecipefinder.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Robolectric checks for [Header] and the [CategoryFilterPanel] states not covered in IngredientsWidgetTest. */
@RunWith(RobolectricTestRunner::class)
class HeaderAndCategoryPanelTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun header_showsTheLogo() {
        composeTestRule.setContent { MaterialTheme { Header(headerLogoRes = R.drawable.logo) } }

        composeTestRule.onNodeWithContentDescription("FoodRecipeFinder logo").assertIsDisplayed()
    }

    @Test
    fun headerPreview_renders() {
        composeTestRule.setContent { HeaderPreview() }

        composeTestRule.onNodeWithContentDescription("FoodRecipeFinder logo").assertIsDisplayed()
    }

    @Test
    fun categoryPanel_whileLoading_showsSpinner() {
        composeTestRule.setContent {
            MaterialTheme {
                CategoryFilterPanel(
                    categories = emptyList(),
                    selectedIds = emptyList(),
                    onToggleCategory = {},
                    isLoading = true,
                    initiallyExpanded = true,
                )
            }
        }

        composeTestRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
        composeTestRule.onNodeWithText("Couldn't load categories.").assertDoesNotExist()
    }

    @Test
    fun categoryPanel_selectedIdsWithoutLoadedCategories_stillShowTheCount() {
        composeTestRule.setContent {
            MaterialTheme {
                CategoryFilterPanel(categories = emptyList(), selectedIds = listOf("k"), onToggleCategory = {})
            }
        }

        composeTestRule.onNodeWithText("Any category").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("1 selected").assertIsDisplayed()
    }
}
