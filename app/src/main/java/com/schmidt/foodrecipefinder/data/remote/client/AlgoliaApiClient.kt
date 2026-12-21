package com.schmidt.foodrecipefinder.data.remote.client

import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaRecipeDto
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaSearchResponseDto

interface AlgoliaApiClient {
    /**
     * @param ingredientIds Recipes must contain **all** of these ingredients (AND).
     * @param categoryIds Recipes must be in **any** of these categories (OR).
     */
    suspend fun searchRecipes(
        query: String = "",
        ingredientIds: List<String> = emptyList(),
        categoryIds: List<String> = emptyList(),
        page: Int = 0,
        hitsPerPage: Int = 20
    ): AlgoliaSearchResponseDto<AlgoliaRecipeDto>

    suspend fun getRecipeById(objectId: String): AlgoliaRecipeDto?
}
