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

class SearchRecipesUseCaseTest {

    private class FakeRecipeRepository : RecipeRepository {
        var lastQuery: String = ""
        var lastIngredientIds: List<String> = emptyList()

        override suspend fun searchRecipes(
            query: String,
            ingredientIds: List<String>,
            categoryIds: List<String>,
            page: Int,
            hitsPerPage: Int
        ): Result<SearchResult<Recipe>> {
            lastQuery = query
            lastIngredientIds = ingredientIds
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
        ): Result<SearchResult<Recipe>> = searchRecipes(query = "", ingredientIds = ingredients, categoryIds = emptyList(), page = page, hitsPerPage = hitsPerPage)

        override suspend fun searchIngredients(query: String, limit: Int): Result<List<Ingredient>> =
            Result.success(emptyList())

        override suspend fun getAllCategories(): Result<List<Category>> = Result.success(emptyList())
    }

    @Test
    fun `use case trims query and drops blank ingredient ids`() = runTest {
        val fakeRepo = FakeRecipeRepository()
        val useCase = SearchRecipesUseCase(repository = fakeRepo)

        val result = useCase(
            query = "  pasta  ",
            ingredientIds = listOf("id-tomato", "", "id-cheese")
        )

        assertTrue(result.isSuccess)
        assertEquals("pasta", fakeRepo.lastQuery)
        assertEquals(listOf("id-tomato", "id-cheese"), fakeRepo.lastIngredientIds)
    }
}
