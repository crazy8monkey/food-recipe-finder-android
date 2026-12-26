package com.schmidt.foodrecipefinder.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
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
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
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
            IngredientSuggestionsPreview()
            IngredientChipsPreview()
        }
    }

    // --- Search-driven ingredient suggestions (Algolia ingredients index) ---------------------

    /**
     * Hosts the widget with a fake search: [search] plays the role of the Algolia ingredients
     * index, answering each query the widget reports through onQueryChange.
     */
    private fun setSearchContent(
        ingredients: List<String> = emptyList(),
        queries: MutableList<String> = mutableListOf(),
        onAdd: (String) -> Unit = {},
        search: (String) -> List<String>,
    ) {
        composeTestRule.setContent {
            var results by remember { mutableStateOf(emptyList<String>()) }
            MaterialTheme {
                IngredientsWidget(
                    ingredients = ingredients,
                    onAddIngredient = onAdd,
                    onRemoveIngredient = {},
                    suggestions = results,
                    onQueryChange = { query ->
                        queries += query
                        results = if (query.isBlank()) emptyList() else search(query)
                    },
                    restrictToSuggestions = true,
                )
            }
        }
        composeTestRule.onNodeWithText("View/Add Ingredient(s)").performClick()
    }

    @Test
    fun ingredientsWidget_reportsTypedTextAndShowsSearchResultsInTheirOrder() {
        val queries = mutableListOf<String>()
        // Typo-tolerant, ranked results like Algolia's: "garlc" still finds Garlic.
        setSearchContent(queries = queries) { listOf("Garlic", "Garlic Powder", "Black Garlic") }

        composeTestRule.onNode(hasSetTextAction()).performTextInput("garlc")

        assertEquals("garlc", queries.last())
        composeTestRule.onNodeWithText("Garlic").assertIsDisplayed()
        composeTestRule.onNodeWithText("Black Garlic").assertIsDisplayed()
    }

    @Test
    fun ingredientsWidget_tappingSearchResultAddsIt() {
        var added: String? = null
        setSearchContent(onAdd = { added = it }) { listOf("Garlic", "Garlic Powder") }

        composeTestRule.onNode(hasSetTextAction()).performTextInput("gar")
        composeTestRule.onNodeWithText("Garlic Powder").performClick()

        assertEquals("Garlic Powder", added)
    }

    @Test
    fun ingredientsWidget_restricted_addRequiresASearchResult() {
        val added = mutableListOf<String>()
        val index = listOf("Eggs", "Eggplant")
        setSearchContent(onAdd = { added += it }) { q -> index.filter { it.contains(q, ignoreCase = true) } }
        val field = composeTestRule.onNode(hasSetTextAction())

        field.performTextInput("dragonfruit")
        composeTestRule.onNodeWithText("Add").assertIsNotEnabled()
        composeTestRule.onNodeWithText("No matching ingredient").assertExists()

        // Exact match (any case) among the results resolves to the canonical name.
        field.performTextReplacement("eggs")
        composeTestRule.onNodeWithText("Add").assertIsEnabled().performClick()

        assertEquals(listOf("Eggs"), added)
    }

    @Test
    fun ingredientsWidget_alreadyAddedIngredientIsHiddenFromResults() {
        setSearchContent(ingredients = listOf("Garlic")) { listOf("Garlic", "Garlic Powder") }

        composeTestRule.onNode(hasSetTextAction()).performTextInput("garlic")

        // "Garlic" only appears once: in the added list, not as a suggestion.
        composeTestRule.onAllNodesWithText("Garlic").assertCountEquals(1)
        composeTestRule.onNodeWithText("Garlic Powder").assertIsDisplayed()
    }

    @Test
    fun visibleSuggestions_keepsRankingAndHidesTakenAndDuplicates() {
        assertEquals(
            listOf("Sugar", "Garlic Powder"),
            visibleSuggestions(listOf("Sugar", "Garlic", "Garlic Powder", "sugar"), taken = setOf("garlic"))
        )
        assertEquals(5, visibleSuggestions((1..9).map { "Item $it" }).size)
    }
}
