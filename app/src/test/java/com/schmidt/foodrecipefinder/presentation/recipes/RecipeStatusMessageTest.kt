package com.schmidt.foodrecipefinder.presentation.recipes

import com.schmidt.foodrecipefinder.domain.model.Recipe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecipeStatusMessageTest {

    private val recipe = Recipe(id = "r1", name = "Aglio e Olio")

    @Test
    fun `nothing selected prompts the user to search`() {
        assertEquals("Find your Yum Yum", recipeStatusMessage(RecipeListUiState()))
    }

    @Test
    fun `results show the total number of matching recipes`() {
        val state = RecipeListUiState(ingredients = listOf("Garlic"), recipes = listOf(recipe), totalHits = 569)
        assertEquals("You found 569 yum yum's", recipeStatusMessage(state))
    }

    @Test
    fun `category-only search with no results shows the empty message`() {
        val state = RecipeListUiState(selectedCategoryIds = listOf("id-korean"))
        assertEquals("No Yum Yum's yet, check back soon!", recipeStatusMessage(state))
    }

    @Test
    fun `no message while loading or after an error`() {
        assertNull(recipeStatusMessage(RecipeListUiState(ingredients = listOf("Garlic"), isLoading = true)))
        assertNull(recipeStatusMessage(RecipeListUiState(ingredients = listOf("Garlic"), error = "offline")))
    }
}
