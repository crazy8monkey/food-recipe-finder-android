package com.schmidt.foodrecipefinder.data.remote.datasource

import com.schmidt.foodrecipefinder.data.remote.client.AlgoliaApiClient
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

        override suspend fun getRecipeById(objectId: String): AlgoliaRecipeDto? {
            return if (objectId == "fake-1") {
                AlgoliaRecipeDto(objectId = "fake-1", name = "Fake Recipe")
            } else null
        }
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
    fun `getRecipeById returns recipe DTO when found`() = runTest {
        val fakeClient = FakeAlgoliaApiClient()
        val dataSource = AlgoliaRecipeDataSourceImpl(apiClient = fakeClient)

        val recipe = dataSource.getRecipeById("fake-1")
        assertEquals("Fake Recipe", recipe?.name)

        val notFound = dataSource.getRecipeById("unknown")
        assertEquals(null, notFound)
    }
}
