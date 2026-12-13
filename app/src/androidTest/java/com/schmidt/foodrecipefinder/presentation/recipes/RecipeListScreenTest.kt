package com.schmidt.foodrecipefinder.presentation.recipes

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import org.junit.Rule
import org.junit.Test

class RecipeListScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun recipeListScreen_displaysHeaderLogo() {
        composeTestRule.setContent {
            RecipeListScreen()
        }

        composeTestRule
            .onNodeWithContentDescription("FoodRecipeFinder logo")
            .assertIsDisplayed()
    }

    @Test
    fun recipeListScreen_displaysInitialRecipeItem() {
        composeTestRule.setContent {
            RecipeListScreen()
        }

        composeTestRule
            .onNodeWithText("Sample Recipe 1", substring = true)
            .assertIsDisplayed()
    }

    @Test
    fun recipeListScreen_scrollsLazyColumnToLaterItem() {
        composeTestRule.setContent {
            RecipeListScreen()
        }

        composeTestRule
            .onNode(hasScrollToNodeAction())
            .performScrollToNode(hasText("Sample Recipe 2", substring = true))

        composeTestRule
            .onNodeWithText("Sample Recipe 2", substring = true)
            .assertIsDisplayed()
    }
}