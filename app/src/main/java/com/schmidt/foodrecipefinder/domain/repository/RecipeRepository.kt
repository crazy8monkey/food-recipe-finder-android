package com.schmidt.foodrecipefinder.domain.repository

import com.schmidt.foodrecipefinder.domain.model.Category
import com.schmidt.foodrecipefinder.domain.model.Ingredient
import com.schmidt.foodrecipefinder.domain.model.Recipe
import com.schmidt.foodrecipefinder.domain.model.SearchResult

interface RecipeRepository {
    /**
     * @param ingredientIds Ingredient ids (from [searchIngredients]); recipes must contain all.
     * @param categoryIds Category ids (from [getAllCategories]); recipes must be in at least one.
     */
    suspend fun searchRecipes(
        query: String = "",
        ingredientIds: List<String> = emptyList(),
        categoryIds: List<String> = emptyList(),
        page: Int = 0,
        hitsPerPage: Int = 20
    ): Result<SearchResult<Recipe>>

    suspend fun searchRecipesByIngredients(
        ingredients: List<String>,
        page: Int = 0,
        hitsPerPage: Int = 20
    ): Result<SearchResult<Recipe>>

    /** Ingredients matching [query], best match first (Algolia ranking on the ingredients index). */
    suspend fun searchIngredients(query: String, limit: Int = 10): Result<List<Ingredient>>

    /** All categories, sorted by name. Their ids are what recipes reference in `categoryIds`. */
    suspend fun getAllCategories(): Result<List<Category>>
}
