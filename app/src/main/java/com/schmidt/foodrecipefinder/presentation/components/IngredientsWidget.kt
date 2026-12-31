package com.schmidt.foodrecipefinder.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.schmidt.foodrecipefinder.R
import com.schmidt.foodrecipefinder.ui.theme.HeaderNavyBlue

/**
 * Ingredient search: a Material outlined text field with an autocomplete dropdown
 * ([ExposedDropdownMenuBox]), and the picked ingredients as removable input chips below it.
 *
 * Search is driven by the caller (e.g. the Algolia ingredients index):
 * @param onQueryChange Called with the text as the user types; the caller searches with it.
 * @param suggestions Ingredient names matching the current text, best first, as returned by the
 * search. Already-added ingredients are hidden.
 * @param restrictToSuggestions When true, only a suggested ingredient can be added, so each one
 * maps to an ingredient id. When false (default), any free text can be added.
 * @param isSearching True while results for the current text are loading.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IngredientsWidget(
    ingredients: List<String>,
    onAddIngredient: (String) -> Unit,
    onRemoveIngredient: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
    suggestions: List<String> = emptyList(),
    onQueryChange: (String) -> Unit = {},
    restrictToSuggestions: Boolean = false,
    isSearching: Boolean = false,
) {
    var input by rememberSaveable { mutableStateOf("") }
    var menuOpen by remember { mutableStateOf(false) }

    fun setInput(value: String) {
        input = value
        menuOpen = value.isNotBlank()
        onQueryChange(value)
    }

    // Names already picked aren't suggested again.
    val taken = ingredients.map { it.lowercase() }.toSet()
    val matches = if (input.isBlank()) emptyList() else visibleSuggestions(suggestions, taken)
    // What Done adds. When restricted: an exact match, else the top (best-ranked) suggestion.
    val resolved: String? = when {
        !restrictToSuggestions -> input.trim().takeIf { it.isNotEmpty() }
        else -> matches.firstOrNull { it.equals(input.trim(), ignoreCase = true) }
            ?: matches.firstOrNull()
    }
    val noMatch = restrictToSuggestions && input.isNotBlank() && !isSearching && matches.isEmpty()

    fun commit(value: String) {
        onAddIngredient(value)
        setInput("")
    }

    Column(modifier = modifier.fillMaxWidth()) {
        ExposedDropdownMenuBox(
            expanded = menuOpen && matches.isNotEmpty(),
            onExpandedChange = { menuOpen = it && input.isNotBlank() },
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = ::setInput,
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable),
                singleLine = true,
                label = { Text(if (ingredients.isEmpty()) "Add an ingredient" else "Add another ingredient") },
                placeholder = { Text(if (restrictToSuggestions) "e.g. garlic" else "e.g. 2 cups flour") },
                leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
                trailingIcon = when {
                    isSearching && input.isNotBlank() -> {
                        {
                            CircularProgressIndicator(
                                color = HeaderNavyBlue,
                                strokeWidth = 2.dp,
                                modifier = Modifier
                                    .size(20.dp)
                                    .semantics { contentDescription = "Searching ingredients" },
                            )
                        }
                    }
                    input.isNotEmpty() -> {
                        {
                            IconButton(onClick = { setInput("") }) {
                                Icon(painterResource(R.drawable.ic_close), contentDescription = "Clear text")
                            }
                        }
                    }
                    else -> null
                },
                supportingText = if (noMatch) {
                    { Text("No matching ingredient for \"${input.trim()}\"") }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    // Autocorrect rewrites partial words ("papr" -> "paper") and fights the search.
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { resolved?.let(::commit) }),
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = HeaderNavyBlue,
                    focusedLabelColor = HeaderNavyBlue,
                    focusedLeadingIconColor = HeaderNavyBlue,
                    cursorColor = HeaderNavyBlue,
                ),
            )

            ExposedDropdownMenu(
                expanded = menuOpen && matches.isNotEmpty(),
                onDismissRequest = { menuOpen = false },
                containerColor = Color.White,
            ) {
                matches.forEach { name ->
                    // The row Done would add is highlighted.
                    val isDoneTarget = restrictToSuggestions && name == resolved
                    DropdownMenuItem(
                        text = { Text(highlightMatch(name, input.trim())) },
                        onClick = { commit(name) },
                        modifier = if (isDoneTarget) {
                            Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                        } else {
                            Modifier
                        },
                    )
                }
            }
        }

        if (ingredients.isNotEmpty()) {
            IngredientChips(
                ingredients = ingredients,
                onRemove = onRemoveIngredient,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

/** Picked ingredients as Material input chips; tapping a chip (or its ✕) removes it. */
@Composable
private fun IngredientChips(
    ingredients: List<String>,
    onRemove: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ingredients.forEachIndexed { index, ingredient ->
            InputChip(
                selected = false,
                onClick = { onRemove(index) },
                label = { Text(ingredient) },
                trailingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = "Remove $ingredient",
                        modifier = Modifier.size(InputChipDefaults.IconSize),
                    )
                },
            )
        }
    }
}

/**
 * Search results to show: keeps the search's ranking, hides [taken] (already-added) names and
 * duplicates, and caps the list at [limit].
 */
internal fun visibleSuggestions(
    suggestions: List<String>,
    taken: Set<String> = emptySet(),
    limit: Int = MAX_SUGGESTIONS,
): List<String> =
    suggestions
        .filter { it.isNotBlank() && it.lowercase() !in taken }
        .distinctBy { it.lowercase() }
        .take(limit)

private const val MAX_SUGGESTIONS = 5

/** [name] with the first case-insensitive occurrence of [query] in bold (typo matches stay plain). */
internal fun highlightMatch(name: String, query: String): AnnotatedString = buildAnnotatedString {
    append(name)
    val start = if (query.isBlank()) -1 else name.indexOf(query, ignoreCase = true)
    if (start >= 0) addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, start + query.length)
}

@Preview(showBackground = true, widthDp = 360)
@Composable
internal fun IngredientsWidgetPreview() {
    val ingredients = remember { mutableStateListOf("Garlic", "Olive Oil", "Garbanzo Beans") }
    MaterialTheme {
        IngredientsWidget(
            ingredients = ingredients,
            onAddIngredient = { ingredients.add(it) },
            onRemoveIngredient = { ingredients.removeAt(it) },
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
internal fun IngredientsWidgetEmptyPreview() {
    MaterialTheme {
        IngredientsWidget(
            ingredients = emptyList(),
            onAddIngredient = {},
            onRemoveIngredient = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
internal fun IngredientChipsPreview() {
    MaterialTheme {
        IngredientChips(
            ingredients = listOf("Garlic", "Garbanzo Beans", "Garam Masala", "Olive Oil", "Salt"),
            onRemove = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
