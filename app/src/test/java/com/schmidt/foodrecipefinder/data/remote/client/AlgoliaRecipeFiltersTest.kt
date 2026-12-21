package com.schmidt.foodrecipefinder.data.remote.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AlgoliaRecipeFiltersTest {

    @Test
    fun `no ingredients or categories yields no filter`() {
        assertNull(AlgoliaRecipeFilters.build(emptyList(), emptyList()))
    }

    @Test
    fun `ingredients are AND-ed`() {
        assertEquals(
            "ingredientIds:1 AND ingredientIds:2",
            AlgoliaRecipeFilters.build(listOf("1", "2"), emptyList())
        )
    }

    @Test
    fun `categories are OR-ed inside parentheses`() {
        assertEquals(
            "(categoryIds:7 OR categoryIds:9)",
            AlgoliaRecipeFilters.build(emptyList(), listOf("7", "9"))
        )
    }

    @Test
    fun `ingredients and category group are combined with AND`() {
        assertEquals(
            "ingredientIds:1 AND ingredientIds:2 AND (categoryIds:7 OR categoryIds:9)",
            AlgoliaRecipeFilters.build(listOf("1", "2"), listOf("7", "9"))
        )
    }

    @Test
    fun `blank and duplicate ids are dropped`() {
        assertEquals(
            "ingredientIds:1 AND (categoryIds:7)",
            AlgoliaRecipeFilters.build(listOf(" 1 ", "", "1"), listOf("7", "  "))
        )
    }
}
