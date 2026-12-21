package com.schmidt.foodrecipefinder.presentation.recipes

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import com.schmidt.foodrecipefinder.domain.model.Recipe
import org.junit.Rule
import org.junit.Test

class RecipeListScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun recipeListScreen_displaysHeaderLogo() {
        composeTestRule.setContent {
            RecipeListContent(
                uiState = RecipeListUiState(),
                onAddIngredient = {},
                onUpdateIngredient = { _, _ -> },
                onRemoveIngredient = {},
                onRecipeClick = {}
            )
        }

        composeTestRule
            .onNodeWithContentDescription("FoodRecipeFinder logo")
            .assertIsDisplayed()
    }

    @Test
    fun recipeListScreen_displaysInitialRecipeItem() {
        val testRecipes = listOf(
            Recipe(id = "1", name = "Sample Recipe 1"),
            Recipe(id = "2", name = "Sample Recipe 2")
        )

        composeTestRule.setContent {
            RecipeListContent(
                uiState = RecipeListUiState(recipes = testRecipes),
                onAddIngredient = {},
                onUpdateIngredient = { _, _ -> },
                onRemoveIngredient = {},
                onRecipeClick = {}
            )
        }

        composeTestRule
            .onNodeWithText("Sample Recipe 1", substring = true)
            .assertIsDisplayed()
    }

    @Test
    fun recipeListScreen_scrollsLazyColumnToLaterItem() {
        val testRecipes = listOf(
            Recipe(id = "1", name = "Sample Recipe 1"),
            Recipe(id = "2", name = "Sample Recipe 2")
        )

        composeTestRule.setContent {
            RecipeListContent(
                uiState = RecipeListUiState(recipes = testRecipes),
                onAddIngredient = {},
                onUpdateIngredient = { _, _ -> },
                onRemoveIngredient = {},
                onRecipeClick = {}
            )
        }

        composeTestRule
            .onNode(hasScrollToNodeAction())
            .performScrollToNode(hasText("Sample Recipe 2", substring = true))

        composeTestRule
            .onNodeWithText("Sample Recipe 2", substring = true)
            .assertIsDisplayed()
    }
}
