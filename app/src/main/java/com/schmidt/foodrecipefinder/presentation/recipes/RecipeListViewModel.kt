package com.schmidt.foodrecipefinder.presentation.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.schmidt.foodrecipefinder.di.ServiceLocator
import com.schmidt.foodrecipefinder.domain.model.Category
import com.schmidt.foodrecipefinder.domain.model.Ingredient
import com.schmidt.foodrecipefinder.domain.model.Recipe
import com.schmidt.foodrecipefinder.domain.model.SearchResult
import com.schmidt.foodrecipefinder.domain.usecase.GetCategoriesUseCase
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
    /** All categories from the Algolia categories index, sorted by name. */
    val categories: List<Category> = emptyList(),
    /** Ids of the categories the user picked, in the order picked. */
    val selectedCategoryIds: List<String> = emptyList(),
    val isLoadingCategories: Boolean = false,
    val categoriesLoadFailed: Boolean = false,
    val query: String = "",
    val recipes: List<Recipe> = emptyList(),
    /** True while the first page of a new search loads. */
    val isLoading: Boolean = false,
    val error: String? = null,
    /** Last page loaded (0-based) and paging totals from Algolia. */
    val page: Int = 0,
    val totalPages: Int = 0,
    val totalHits: Int = 0,
    /** True while the next page loads (lazy loading as the user scrolls). */
    val isLoadingMore: Boolean = false,
    val loadMoreError: String? = null
) {
    val canLoadMore: Boolean
        get() = !isLoading && page + 1 < totalPages

    val hasFilters: Boolean
        get() = ingredients.isNotEmpty() || selectedCategoryIds.isNotEmpty()

    /** Names of the picked categories, in the order picked. */
    val selectedCategoryNames: List<String>
        get() = selectedCategoryIds.mapNotNull { id -> categories.firstOrNull { it.id == id }?.name }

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
    private val getCategoriesUseCase: GetCategoriesUseCase = ServiceLocator.getCategoriesUseCase,
    /** Wait this long after the last keystroke before querying the ingredients index. */
    ingredientSearchDebounceMillis: Long = INGREDIENT_SEARCH_DEBOUNCE_MILLIS
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecipeListUiState())
    val uiState: StateFlow<RecipeListUiState> = _uiState.asStateFlow()

    private val ingredientQuery = MutableStateFlow("")
    private var searchJob: Job? = null
    private var loadMoreJob: Job? = null

    init {
        viewModelScope.launch {
            ingredientQuery
                .debounce(ingredientSearchDebounceMillis)
                // A newer query cancels the in-flight request for an older one.
                .collectLatest { query -> searchIngredients(query) }
        }
        loadCategories()
    }

    /** Loads the category list; call again to retry after a failure. */
    fun loadCategories() {
        if (_uiState.value.isLoadingCategories) return
        _uiState.update { it.copy(isLoadingCategories = true, categoriesLoadFailed = false) }
        viewModelScope.launch {
            val result = getCategoriesUseCase()
            _uiState.update { state ->
                result.fold(
                    onSuccess = { state.copy(categories = it, isLoadingCategories = false) },
                    onFailure = { state.copy(isLoadingCategories = false, categoriesLoadFailed = true) }
                )
            }
        }
    }

    /** Selects or deselects a category and re-runs the recipe search. */
    fun toggleCategory(categoryId: String) {
        _uiState.update { state ->
            val selected = state.selectedCategoryIds
            state.copy(
                selectedCategoryIds = if (categoryId in selected) selected - categoryId else selected + categoryId
            )
        }
        search()
    }

    /** Called as the user types in the ingredient field. */
    fun onIngredientQueryChange(query: String) {
        val trimmed = query.trim()
        // Same search text (e.g. only a trailing space added): nothing new to search.
        if (trimmed == ingredientQuery.value) return
        ingredientQuery.value = trimmed
        _uiState.update {
            if (trimmed.isEmpty()) {
                it.copy(ingredientSuggestions = emptyList(), isSearchingIngredients = false)
            } else {
                // Searching from the first keystroke, so the UI doesn't flash "no match" during the debounce.
                it.copy(isSearchingIngredients = true)
            }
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

    private suspend fun fetchRecipes(state: RecipeListUiState, page: Int): Result<SearchResult<Recipe>> =
        if (state.hasFilters || state.query.isNotBlank()) {
            searchRecipesUseCase(
                query = state.query,
                ingredientIds = state.selectedIngredientIds,
                categoryIds = state.selectedCategoryIds,
                page = page,
                hitsPerPage = PAGE_SIZE
            )
        } else {
            searchRecipesByIngredientsUseCase(
                ingredients = emptyList(),
                page = page,
                hitsPerPage = PAGE_SIZE
            )
        }

    /** Starts a new search from the first page, replacing the current results. */
    fun search() {
        // Only the latest search matters, e.g. when several ingredients are added at once.
        searchJob?.cancel()
        // A page of the previous search must not be appended to the new results.
        loadMoreJob?.cancel()
        val currentState = _uiState.value
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, isLoadingMore = false, loadMoreError = null) }

            val result = fetchRecipes(currentState, page = 0)

            // The repository's runCatching swallows cancellation; don't publish a superseded result.
            ensureActive()

            result.fold(
                onSuccess = { searchResult ->
                    _uiState.update {
                        it.copy(
                            recipes = searchResult.items,
                            page = 0,
                            totalPages = searchResult.totalPages,
                            totalHits = searchResult.totalHits,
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

    /**
     * Loads the next [PAGE_SIZE] recipes of the current search and appends them. Called as the user
     * scrolls near the end of the list; ignored while a page is loading or when there are no more.
     */
    fun loadMore() {
        val currentState = _uiState.value
        if (!currentState.canLoadMore || currentState.isLoadingMore || loadMoreJob?.isActive == true) return
        val nextPage = currentState.page + 1
        // Mark as loading before launching, so a second call right after this one is ignored.
        _uiState.update { it.copy(isLoadingMore = true, loadMoreError = null) }
        loadMoreJob = viewModelScope.launch {
            val result = fetchRecipes(currentState, page = nextPage)
            ensureActive()

            _uiState.update { state ->
                result.fold(
                    onSuccess = { searchResult ->
                        state.copy(
                            // distinctBy: the index can shift between pages; keeps LazyColumn keys unique.
                            recipes = (state.recipes + searchResult.items).distinctBy { it.id },
                            page = nextPage,
                            totalPages = searchResult.totalPages,
                            totalHits = searchResult.totalHits,
                            isLoadingMore = false
                        )
                    },
                    onFailure = { throwable ->
                        state.copy(
                            isLoadingMore = false,
                            loadMoreError = throwable.localizedMessage ?: "Failed to load more recipes"
                        )
                    }
                )
            }
        }
    }

    /** Records the id of [name] if it matches one of the Algolia [suggestions] (case-insensitive). */
    private fun Map<String, String>.withResolved(name: String, suggestions: List<Ingredient>): Map<String, String> {
        val match = suggestions.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: return this
        return this + (name.lowercase() to match.id)
    }

    companion object {
        const val INGREDIENT_SEARCH_DEBOUNCE_MILLIS = 250L
        /** Recipes per page (initial load and each lazy-loaded page). */
        const val PAGE_SIZE = 20
    }
}
