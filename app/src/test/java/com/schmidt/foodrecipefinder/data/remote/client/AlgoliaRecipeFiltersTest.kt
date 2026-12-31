package com.schmidt.foodrecipefinder.data.remote.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AlgoliaRecipeFiltersTest {

    @Test
    fun `no ids means no filter`() {
        assertNull(AlgoliaRecipeFilters.build(emptyList(), emptyList()))
        assertNull(AlgoliaRecipeFilters.build(listOf(" ", ""), listOf("")))
    }

    @Test
    fun `ingredients are AND-ed`() {
        assertEquals(
            "ingredientIds:1 AND ingredientIds:2",
            AlgoliaRecipeFilters.build(listOf("1", "2"), emptyList()),
        )
    }

    @Test
    fun `categories are an OR group`() {
        assertEquals(
            "(categoryIds:7 OR categoryIds:9)",
            AlgoliaRecipeFilters.build(emptyList(), listOf("7", "9")),
        )
    }

    @Test
    fun `ingredients and categories combine, trimmed and de-duplicated`() {
        assertEquals(
            "ingredientIds:1 AND ingredientIds:2 AND (categoryIds:7)",
            AlgoliaRecipeFilters.build(listOf(" 1", "2", "1", ""), listOf("7 ", "7")),
        )
    }
}
