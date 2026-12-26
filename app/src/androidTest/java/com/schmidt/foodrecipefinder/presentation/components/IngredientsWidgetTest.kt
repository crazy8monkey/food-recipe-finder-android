package com.schmidt.foodrecipefinder.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class IngredientsWidgetTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun ingredientsWidget_initialState_displaysPillButton() {
        composeTestRule.setContent {
            MaterialTheme {
                IngredientsWidget(
                    ingredients = listOf("Flour", "Sugar"),
                    onAddIngredient = {},
                    onRemoveIngredient = {},
                )
            }
        }

        composeTestRule
            .onNodeWithText("View/Add Ingredient(s)")
            .assertIsDisplayed()
            .assertHasClickAction()

        composeTestRule
            .onNodeWithText("Ingredients")
            .assertDoesNotExist()
    }

    @Test
    fun ingredientsWidget_clickPill_opensBottomSheetEditor() {
        composeTestRule.setContent {
            MaterialTheme {
                IngredientsWidget(
                    ingredients = listOf("2 cups flour", "1 tsp salt"),
                    onAddIngredient = {},
                    onRemoveIngredient = {},
                )
            }
        }

        composeTestRule
            .onNodeWithText("View/Add Ingredient(s)")
            .performClick()

        composeTestRule
            .onNodeWithText("Ingredients")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("2 cups flour")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("1 tsp salt")
            .assertIsDisplayed()
    }

    @Test
    fun ingredientsWidget_customTitle_displaysCustomTitle() {
        composeTestRule.setContent {
            MaterialTheme {
                IngredientsWidget(
                    ingredients = emptyList(),
                    onAddIngredient = {},
                    onRemoveIngredient = {},
                    title = "My Recipe Ingredients",
                )
            }
        }

        composeTestRule
            .onNodeWithText("View/Add Ingredient(s)")
            .performClick()

        composeTestRule
            .onNodeWithText("My Recipe Ingredients")
            .assertIsDisplayed()
    }

    @Test
    fun ingredientsWidget_emptyIngredients_displaysEmptyMessage() {
        composeTestRule.setContent {
            MaterialTheme {
                IngredientsWidget(
                    ingredients = emptyList(),
                    onAddIngredient = {},
                    onRemoveIngredient = {},
                )
            }
        }

        composeTestRule
            .onNodeWithText("View/Add Ingredient(s)")
            .performClick()

        composeTestRule
            .onNodeWithText("No ingredients added yet.")
            .assertIsDisplayed()
    }

    @Test
    fun ingredientsWidget_addIngredient_buttonDisabledWhenInputBlankOrWhitespace() {
        composeTestRule.setContent {
            MaterialTheme {
                IngredientsWidget(
                    ingredients = emptyList(),
                    onAddIngredient = {},
                    onRemoveIngredient = {},
                )
            }
        }

        composeTestRule
            .onNodeWithText("View/Add Ingredient(s)")
            .performClick()

        composeTestRule
            .onNodeWithText("Add")
            .assertIsNotEnabled()

        composeTestRule
            .onNode(hasSetTextAction())
            .performTextInput("   ")

        composeTestRule
            .onNodeWithText("Add")
            .assertIsNotEnabled()
    }

    @Test
    fun ingredientsWidget_addIngredient_triggersOnAddIngredientAndClearsInput() {
        var addedIngredient: String? = null

        composeTestRule.setContent {
            MaterialTheme {
                IngredientsWidget(
                    ingredients = emptyList(),
                    onAddIngredient = { addedIngredient = it },
                    onRemoveIngredient = {},
                )
            }
        }

        composeTestRule
            .onNodeWithText("View/Add Ingredient(s)")
            .performClick()

        composeTestRule
            .onNode(hasSetTextAction())
            .performTextInput("3 eggs")

        composeTestRule
            .onNodeWithText("Add")
            .assertIsEnabled()
            .performClick()

        assertEquals("3 eggs", addedIngredient)

        composeTestRule
            .onNodeWithText("Add")
            .assertIsNotEnabled()
    }

    @Test
    fun ingredientsWidget_addIngredient_viaImeDone() {
        var addedIngredient: String? = null

        composeTestRule.setContent {
            MaterialTheme {
                IngredientsWidget(
                    ingredients = emptyList(),
                    onAddIngredient = { addedIngredient = it },
                    onRemoveIngredient = {},
                )
            }
        }

        composeTestRule
            .onNodeWithText("View/Add Ingredient(s)")
            .performClick()

        val node = composeTestRule.onNode(hasSetTextAction())
        node.performTextInput("1 cup milk")
        node.performImeAction()

        assertEquals("1 cup milk", addedIngredient)
    }

    @Test
    fun ingredientsWidget_tappingChipRemovesIngredient() {
        var removedIndex: Int? = null

        composeTestRule.setContent {
            MaterialTheme {
                IngredientsWidget(
                    ingredients = listOf("Flour", "Sugar"),
                    onAddIngredient = {},
                    onRemoveIngredient = { removedIndex = it },
                )
            }
        }

        composeTestRule
            .onNodeWithText("View/Add Ingredient(s)")
            .performClick()

        // Added ingredients are chips with no Edit action.
        composeTestRule.onNodeWithText("Edit").assertDoesNotExist()

        composeTestRule
            .onNodeWithContentDescription("Remove Sugar")
            .performClick()
        assertEquals(1, removedIndex)

        // Tapping the chip itself also removes it.
        composeTestRule.onNodeWithText("Flour").performClick()
        assertEquals(0, removedIndex)
    }

    @Test
    fun ingredientsWidgetPreviews_renderWithoutCrashing() {
        composeTestRule.setContent {
            IngredientsWidgetPreview()
            IngredientsWidgetEmptyPreview()
        }
    }
}
