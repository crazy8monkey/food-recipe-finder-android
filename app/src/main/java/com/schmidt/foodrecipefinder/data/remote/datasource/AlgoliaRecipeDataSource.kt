package com.schmidt.foodrecipefinder.data.remote.datasource

import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaCategoryDto
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaIngredientDto
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaRecipeDto
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaSearchResponseDto

interface AlgoliaRecipeDataSource {
    suspend fun searchRecipes(
        query: String,
        ingredientIds: List<String>,
        categoryIds: List<String>,
        page: Int,
        hitsPerPage: Int
    ): AlgoliaSearchResponseDto<AlgoliaRecipeDto>

    suspend fun searchIngredients(query: String, hitsPerPage: Int): List<AlgoliaIngredientDto>

    suspend fun getAllCategories(): List<AlgoliaCategoryDto>
}
