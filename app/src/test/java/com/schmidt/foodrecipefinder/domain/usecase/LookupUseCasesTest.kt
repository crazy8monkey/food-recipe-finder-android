package com.schmidt.foodrecipefinder.domain.usecase

import com.schmidt.foodrecipefinder.domain.model.Category
import com.schmidt.foodrecipefinder.domain.model.Ingredient
import com.schmidt.foodrecipefinder.testing.FakeRecipeRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LookupUseCasesTest {

    private val repo = FakeRecipeRepository(
        ingredients = listOf(Ingredient("1", "Garlic"), Ingredient("2", "Garlic Powder"), Ingredient("3", "Salt")),
        categories = listOf(Category("k", "Korean"), Category("t", "Thai")),
    )

    @Test
    fun `searchIngredients trims the query and uses the default limit`() = runTest {
        val result = SearchIngredientsUseCase(repo)("  garl ")

        assertEquals(listOf("Garlic", "Garlic Powder"), result.getOrThrow().map { it.name })
        assertEquals("garl" to SearchIngredientsUseCase.DEFAULT_LIMIT, repo.ingredientSearches.single())
    }

    @Test
    fun `searchIngredients passes a custom limit`() = runTest {
        val result = SearchIngredientsUseCase(repo)("garlic", limit = 1)

        assertEquals(listOf("Garlic"), result.getOrThrow().map { it.name })
        assertEquals("garlic" to 1, repo.ingredientSearches.single())
    }

    @Test
    fun `blank ingredient query returns nothing without asking the repository`() = runTest {
        val result = SearchIngredientsUseCase(repo)("   ")

        assertEquals(emptyList<Ingredient>(), result.getOrThrow())
        assertTrue(repo.ingredientSearches.isEmpty())
    }

    @Test
    fun `getCategories returns the repository's categories`() = runTest {
        assertEquals(listOf("Korean", "Thai"), GetCategoriesUseCase(repo)().getOrThrow().map { it.name })
    }

    @Test
    fun `getCategories passes failures through`() = runTest {
        repo.failure = RuntimeException("offline")

        assertTrue(GetCategoriesUseCase(repo)().isFailure)
    }
}
