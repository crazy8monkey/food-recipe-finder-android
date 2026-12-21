package com.schmidt.foodrecipefinder.domain.usecase

import com.schmidt.foodrecipefinder.domain.model.Recipe
import com.schmidt.foodrecipefinder.domain.model.SearchResult
import com.schmidt.foodrecipefinder.domain.repository.RecipeRepository

class SearchRecipesByIngredientsUseCase(
    private val repository: RecipeRepository
) {
    suspend operator fun invoke(
        ingredients: List<String>,
        page: Int = 0,
        hitsPerPage: Int = 20
    ): Result<SearchResult<Recipe>> {
        val cleanIngredients = ingredients.filter { it.isNotBlank() }
        if (cleanIngredients.isEmpty()) {
            return Result.success(SearchResult(emptyList(), page = 0, totalPages = 0, totalHits = 0))
        }
        return repository.searchRecipesByIngredients(
            ingredients = cleanIngredients,
            page = page,
            hitsPerPage = hitsPerPage
        )
    }
}
