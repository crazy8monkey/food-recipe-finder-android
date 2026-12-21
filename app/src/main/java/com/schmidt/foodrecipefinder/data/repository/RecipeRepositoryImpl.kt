package com.schmidt.foodrecipefinder.data.repository

import com.schmidt.foodrecipefinder.data.mapper.toDomain
import com.schmidt.foodrecipefinder.data.remote.datasource.AlgoliaRecipeDataSource
import com.schmidt.foodrecipefinder.domain.model.Recipe
import com.schmidt.foodrecipefinder.domain.model.SearchResult
import com.schmidt.foodrecipefinder.domain.repository.RecipeRepository

class RecipeRepositoryImpl(
    private val remoteDataSource: AlgoliaRecipeDataSource
) : RecipeRepository {

    override suspend fun searchRecipes(
        query: String,
        ingredients: List<String>,
        page: Int,
        hitsPerPage: Int
    ): Result<SearchResult<Recipe>> {
        return runCatching {
            remoteDataSource.searchRecipes(
                query = query,
                // TODO: domain still passes ingredient names; resolve them to Algolia ingredient objectIDs.
                ingredientIds = ingredients,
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

    override suspend fun getRecipeById(id: String): Result<Recipe> {
        return runCatching {
            val dto = remoteDataSource.getRecipeById(id)
                ?: throw NoSuchElementException("Recipe with ID $id not found")
            dto.toDomain()
        }
    }
}
