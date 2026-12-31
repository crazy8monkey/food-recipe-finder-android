package com.schmidt.foodrecipefinder.data.remote.datasource

import com.schmidt.foodrecipefinder.data.remote.client.AlgoliaApiClient
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaCategoryDto
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaIngredientDto
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaRecipeDto
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaSearchResponseDto
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class AlgoliaRecipeDataSourceImplTest {

    private class FakeAlgoliaApiClient : AlgoliaApiClient {
        var lastQuery: String? = null
        var lastIngredientIds: List<String>? = null
        var lastCategoryIds: List<String>? = null
        var lastPage: Int? = null
        var lastHitsPerPage: Int? = null

        override suspend fun searchRecipes(
            query: String,
            ingredientIds: List<String>,
            categoryIds: List<String>,
            page: Int,
            hitsPerPage: Int
        ): AlgoliaSearchResponseDto<AlgoliaRecipeDto> {
            lastQuery = query
            lastIngredientIds = ingredientIds
            lastCategoryIds = categoryIds
            lastPage = page
            lastHitsPerPage = hitsPerPage

            return AlgoliaSearchResponseDto(
                hits = listOf(AlgoliaRecipeDto(objectId = "fake-1", name = "Fake Recipe")),
                page = page,
                nbPages = 1,
                nbHits = 1
            )
        }

        var lastIngredientQuery: String? = null
        var lastIngredientHitsPerPage: Int? = null

        override suspend fun searchIngredients(query: String, hitsPerPage: Int): List<AlgoliaIngredientDto> {
            lastIngredientQuery = query
            lastIngredientHitsPerPage = hitsPerPage
            return listOf(AlgoliaIngredientDto(objectId = "101", name = "Garlic"))
        }

        override suspend fun getAllCategories(): List<AlgoliaCategoryDto> =
            listOf(AlgoliaCategoryDto(objectId = "7", name = "Dinner"))
    }

    @Test
    fun `searchRecipes forwards ingredient and category ids to the client`() = runTest {
        val fakeClient = FakeAlgoliaApiClient()
        val dataSource = AlgoliaRecipeDataSourceImpl(apiClient = fakeClient)

        val result = dataSource.searchRecipes(
            query = "pasta",
            ingredientIds = listOf("101", "102"),
            categoryIds = listOf("7"),
            page = 0,
            hitsPerPage = 10
        )

        assertEquals("pasta", fakeClient.lastQuery)
        assertEquals(listOf("101", "102"), fakeClient.lastIngredientIds)
        assertEquals(listOf("7"), fakeClient.lastCategoryIds)
        assertEquals(0, fakeClient.lastPage)
        assertEquals(10, fakeClient.lastHitsPerPage)
        assertEquals(1, result.hits.size)
        assertEquals("Fake Recipe", result.hits[0].name)
    }

    @Test
    fun `searchIngredients forwards the query and limit`() = runTest {
        val fakeClient = FakeAlgoliaApiClient()
        val dataSource = AlgoliaRecipeDataSourceImpl(fakeClient)

        assertEquals(listOf("Garlic"), dataSource.searchIngredients("gar", hitsPerPage = 3).map { it.name })
        assertEquals("gar", fakeClient.lastIngredientQuery)
        assertEquals(3, fakeClient.lastIngredientHitsPerPage)
    }

    @Test
    fun `getAllCategories returns the client's categories`() = runTest {
        val categories = AlgoliaRecipeDataSourceImpl(FakeAlgoliaApiClient()).getAllCategories()

        assertEquals(listOf(AlgoliaCategoryDto(objectId = "7", name = "Dinner")), categories)
    }
}
