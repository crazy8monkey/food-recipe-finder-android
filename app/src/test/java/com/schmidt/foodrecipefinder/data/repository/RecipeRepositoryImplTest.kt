package com.schmidt.foodrecipefinder.data.repository

import com.schmidt.foodrecipefinder.data.remote.datasource.AlgoliaRecipeDataSource
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaCategoryDto
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaIngredientDto
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaRecipeDto
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaSearchResponseDto
import com.schmidt.foodrecipefinder.domain.model.Category
import com.schmidt.foodrecipefinder.domain.model.Ingredient
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeRepositoryImplTest {

    private class FakeRecipeDataSource : AlgoliaRecipeDataSource {
        var shouldFail = false

        override suspend fun searchRecipes(
            query: String,
            ingredientIds: List<String>,
            categoryIds: List<String>,
            page: Int,
            hitsPerPage: Int
        ): AlgoliaSearchResponseDto<AlgoliaRecipeDto> {
            if (shouldFail) throw RuntimeException("Network error")
            return AlgoliaSearchResponseDto(
                hits = listOf(AlgoliaRecipeDto(objectId = "rec-1", name = "Pancake")),
                page = page,
                nbPages = 1,
                nbHits = 1
            )
        }

        override suspend fun searchIngredients(query: String, hitsPerPage: Int): List<AlgoliaIngredientDto> {
            if (shouldFail) throw RuntimeException("Network error")
            // Relevance order from Algolia, including a record without a name.
            return listOf(
                AlgoliaIngredientDto(objectId = "g", name = "Garlic"),
                AlgoliaIngredientDto(objectId = "x", name = " "),
                AlgoliaIngredientDto(objectId = "gp", name = "Garlic Powder"),
            )
        }

        override suspend fun getAllCategories(): List<AlgoliaCategoryDto> {
            if (shouldFail) throw RuntimeException("Network error")
            return listOf(
                AlgoliaCategoryDto(objectId = "9", name = "Dinner"),
                AlgoliaCategoryDto(objectId = "7", name = "breakfast"),
            )
        }
    }

    @Test
    fun `searchRecipes returns successful result on data source success`() = runTest {
        val fakeDataSource = FakeRecipeDataSource()
        val repository = RecipeRepositoryImpl(remoteDataSource = fakeDataSource)

        val result = repository.searchRecipes(
            query = "pancake", ingredientIds = listOf("1", "2"), categoryIds = emptyList(), page = 0, hitsPerPage = 20
        )

        assertTrue(result.isSuccess)
        val searchResult = result.getOrThrow()
        assertEquals(1, searchResult.items.size)
        assertEquals("Pancake", searchResult.items[0].name)
    }

    @Test
    fun `searchRecipes returns failure on exception`() = runTest {
        val fakeDataSource = FakeRecipeDataSource().apply { shouldFail = true }
        val repository = RecipeRepositoryImpl(remoteDataSource = fakeDataSource)

        val result = repository.searchRecipes(
            query = "pancake", ingredientIds = emptyList(), categoryIds = emptyList(), page = 0, hitsPerPage = 20
        )

        assertTrue(result.isFailure)
        assertEquals("Network error", result.exceptionOrNull()?.message)
    }

    @Test
    fun `getAllCategories maps to domain and sorts by name case-insensitively`() = runTest {
        val repository = RecipeRepositoryImpl(remoteDataSource = FakeRecipeDataSource())

        val categories = repository.getAllCategories().getOrThrow()

        assertEquals(listOf(Category("7", "breakfast"), Category("9", "Dinner")), categories)
    }

    @Test
    fun `lookups return failure on exception`() = runTest {
        val repository = RecipeRepositoryImpl(remoteDataSource = FakeRecipeDataSource().apply { shouldFail = true })

        assertTrue(repository.getAllCategories().isFailure)
        assertTrue(repository.searchIngredients("gar", limit = 10).isFailure)
    }

    @Test
    fun `searchIngredients keeps Algolia relevance order and drops nameless records`() = runTest {
        val repository = RecipeRepositoryImpl(remoteDataSource = FakeRecipeDataSource())

        val ingredients = repository.searchIngredients("gar", limit = 10).getOrThrow()

        assertEquals(listOf(Ingredient("g", "Garlic"), Ingredient("gp", "Garlic Powder")), ingredients)
    }
}
