package com.schmidt.foodrecipefinder.presentation.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.schmidt.foodrecipefinder.di.ServiceLocator
import com.schmidt.foodrecipefinder.domain.model.Ingredient
import com.schmidt.foodrecipefinder.domain.model.Recipe
import com.schmidt.foodrecipefinder.domain.usecase.SearchIngredientsUseCase
import com.schmidt.foodrecipefinder.domain.usecase.SearchRecipesByIngredientsUseCase
import com.schmidt.foodrecipefinder.domain.usecase.SearchRecipesUseCase
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecipeListUiState(
    /** Ingredient names the user picked (shown in the widget). */
    val ingredients: List<String> = emptyList(),
    /** Lower-cased ingredient name -> Algolia ingredient id, for every picked ingredient we could resolve. */
    val ingredientIdsByName: Map<String, String> = emptyMap(),
    /** Algolia ingredients-index results for what the user is currently typing. */
    val ingredientSuggestions: List<Ingredient> = emptyList(),
    val isSearchingIngredients: Boolean = false,
    /** True when the last ingredient search failed (e.g. offline); the widget then allows free text. */
    val ingredientSearchFailed: Boolean = false,
    val query: String = "",
    val recipes: List<Recipe> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
) {
    val hasFilters: Boolean
        get() = ingredients.isNotEmpty()

    /** Ids of the picked ingredients, for the Algolia `ingredientIds` filter. */
    val selectedIngredientIds: List<String>
        get() = ingredients.mapNotNull { ingredientIdsByName[it.lowercase()] }.distinct()

    /** Picked names that don't map to an Algolia ingredient, so they can't be used as filters. */
    val unmatchedIngredients: List<String>
        get() = ingredients.filter { it.lowercase() !in ingredientIdsByName }
}

@OptIn(FlowPreview::class)
class RecipeListViewModel(
    private val searchRecipesUseCase: SearchRecipesUseCase = ServiceLocator.searchRecipesUseCase,
    private val searchRecipesByIngredientsUseCase: SearchRecipesByIngredientsUseCase = ServiceLocator.searchRecipesByIngredientsUseCase,
    private val searchIngredientsUseCase: SearchIngredientsUseCase = ServiceLocator.searchIngredientsUseCase,
    /** Wait this long after the last keystroke before querying the ingredients index. */
    ingredientSearchDebounceMillis: Long = INGREDIENT_SEARCH_DEBOUNCE_MILLIS
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecipeListUiState())
    val uiState: StateFlow<RecipeListUiState> = _uiState.asStateFlow()

    private val ingredientQuery = MutableStateFlow("")
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            ingredientQuery
                .debounce(ingredientSearchDebounceMillis)
                .distinctUntilChanged()
                // A newer query cancels the in-flight request for an older one.
                .collectLatest { query -> searchIngredients(query) }
        }
    }

    /** Called as the user types in the ingredient field. */
    fun onIngredientQueryChange(query: String) {
        ingredientQuery.value = query.trim()
        if (query.isBlank()) {
            _uiState.update { it.copy(ingredientSuggestions = emptyList(), isSearchingIngredients = false) }
        }
    }

    private suspend fun searchIngredients(query: String) {
        if (query.isEmpty()) return
        _uiState.update { it.copy(isSearchingIngredients = true) }
        val result = searchIngredientsUseCase(query)
        // Superseded by a newer query: drop this result.
        if (query != ingredientQuery.value) return
        _uiState.update { state ->
            result.fold(
                onSuccess = { found ->
                    state.copy(
                        ingredientSuggestions = found,
                        isSearchingIngredients = false,
                        ingredientSearchFailed = false
                    )
                },
                onFailure = {
                    state.copy(
                        ingredientSuggestions = emptyList(),
                        isSearchingIngredients = false,
                        ingredientSearchFailed = true
                    )
                }
            )
        }
    }

    fun addIngredient(ingredient: String) {
        val trimmed = ingredient.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { current ->
            current.copy(
                ingredients = current.ingredients + trimmed,
                ingredientIdsByName = current.ingredientIdsByName.withResolved(trimmed, current.ingredientSuggestions)
            )
        }
        onIngredientQueryChange("")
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
            current.copy(
                ingredients = updated,
                ingredientIdsByName = current.ingredientIdsByName.withResolved(trimmed, current.ingredientSuggestions)
            )
        }
        onIngredientQueryChange("")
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
        // Only the latest search matters, e.g. when several ingredients are added at once.
        searchJob?.cancel()
        val currentState = _uiState.value
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            val result = if (currentState.hasFilters || currentState.query.isNotBlank()) {
                searchRecipesUseCase(
                    query = currentState.query,
                    ingredientIds = currentState.selectedIngredientIds
                )
            } else {
                searchRecipesByIngredientsUseCase(
                    ingredients = emptyList()
                )
            }

            // The repository's runCatching swallows cancellation; don't publish a superseded result.
            ensureActive()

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

    /** Records the id of [name] if it matches one of the Algolia [suggestions] (case-insensitive). */
    private fun Map<String, String>.withResolved(name: String, suggestions: List<Ingredient>): Map<String, String> {
        val match = suggestions.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: return this
        return this + (name.lowercase() to match.id)
    }

    companion object {
        const val INGREDIENT_SEARCH_DEBOUNCE_MILLIS = 250L
    }
}
