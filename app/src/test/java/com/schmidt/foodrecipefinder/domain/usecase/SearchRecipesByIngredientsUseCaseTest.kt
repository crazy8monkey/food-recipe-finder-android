package com.schmidt.foodrecipefinder.domain.usecase

import com.schmidt.foodrecipefinder.domain.model.Category
import com.schmidt.foodrecipefinder.domain.model.Ingredient
import com.schmidt.foodrecipefinder.domain.model.Recipe
import com.schmidt.foodrecipefinder.domain.model.SearchResult
import com.schmidt.foodrecipefinder.domain.repository.RecipeRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchRecipesByIngredientsUseCaseTest {

    private class FakeRecipeRepository : RecipeRepository {
        var searchedIngredients: List<String> = emptyList()

        override suspend fun searchRecipes(
            query: String,
            ingredients: List<String>,
            categoryIds: List<String>,
            page: Int,
            hitsPerPage: Int
        ): Result<SearchResult<Recipe>> = searchRecipesByIngredients(ingredients, page, hitsPerPage)

        override suspend fun searchRecipesByIngredients(
            ingredients: List<String>,
            page: Int,
            hitsPerPage: Int
        ): Result<SearchResult<Recipe>> {
            searchedIngredients = ingredients
            return Result.success(
                SearchResult(
                    items = listOf(Recipe(id = "10", name = "Omelette")),
                    page = page,
                    totalPages = 1,
                    totalHits = 1
                )
            )
        }

        override suspend fun searchIngredients(query: String, limit: Int): Result<List<Ingredient>> =
            Result.success(emptyList())

        override suspend fun getAllCategories(): Result<List<Category>> = Result.success(emptyList())
    }

    @Test
    fun `returns empty search result immediately if no valid ingredients provided`() = runTest {
        val fakeRepo = FakeRecipeRepository()
        val useCase = SearchRecipesByIngredientsUseCase(repository = fakeRepo)

        val result = useCase(ingredients = listOf("", "   "))

        assertTrue(result.isSuccess)
        val searchResult = result.getOrThrow()
        assertEquals(0, searchResult.items.size)
        assertEquals(0, searchResult.totalHits)
        assertEquals(emptyList<String>(), fakeRepo.searchedIngredients)
    }

    @Test
    fun `delegates clean ingredients to repository`() = runTest {
        val fakeRepo = FakeRecipeRepository()
        val useCase = SearchRecipesByIngredientsUseCase(repository = fakeRepo)

        val result = useCase(ingredients = listOf("eggs", "milk", ""))

        assertTrue(result.isSuccess)
        assertEquals(listOf("eggs", "milk"), fakeRepo.searchedIngredients)
    }
}
