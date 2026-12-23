package com.schmidt.foodrecipefinder.domain.usecase

import com.schmidt.foodrecipefinder.domain.model.Ingredient
import com.schmidt.foodrecipefinder.domain.repository.RecipeRepository

/** Finds ingredients matching what the user typed, via the Algolia ingredients index. */
class SearchIngredientsUseCase(
    private val repository: RecipeRepository
) {
    /** Blank queries return no suggestions without a network call. */
    suspend operator fun invoke(query: String, limit: Int = DEFAULT_LIMIT): Result<List<Ingredient>> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return Result.success(emptyList())
        return repository.searchIngredients(trimmed, limit)
    }

    companion object {
        const val DEFAULT_LIMIT = 10
    }
}
