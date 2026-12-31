package com.schmidt.foodrecipefinder.presentation.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.schmidt.foodrecipefinder.presentation.util.openRecipeUrl
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.schmidt.foodrecipefinder.R
import com.schmidt.foodrecipefinder.domain.model.Recipe
import com.schmidt.foodrecipefinder.domain.model.Category
import com.schmidt.foodrecipefinder.presentation.components.CategoryFilterPanel
import com.schmidt.foodrecipefinder.presentation.components.Header
import com.schmidt.foodrecipefinder.presentation.components.RecipeCard
import com.schmidt.foodrecipefinder.presentation.components.IngredientsWidget

@Composable
fun RecipeListScreen(
    modifier: Modifier = Modifier,
    viewModel: RecipeListViewModel = viewModel(),
    // Defaults to opening the recipe's page in a Custom Tab over the app.
    onRecipeClick: ((Recipe) -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val openRecipe: (Recipe) -> Unit = onRecipeClick ?: { recipe -> openRecipeUrl(context, recipe.url) }

    RecipeListContent(
        uiState = uiState,
        onAddIngredient = viewModel::addIngredient,
        onRemoveIngredient = viewModel::removeIngredient,
        onRecipeClick = openRecipe,
        modifier = modifier,
        onIngredientQueryChange = viewModel::onIngredientQueryChange,
        onToggleCategory = viewModel::toggleCategory,
        onRetryCategories = viewModel::loadCategories,
        onLoadMore = viewModel::loadMore
    )
}

@Composable
fun RecipeListContent(
    uiState: RecipeListUiState,
    onAddIngredient: (String) -> Unit,
    onRemoveIngredient: (index: Int) -> Unit,
    onRecipeClick: (Recipe) -> Unit,
    modifier: Modifier = Modifier,
    onIngredientQueryChange: (String) -> Unit = {},
    onToggleCategory: (id: String) -> Unit = {},
    onRetryCategories: () -> Unit = {},
    onLoadMore: () -> Unit = {}
) {
    val listState = rememberLazyListState()

    // A failed page is retried with the Retry button, not automatically.
    val autoLoad by rememberUpdatedState(uiState.canLoadMore && uiState.loadMoreError == null)
    val loadMore by rememberUpdatedState(onLoadMore)
    // Near the end of the list (within LOAD_MORE_THRESHOLD rows), ask for the next page.
    // Reads layoutInfo in snapshotFlow so it sees the list *after* new items are laid out;
    // checking it during recomposition saw the old layout and chain-loaded page after page.
    LaunchedEffect(listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            // The item count is part of the key so a page that still leaves us near the end
            // (e.g. it all fits on screen) triggers one more load.
            (lastVisible >= info.totalItemsCount - 1 - LOAD_MORE_THRESHOLD) to info.totalItemsCount
        }
            .distinctUntilChanged()
            .collect { (nearEnd, _) -> if (nearEnd && autoLoad) loadMore() }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            Header(headerLogoRes = R.drawable.logo)
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "ingredients_widget") {
                    IngredientsWidget(
                        ingredients = uiState.ingredients,
                        onAddIngredient = onAddIngredient,
                        onRemoveIngredient = onRemoveIngredient,
                        // Results from the Algolia ingredients index for the current text.
                        suggestions = uiState.ingredientSuggestions.map { it.name },
                        onQueryChange = onIngredientQueryChange,
                        // If ingredient search is unavailable, fall back to free text.
                        restrictToSuggestions = !uiState.ingredientSearchFailed,
                        isSearching = uiState.isSearchingIngredients,
                    )
                }

                item(key = "category_filter") {
                    CategoryFilterPanel(
                        categories = uiState.categories,
                        selectedIds = uiState.selectedCategoryIds,
                        onToggleCategory = onToggleCategory,
                        isLoading = uiState.isLoadingCategories,
                        loadFailed = uiState.categoriesLoadFailed,
                        onRetry = onRetryCategories,
                    )
                }

                if (uiState.unmatchedIngredients.isNotEmpty()) {
                    item(key = "unmatched_ingredients") {
                        Text(
                            text = "Not used in search (unknown ingredient): " +
                                uiState.unmatchedIngredients.joinToString(", "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                if (uiState.isLoading) {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                if (uiState.error != null) {
                    item(key = "error") {
                        Text(
                            text = uiState.error,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                recipeStatusMessage(uiState)?.let { message ->
                    item(key = "recipe_status") {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                        )
                    }
                }

                items(
                    items = uiState.recipes,
                    key = { recipe -> recipe.id }
                ) { recipe ->
                    RecipeCard(
                        recipe = recipe,
                        onClick = { onRecipeClick(recipe) },
                        modifier = Modifier.animateItem()
                    )
                }

                when {
                    uiState.isLoadingMore -> item(key = "loading_more") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(32.dp))
                        }
                    }
                    uiState.loadMoreError != null -> item(key = "load_more_error") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Couldn't load more recipes.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onLoadMore) { Text("Retry") }
                        }
                    }
                }
            }
        }
    }
}


@Preview(showBackground = true)
@Composable
private fun RecipeListScreenPreview() {
    MaterialTheme {
        RecipeListContent(
            uiState = RecipeListUiState(
                ingredients = listOf("Garlic"),
                categories = listOf(Category("k", "Korean"), Category("t", "Thai"), Category("m", "Mexican")),
                selectedCategoryIds = listOf("k"),
                recipes = listOf(
                    Recipe(
                        id = "1",
                        name = "Pancakes",
                        attribution = "Example Kitchen"
                    )
                )
            ),
            onAddIngredient = {},
            onRemoveIngredient = {},
            onRecipeClick = {}
        )
    }
}

/** Start loading the next page when this many rows (or fewer) remain below the last visible one. */
private const val LOAD_MORE_THRESHOLD = 5

/**
 * The line above the recipe list:
 * - nothing selected (no ingredients or categories): "Find your Yum Yum"
 * - recipes found: "You found {total} yum yum's" (the total matches, not just the pages loaded)
 * - search done but nothing found: "No Yum Yum's yet, check back soon!"
 * Null while a search is loading or after it failed (the spinner / error is shown instead).
 */
internal fun recipeStatusMessage(state: RecipeListUiState): String? = when {
    !state.hasFilters -> "Find your Yum Yum"
    state.isLoading || state.error != null -> null
    state.recipes.isNotEmpty() -> "You found ${maxOf(state.totalHits, state.recipes.size)} yum yum's"
    else -> "No Yum Yum's yet, check back soon!"
}
