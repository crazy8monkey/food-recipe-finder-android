package com.schmidt.foodrecipefinder.presentation.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.schmidt.foodrecipefinder.di.ServiceLocator
import com.schmidt.foodrecipefinder.domain.model.Recipe
import com.schmidt.foodrecipefinder.domain.usecase.SearchRecipesByIngredientsUseCase
import com.schmidt.foodrecipefinder.domain.usecase.SearchRecipesUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecipeListUiState(
    val ingredients: List<String> = emptyList(),
    val query: String = "",
    val recipes: List<Recipe> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

class RecipeListViewModel(
    private val searchRecipesUseCase: SearchRecipesUseCase = ServiceLocator.searchRecipesUseCase,
    private val searchRecipesByIngredientsUseCase: SearchRecipesByIngredientsUseCase = ServiceLocator.searchRecipesByIngredientsUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecipeListUiState())
    val uiState: StateFlow<RecipeListUiState> = _uiState.asStateFlow()

    fun addIngredient(ingredient: String) {
        val trimmed = ingredient.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { current ->
            current.copy(ingredients = current.ingredients + trimmed)
        }
        search()
    }

    fun updateIngredient(index: Int, newValue: String) {
        val trimmed = newValue.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { current ->
            val updated = current.ingredients.toMutableList()
            if (index in updated.indices) {
                updated[index] = trimmed
            }
            current.copy(ingredients = updated)
        }
        search()
    }

    fun removeIngredient(index: Int) {
        _uiState.update { current ->
            val updated = current.ingredients.toMutableList()
            if (index in updated.indices) {
                updated.removeAt(index)
            }
            current.copy(ingredients = updated)
        }
        search()
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(query = query) }
    }

    fun search() {
        val currentState = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            val result = if (currentState.ingredients.isNotEmpty()) {
                searchRecipesUseCase(
                    query = currentState.query,
                    ingredients = currentState.ingredients
                )
            } else if (currentState.query.isNotBlank()) {
                searchRecipesUseCase(
                    query = currentState.query
                )
            } else {
                searchRecipesByIngredientsUseCase(
                    ingredients = emptyList()
                )
            }

            result.fold(
                onSuccess = { searchResult ->
                    _uiState.update {
                        it.copy(
                            recipes = searchResult.items,
                            isLoading = false
                        )
                    }
                },
                onFailure = { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = throwable.localizedMessage ?: "Failed to load recipes"
                        )
                    }
                }
            )
        }
    }
}
