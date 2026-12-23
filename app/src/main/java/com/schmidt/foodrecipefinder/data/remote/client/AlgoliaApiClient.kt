package com.schmidt.foodrecipefinder.data.remote.client

import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaCategoryDto
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaIngredientDto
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

    /**
     * Searches the ingredients index for [query] (Algolia ranking, typo tolerance, prefix matching).
     * Empty when no credentials are available.
     */
    suspend fun searchIngredients(query: String, hitsPerPage: Int = 10): List<AlgoliaIngredientDto>

    /** Every record in the categories index. Empty when no credentials are available. */
    suspend fun getAllCategories(): List<AlgoliaCategoryDto>
}
