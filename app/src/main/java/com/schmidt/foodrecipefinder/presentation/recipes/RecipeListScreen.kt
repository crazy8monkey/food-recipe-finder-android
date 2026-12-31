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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.schmidt.foodrecipefinder.R
import com.schmidt.foodrecipefinder.domain.model.Recipe
import com.schmidt.foodrecipefinder.domain.model.Category
import com.schmidt.foodrecipefinder.presentation.components.CategoryFilterPanel
import com.schmidt.foodrecipefinder.presentation.components.Header
import com.schmidt.foodrecipefinder.presentation.components.IngredientsWidget

@Composable
fun RecipeListScreen(
    onRecipeClick: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: RecipeListViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    RecipeListContent(
        uiState = uiState,
        onAddIngredient = viewModel::addIngredient,
        onRemoveIngredient = viewModel::removeIngredient,
        onRecipeClick = onRecipeClick,
        modifier = modifier,
        onIngredientQueryChange = viewModel::onIngredientQueryChange,
        onToggleCategory = viewModel::toggleCategory,
        onRetryCategories = viewModel::loadCategories
    )
}

@Composable
fun RecipeListContent(
    uiState: RecipeListUiState,
    onAddIngredient: (String) -> Unit,
    onRemoveIngredient: (index: Int) -> Unit,
    onRecipeClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onIngredientQueryChange: (String) -> Unit = {},
    onToggleCategory: (id: String) -> Unit = {},
    onRetryCategories: () -> Unit = {}
) {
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

                if (!uiState.isLoading && uiState.recipes.isEmpty() && uiState.hasFilters) {
                    item(key = "empty_recipes") {
                        Text(
                            text = "No recipes found matching your ingredients and categories.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                items(
                    items = uiState.recipes,
                    key = { recipe -> recipe.id }
                ) { recipe ->
                    RecipeCard(
                        recipe = recipe,
                        onClick = { onRecipeClick(recipe.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RecipeCard(
    recipe: Recipe,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = recipe.name,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold
                )
            )
            if (recipe.attribution.isNotBlank()) {
                Text(
                    text = recipe.attribution,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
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
