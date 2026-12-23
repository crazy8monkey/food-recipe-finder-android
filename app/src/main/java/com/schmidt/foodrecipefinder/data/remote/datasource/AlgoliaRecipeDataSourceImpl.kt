package com.schmidt.foodrecipefinder.data.remote.datasource

import com.schmidt.foodrecipefinder.data.remote.client.AlgoliaApiClient
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaCategoryDto
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaIngredientDto
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaRecipeDto
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaSearchResponseDto

class AlgoliaRecipeDataSourceImpl(
    private val apiClient: AlgoliaApiClient
) : AlgoliaRecipeDataSource {

    override suspend fun searchRecipes(
        query: String,
        ingredientIds: List<String>,
        categoryIds: List<String>,
        page: Int,
        hitsPerPage: Int
    ): AlgoliaSearchResponseDto<AlgoliaRecipeDto> {
        return apiClient.searchRecipes(
            query = query,
            ingredientIds = ingredientIds,
            categoryIds = categoryIds,
            page = page,
            hitsPerPage = hitsPerPage
        )
    }

    override suspend fun searchIngredients(query: String, hitsPerPage: Int): List<AlgoliaIngredientDto> =
        apiClient.searchIngredients(query, hitsPerPage)

    override suspend fun getAllCategories(): List<AlgoliaCategoryDto> = apiClient.getAllCategories()
}
