package com.schmidt.foodrecipefinder.data.repository

import com.schmidt.foodrecipefinder.data.remote.datasource.AlgoliaRecipeDataSource
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaRecipeDto
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaSearchResponseDto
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

        override suspend fun getRecipeById(id: String): AlgoliaRecipeDto? {
            if (shouldFail) throw RuntimeException("Network error")
            return if (id == "rec-1") AlgoliaRecipeDto(objectId = "rec-1", name = "Pancake") else null
        }
    }

    @Test
    fun `searchRecipes returns successful result on data source success`() = runTest {
        val fakeDataSource = FakeRecipeDataSource()
        val repository = RecipeRepositoryImpl(remoteDataSource = fakeDataSource)

        val result = repository.searchRecipes(query = "pancake", ingredients = listOf("flour", "milk"))

        assertTrue(result.isSuccess)
        val searchResult = result.getOrThrow()
        assertEquals(1, searchResult.items.size)
        assertEquals("Pancake", searchResult.items[0].name)
    }

    @Test
    fun `searchRecipes returns failure on exception`() = runTest {
        val fakeDataSource = FakeRecipeDataSource().apply { shouldFail = true }
        val repository = RecipeRepositoryImpl(remoteDataSource = fakeDataSource)

        val result = repository.searchRecipes(query = "pancake")

        assertTrue(result.isFailure)
        assertEquals("Network error", result.exceptionOrNull()?.message)
    }

    @Test
    fun `getRecipeById returns failure when recipe is not found`() = runTest {
        val fakeDataSource = FakeRecipeDataSource()
        val repository = RecipeRepositoryImpl(remoteDataSource = fakeDataSource)

        val result = repository.getRecipeById("unknown-id")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is NoSuchElementException)
    }
}
