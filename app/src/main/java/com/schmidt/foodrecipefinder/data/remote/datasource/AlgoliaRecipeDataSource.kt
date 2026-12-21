package com.schmidt.foodrecipefinder.data.remote.datasource

import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaRecipeDto
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaSearchResponseDto

interface AlgoliaRecipeDataSource {
    suspend fun searchRecipes(
        query: String = "",
        ingredientIds: List<String> = emptyList(),
        categoryIds: List<String> = emptyList(),
        page: Int = 0,
        hitsPerPage: Int = 20
    ): AlgoliaSearchResponseDto<AlgoliaRecipeDto>

    suspend fun getRecipeById(id: String): AlgoliaRecipeDto?
}
