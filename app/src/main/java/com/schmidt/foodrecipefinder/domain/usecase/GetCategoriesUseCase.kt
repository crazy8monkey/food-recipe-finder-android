package com.schmidt.foodrecipefinder.domain.usecase

import com.schmidt.foodrecipefinder.domain.model.Category
import com.schmidt.foodrecipefinder.domain.repository.RecipeRepository

/** All recipe categories (from the Algolia categories index), sorted by name. */
class GetCategoriesUseCase(
    private val repository: RecipeRepository
) {
    suspend operator fun invoke(): Result<List<Category>> = repository.getAllCategories()
}
