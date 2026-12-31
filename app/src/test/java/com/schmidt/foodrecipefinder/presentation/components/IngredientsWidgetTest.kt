package com.schmidt.foodrecipefinder.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.schmidt.foodrecipefinder.domain.model.Category
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class IngredientsWidgetTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun setFreeTextContent(
        ingredients: List<String> = emptyList(),
        onAdd: (String) -> Unit = {},
        onRemove: (Int) -> Unit = {},
    ) {
        composeTestRule.setContent {
            MaterialTheme {
                IngredientsWidget(ingredients = ingredients, onAddIngredient = onAdd, onRemoveIngredient = onRemove)
            }
        }
    }

    @Test
    fun emptyField_showsPlaceholderAndNoChips() {
        setFreeTextContent()

        composeTestRule.onNodeWithText("Add an ingredient").assertIsDisplayed()
        composeTestRule.onNodeWithText("View/Add Ingredient(s)").assertDoesNotExist()
    }

    @Test
    fun pickedIngredients_showAsChipsUnderTheField() {
        setFreeTextContent(ingredients = listOf("Garlic", "Olive Oil"))

        composeTestRule.onNodeWithText("Garlic").assertIsDisplayed()
        composeTestRule.onNodeWithText("Olive Oil").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add another ingredient").assertIsDisplayed()
    }

    @Test
    fun tappingChipOrItsCloseIconRemovesIt() {
        var removedIndex: Int? = null
        setFreeTextContent(ingredients = listOf("Flour", "Sugar"), onRemove = { removedIndex = it })

        composeTestRule.onNodeWithText("Edit").assertDoesNotExist()

        composeTestRule.onNodeWithContentDescription("Remove Sugar").performClick()
        assertEquals(1, removedIndex)

        composeTestRule.onNodeWithText("Flour").performClick()
        assertEquals(0, removedIndex)
    }

    @Test
    fun freeText_imeDoneAddsAndClearsInput() {
        var added: String? = null
        setFreeTextContent(onAdd = { added = it })

        val field = composeTestRule.onNode(hasSetTextAction())
        field.performTextInput("1 cup milk")
        field.performImeAction()

        assertEquals("1 cup milk", added)
        composeTestRule.onNodeWithText("Add an ingredient").assertIsDisplayed() // input cleared
    }

    @Test
    fun freeText_blankInputIsNotAdded() {
        var added: String? = null
        setFreeTextContent(onAdd = { added = it })

        val field = composeTestRule.onNode(hasSetTextAction())
        field.performTextInput("   ")
        field.performImeAction()

        assertNull(added)
    }

    @Test
    fun previews_renderWithoutCrashing() {
        composeTestRule.setContent {
            IngredientsWidgetPreview()
            IngredientsWidgetEmptyPreview()
            IngredientChipsPreview()
            CategoryFilterPanelCollapsedPreview()
            CategoryFilterPanelPreview()
            CategoryFilterPanelFailedPreview()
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
    }

    @Test
    fun reportsTypedTextAndShowsSearchResultsInTheirOrder() {
        val queries = mutableListOf<String>()
        // Typo-tolerant, ranked results like Algolia's: "garlc" still finds Garlic.
        setSearchContent(queries = queries) { listOf("Garlic", "Garlic Powder", "Black Garlic") }

        composeTestRule.onNode(hasSetTextAction()).performTextInput("garlc")

        assertEquals("garlc", queries.last())
        composeTestRule.onNodeWithText("Garlic").assertIsDisplayed()
        composeTestRule.onNodeWithText("Black Garlic").assertIsDisplayed()
    }

    @Test
    fun tappingSearchResultAddsIt() {
        var added: String? = null
        setSearchContent(onAdd = { added = it }) { listOf("Garlic", "Garlic Powder") }

        composeTestRule.onNode(hasSetTextAction()).performTextInput("gar")
        composeTestRule.onNodeWithText("Garlic Powder").performClick()

        assertEquals("Garlic Powder", added)
    }

    @Test
    fun restricted_onlyASearchResultCanBeAdded() {
        val added = mutableListOf<String>()
        val index = listOf("Eggs", "Eggplant")
        setSearchContent(onAdd = { added += it }) { q -> index.filter { it.contains(q, ignoreCase = true) } }
        val field = composeTestRule.onNode(hasSetTextAction())

        field.performTextInput("dragonfruit")
        field.performImeAction()
        composeTestRule.onNodeWithText("No matching ingredient", substring = true).assertExists()
        assertEquals(emptyList<String>(), added)

        // Exact match (any case) among the results resolves to the canonical name.
        field.performTextReplacement("eggs")
        field.performImeAction()

        assertEquals(listOf("Eggs"), added)
    }

    @Test
    fun imeDoneAddsTheTopSuggestionForPartialText() {
        var added: String? = null
        setSearchContent(onAdd = { added = it }) { listOf("Garlic", "Garlic Powder") }
        val field = composeTestRule.onNode(hasSetTextAction())

        field.performTextInput("garl")
        field.performImeAction()

        assertEquals("Garlic", added)
    }

    @Test
    fun clearButtonEmptiesTheText() {
        val queries = mutableListOf<String>()
        setSearchContent(queries = queries) { listOf("Garlic") }

        composeTestRule.onNode(hasSetTextAction()).performTextInput("garl")
        composeTestRule.onNodeWithContentDescription("Clear text").performClick()

        assertEquals("", queries.last())
        composeTestRule.onNodeWithText("Add an ingredient").assertIsDisplayed()
        composeTestRule.onNodeWithText("Garlic").assertDoesNotExist()
    }

    @Test
    fun noMatchMessageIsHiddenWhileSearching() {
        composeTestRule.setContent {
            MaterialTheme {
                IngredientsWidget(
                    ingredients = emptyList(),
                    onAddIngredient = {},
                    onRemoveIngredient = {},
                    restrictToSuggestions = true,
                    isSearching = true,
                )
            }
        }
        composeTestRule.onNode(hasSetTextAction()).performTextInput("dragon")

        composeTestRule.onNodeWithContentDescription("Searching ingredients").assertExists()
        composeTestRule.onNodeWithText("No matching ingredient", substring = true).assertDoesNotExist()
    }

    @Test
    fun highlightMatch_boldsTheTypedTextCaseInsensitively() {
        val styled = highlightMatch("Black Garlic", "garl")
        assertEquals("Black Garlic", styled.text)
        assertEquals(6, styled.spanStyles.single().start)
        assertEquals(10, styled.spanStyles.single().end)
        assertTrue(highlightMatch("Garlic", "garlc").spanStyles.isEmpty()) // typo match: no bold
    }

    @Test
    fun alreadyAddedIngredientIsHiddenFromResults() {
        setSearchContent(ingredients = listOf("Garlic")) { listOf("Garlic", "Garlic Powder") }

        composeTestRule.onNode(hasSetTextAction()).performTextInput("garlic")

        // "Garlic" only appears once: as a chip, not as a suggestion.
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

    // --- Category panel ----------------------------------------------------------------------

    @Test
    fun categoryPanel_togglesSelectionAndShowsSelectedNamesWithCount() {
        val categories = listOf(Category("k", "Korean"), Category("t", "Thai"))
        composeTestRule.setContent {
            val selected = remember { mutableStateListOf<String>() }
            MaterialTheme {
                CategoryFilterPanel(
                    categories = categories,
                    selectedIds = selected,
                    onToggleCategory = { id -> if (id in selected) selected.remove(id) else selected.add(id) },
                )
            }
        }

        composeTestRule.onNodeWithText("Any category").assertIsDisplayed()
        composeTestRule.onNodeWithText("Korean").assertDoesNotExist() // collapsed by default
        composeTestRule.onNodeWithText("Categories").performClick()
        composeTestRule.onNodeWithText("Korean").assertIsNotSelected().performClick()

        composeTestRule.onNodeWithText("Korean").assertIsSelected()
        composeTestRule.onNodeWithText("Selected: Korean").assertIsDisplayed()
        composeTestRule.onNodeWithText("1").assertIsDisplayed()

        composeTestRule.onNodeWithText("Korean").performClick()
        composeTestRule.onNodeWithText("Korean").assertIsNotSelected()
        composeTestRule.onNodeWithText("Any category").assertIsDisplayed()
    }

    @Test
    fun categoryPanel_startsCollapsedAndHeaderTogglesChips() {
        composeTestRule.setContent {
            MaterialTheme {
                CategoryFilterPanel(
                    categories = listOf(Category("k", "Korean")),
                    selectedIds = emptyList(),
                    onToggleCategory = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Korean").assertDoesNotExist()
        composeTestRule.onNodeWithText("Categories").performClick()
        composeTestRule.onNodeWithText("Korean").assertIsDisplayed()
        composeTestRule.onNodeWithText("Categories").performClick()
        composeTestRule.onNodeWithText("Korean").assertDoesNotExist()
    }

    @Test
    fun categoryPanel_failedLoadOffersRetry() {
        var retried = false
        composeTestRule.setContent {
            MaterialTheme {
                CategoryFilterPanel(
                    categories = emptyList(),
                    selectedIds = emptyList(),
                    onToggleCategory = {},
                    loadFailed = true,
                    onRetry = { retried = true },
                    initiallyExpanded = true,
                )
            }
        }

        composeTestRule.onNodeWithText("Retry").performClick()
        assertEquals(true, retried)
    }
}
