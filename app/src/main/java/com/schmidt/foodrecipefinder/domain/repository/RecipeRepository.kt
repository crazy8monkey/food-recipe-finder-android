package com.schmidt.foodrecipefinder.domain.repository

import com.schmidt.foodrecipefinder.domain.model.Recipe
import com.schmidt.foodrecipefinder.domain.model.SearchResult

interface RecipeRepository {
    suspend fun searchRecipes(
        query: String = "",
        ingredients: List<String> = emptyList(),
        page: Int = 0,
        hitsPerPage: Int = 20
    ): Result<SearchResult<Recipe>>

    suspend fun searchRecipesByIngredients(
        ingredients: List<String>,
        page: Int = 0,
        hitsPerPage: Int = 20
    ): Result<SearchResult<Recipe>>

    suspend fun getRecipeById(id: String): Result<Recipe>
}
