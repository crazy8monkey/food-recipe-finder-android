package com.schmidt.foodrecipefinder.domain.repository

import com.schmidt.foodrecipefinder.domain.model.Category
import com.schmidt.foodrecipefinder.domain.model.Ingredient
import com.schmidt.foodrecipefinder.domain.model.Recipe
import com.schmidt.foodrecipefinder.domain.model.SearchResult

/** Defaults for paging and limits live in the use cases, which are the only callers. */
interface RecipeRepository {
    /**
     * @param ingredientIds Ingredient ids (from [searchIngredients]); recipes must contain all.
     * @param categoryIds Category ids (from [getAllCategories]); recipes must be in at least one.
     */
    suspend fun searchRecipes(
        query: String,
        ingredientIds: List<String>,
        categoryIds: List<String>,
        page: Int,
        hitsPerPage: Int
    ): Result<SearchResult<Recipe>>

    /** Up to [limit] ingredients matching [query], best match first (Algolia ranking). */
    suspend fun searchIngredients(query: String, limit: Int): Result<List<Ingredient>>

    /** All categories, sorted by name. Their ids are what recipes reference in `categoryIds`. */
    suspend fun getAllCategories(): Result<List<Category>>
}
