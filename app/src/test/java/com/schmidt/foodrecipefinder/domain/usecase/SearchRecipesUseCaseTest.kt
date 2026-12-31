package com.schmidt.foodrecipefinder.domain.usecase

import com.schmidt.foodrecipefinder.domain.model.Recipe
import com.schmidt.foodrecipefinder.testing.FakeRecipeRepository
import com.schmidt.foodrecipefinder.testing.FakeRecipeRepository.RecipeSearch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchRecipesUseCaseTest {

    @Test
    fun `use case trims query and drops blank ingredient and category ids`() = runTest {
        val repo = FakeRecipeRepository(recipes = listOf(Recipe(id = "1", name = "Taco")))

        val result = SearchRecipesUseCase(repo)(
            query = "  pasta  ",
            ingredientIds = listOf("id-tomato", "", "id-cheese"),
            categoryIds = listOf(" ", "id-italian"),
            page = 2,
            hitsPerPage = 5,
        )

        assertEquals(listOf("Taco"), result.getOrThrow().items.map { it.name })
        assertEquals(
            RecipeSearch("pasta", listOf("id-tomato", "id-cheese"), listOf("id-italian"), page = 2, hitsPerPage = 5),
            repo.recipeSearches.single(),
        )
    }

    @Test
    fun `defaults search the first page of 20 with no filters`() = runTest {
        val repo = FakeRecipeRepository()

        SearchRecipesUseCase(repo)()

        assertEquals(RecipeSearch("", emptyList(), emptyList(), page = 0, hitsPerPage = 20), repo.recipeSearches.single())
    }

    @Test
    fun `repository failures are passed through`() = runTest {
        val repo = FakeRecipeRepository(failure = IllegalStateException("offline"))

        val result = SearchRecipesUseCase(repo)(ingredientIds = listOf("id"))

        assertTrue(result.isFailure)
        assertEquals("offline", result.exceptionOrNull()?.message)
    }
}
