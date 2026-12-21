package com.schmidt.foodrecipefinder.domain.usecase

import com.schmidt.foodrecipefinder.domain.model.Recipe
import com.schmidt.foodrecipefinder.domain.model.SearchResult
import com.schmidt.foodrecipefinder.domain.repository.RecipeRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchRecipesUseCaseTest {

    private class FakeRecipeRepository : RecipeRepository {
        var lastQuery: String = ""
        var lastIngredients: List<String> = emptyList()

        override suspend fun searchRecipes(
            query: String,
            ingredients: List<String>,
            page: Int,
            hitsPerPage: Int
        ): Result<SearchResult<Recipe>> {
            lastQuery = query
            lastIngredients = ingredients
            return Result.success(
                SearchResult(
                    items = listOf(Recipe(id = "1", name = "Taco")),
                    page = page,
                    totalPages = 1,
                    totalHits = 1
                )
            )
        }

        override suspend fun searchRecipesByIngredients(
            ingredients: List<String>,
            page: Int,
            hitsPerPage: Int
        ): Result<SearchResult<Recipe>> = searchRecipes("", ingredients, page, hitsPerPage)

        override suspend fun getRecipeById(id: String): Result<Recipe> =
            Result.success(Recipe(id = id, name = "Taco"))
    }

    @Test
    fun `use case trims query and cleans ingredient filters`() = runTest {
        val fakeRepo = FakeRecipeRepository()
        val useCase = SearchRecipesUseCase(repository = fakeRepo)

        val result = useCase(
            query = "  pasta  ",
            ingredients = listOf("  tomato ", "", "cheese")
        )

        assertTrue(result.isSuccess)
        assertEquals("pasta", fakeRepo.lastQuery)
        assertEquals(listOf("  tomato ", "cheese"), fakeRepo.lastIngredients)
    }
}
