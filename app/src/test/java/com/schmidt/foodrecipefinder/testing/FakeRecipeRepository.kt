package com.schmidt.foodrecipefinder.testing

import com.schmidt.foodrecipefinder.domain.model.Category
import com.schmidt.foodrecipefinder.domain.model.Ingredient
import com.schmidt.foodrecipefinder.domain.model.Recipe
import com.schmidt.foodrecipefinder.domain.model.SearchResult
import com.schmidt.foodrecipefinder.domain.repository.RecipeRepository

/** In-memory [RecipeRepository] that records what it was asked and fails every call when [failure] is set. */
class FakeRecipeRepository(
    var recipes: List<Recipe> = emptyList(),
    var ingredients: List<Ingredient> = emptyList(),
    var categories: List<Category> = emptyList(),
    var failure: Throwable? = null,
) : RecipeRepository {

    data class RecipeSearch(
        val query: String,
        val ingredientIds: List<String>,
        val categoryIds: List<String>,
        val page: Int,
        val hitsPerPage: Int,
    )

    val recipeSearches = mutableListOf<RecipeSearch>()
    val ingredientSearches = mutableListOf<Pair<String, Int>>()
    var categoryLoads = 0
        private set

    override suspend fun searchRecipes(
        query: String,
        ingredientIds: List<String>,
        categoryIds: List<String>,
        page: Int,
        hitsPerPage: Int,
    ): Result<SearchResult<Recipe>> {
        recipeSearches += RecipeSearch(query, ingredientIds, categoryIds, page, hitsPerPage)
        return respond { SearchResult(recipes, page, totalPages = if (recipes.isEmpty()) 0 else 1, totalHits = recipes.size) }
    }

    override suspend fun searchIngredients(query: String, limit: Int): Result<List<Ingredient>> {
        ingredientSearches += query to limit
        return respond { ingredients.filter { it.name.contains(query, ignoreCase = true) }.take(limit) }
    }

    override suspend fun getAllCategories(): Result<List<Category>> {
        categoryLoads++
        return respond { categories }
    }

    private fun <T> respond(value: () -> T): Result<T> = failure?.let { Result.failure(it) } ?: Result.success(value())
}
