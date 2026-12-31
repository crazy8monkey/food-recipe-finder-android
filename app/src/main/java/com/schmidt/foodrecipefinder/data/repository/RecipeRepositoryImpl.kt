package com.schmidt.foodrecipefinder.data.repository

import com.schmidt.foodrecipefinder.data.mapper.toDomain
import com.schmidt.foodrecipefinder.data.remote.datasource.AlgoliaRecipeDataSource
import com.schmidt.foodrecipefinder.domain.model.Category
import com.schmidt.foodrecipefinder.domain.model.Ingredient
import com.schmidt.foodrecipefinder.domain.model.Recipe
import com.schmidt.foodrecipefinder.domain.model.SearchResult
import com.schmidt.foodrecipefinder.domain.repository.RecipeRepository

class RecipeRepositoryImpl(
    private val remoteDataSource: AlgoliaRecipeDataSource
) : RecipeRepository {

    override suspend fun searchRecipes(
        query: String,
        ingredientIds: List<String>,
        categoryIds: List<String>,
        page: Int,
        hitsPerPage: Int
    ): Result<SearchResult<Recipe>> {
        return runCatching {
            remoteDataSource.searchRecipes(
                query = query,
                ingredientIds = ingredientIds,
                categoryIds = categoryIds,
                page = page,
                hitsPerPage = hitsPerPage
            ).toDomain()
        }
    }

    override suspend fun searchRecipesByIngredients(
        ingredients: List<String>,
        page: Int,
        hitsPerPage: Int
    ): Result<SearchResult<Recipe>> {
        return runCatching {
            remoteDataSource.searchRecipes(
                query = "",
                // TODO: domain still passes ingredient names; resolve them to Algolia ingredient objectIDs.
                ingredientIds = ingredients,
                page = page,
                hitsPerPage = hitsPerPage
            ).toDomain()
        }
    }

    override suspend fun searchIngredients(query: String, limit: Int): Result<List<Ingredient>> {
        return runCatching {
            // Keep Algolia's relevance order; just drop records without a usable name.
            remoteDataSource.searchIngredients(query, limit)
                .map { it.toDomain() }
                .filter { it.name.isNotBlank() }
        }
    }

    override suspend fun getAllCategories(): Result<List<Category>> {
        return runCatching {
            remoteDataSource.getAllCategories()
                .map { it.toDomain() }
                .sortedBy { it.name.lowercase() }
        }
    }
}
