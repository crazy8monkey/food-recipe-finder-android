package com.schmidt.foodrecipefinder.presentation.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.schmidt.foodrecipefinder.R
import com.schmidt.foodrecipefinder.presentation.components.Header
import com.schmidt.foodrecipefinder.presentation.components.IngredientsWidget

@Composable
fun RecipeListScreen(
    onRecipeClick: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val placeholderRecipes = listOf("1" to "Sample Recipe 1", "2" to "Sample Recipe 2")
    // TODO: move to a ViewModel once ingredients drive recipe search
    val ingredients = remember { mutableStateListOf<String>() }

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
                        ingredients = ingredients,
                        onAddIngredient = { ingredients.add(it) },
                        onUpdateIngredient = { index, value -> ingredients[index] = value },
                        onRemoveIngredient = { ingredients.removeAt(it) },
                    )
                }
                items(
                    items = placeholderRecipes,
                    key = { (id, _) -> id }
                ) { (id, title) ->
                    ElevatedCard(
                        onClick = { onRecipeClick(id) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier.padding(16.dp)
                        )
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
        RecipeListScreen()
    }
}