package com.schmidt.foodrecipefinder.domain.usecase

import com.schmidt.foodrecipefinder.domain.model.Recipe
import com.schmidt.foodrecipefinder.domain.model.SearchResult
import com.schmidt.foodrecipefinder.domain.repository.RecipeRepository

class SearchRecipesUseCase(
    private val repository: RecipeRepository
) {
    suspend operator fun invoke(
        query: String = "",
        ingredients: List<String> = emptyList(),
        page: Int = 0,
        hitsPerPage: Int = 20
    ): Result<SearchResult<Recipe>> {
        return repository.searchRecipes(
            query = query.trim(),
            ingredients = ingredients.filter { it.isNotBlank() },
            page = page,
            hitsPerPage = hitsPerPage
        )
    }
}
