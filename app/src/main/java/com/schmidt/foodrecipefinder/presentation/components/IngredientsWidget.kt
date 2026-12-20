package com.schmidt.foodrecipefinder.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.sp
import com.schmidt.foodrecipefinder.ui.theme.AccentPink
import com.schmidt.foodrecipefinder.ui.theme.IngredientsPillText
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.schmidt.foodrecipefinder.ui.theme.HeaderNavyBlue

/**
 * Button-style widget for adding/updating ingredients.
 *
 * Renders as a full-width button showing the ingredient count; tapping it opens a bottom sheet
 * with the editor. The ingredient list is hoisted.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IngredientsWidget(
    ingredients: List<String>,
    onAddIngredient: (String) -> Unit,
    onUpdateIngredient: (index: Int, newValue: String) -> Unit,
    onRemoveIngredient: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Ingredients",
) {
    var showSheet by rememberSaveable { mutableStateOf(false) }

    Surface(
        onClick = { showSheet = true },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        shape = RoundedCornerShape(percent = 50),
        color = Color.White,
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "View/Add Ingredient(s)",
                style = MaterialTheme.typography.bodyLarge,
                fontSize = 18.sp,
                color = IngredientsPillText,
                modifier = Modifier.weight(1f),
            )
            PlusCircleIcon(
                modifier = Modifier
                    .padding(start = 12.dp)
                    .size(20.dp),
            )
        }
    }

    if (showSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White,
        ) {
            IngredientsEditor(
                ingredients = ingredients,
                onAddIngredient = onAddIngredient,
                onUpdateIngredient = onUpdateIngredient,
                onRemoveIngredient = onRemoveIngredient,
                title = title,
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding(),
            )
        }
    }
}

@Composable
private fun PlusCircleIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawCircle(color = AccentPink)
        val arm = size.minDimension * 0.25f
        val stroke = size.minDimension * 0.13f
        drawLine(Color.White, Offset(center.x - arm, center.y), Offset(center.x + arm, center.y), stroke, StrokeCap.Round)
        drawLine(Color.White, Offset(center.x, center.y - arm), Offset(center.x, center.y + arm), stroke, StrokeCap.Round)
    }
}

/**
 * Editor for adding ingredients and editing/removing existing ones.
 * Tapping "Edit" on a row loads it into the field and switches the primary button to "Update".
 */
@Composable
private fun IngredientsEditor(
    ingredients: List<String>,
    onAddIngredient: (String) -> Unit,
    onUpdateIngredient: (index: Int, newValue: String) -> Unit,
    onRemoveIngredient: (index: Int) -> Unit,
    title: String,
    modifier: Modifier = Modifier,
) {
    var input by rememberSaveable { mutableStateOf("") }
    var editingIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    val isEditing = editingIndex != null

    fun resetInput() {
        input = ""
        editingIndex = null
    }

    fun submit() {
        val value = input.trim()
        if (value.isEmpty()) return
        val index = editingIndex
        if (index != null) onUpdateIngredient(index, value) else onAddIngredient(value)
        resetInput()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = HeaderNavyBlue,
        )

        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(if (isEditing) "Update ingredient" else "Add an ingredient") },
            placeholder = { Text("e.g. 2 cups flour") },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            shape = RoundedCornerShape(6.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = HeaderNavyBlue,
                focusedLabelColor = HeaderNavyBlue,
                cursorColor = HeaderNavyBlue,
            ),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = ::submit,
                enabled = input.isNotBlank(),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(containerColor = HeaderNavyBlue),
            ) {
                Text(if (isEditing) "Update" else "Add")
            }
            if (isEditing) {
                TextButton(
                    onClick = ::resetInput,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Cancel", color = HeaderNavyBlue)
                }
            }
        }

        if (ingredients.isEmpty()) {
            Text(
                text = "No ingredients added yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column {
                ingredients.forEachIndexed { index, ingredient ->
                    if (index > 0) HorizontalDivider()
                    IngredientRow(
                        ingredient = ingredient,
                        isBeingEdited = index == editingIndex,
                        onEdit = {
                            editingIndex = index
                            input = ingredient
                        },
                        onRemove = {
                            when {
                                editingIndex == index -> resetInput()
                                editingIndex != null && editingIndex!! > index ->
                                    editingIndex = editingIndex!! - 1
                            }
                            onRemoveIngredient(index)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun IngredientRow(
    ingredient: String,
    isBeingEdited: Boolean,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = ingredient,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (isBeingEdited) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isBeingEdited) HeaderNavyBlue else MaterialTheme.colorScheme.onSurface,
        )
        TextButton(onClick = onEdit) {
            Text("Edit", color = HeaderNavyBlue)
        }
        TextButton(onClick = onRemove) {
            Text("Remove", color = MaterialTheme.colorScheme.error)
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
internal fun IngredientsWidgetPreview() {
    val ingredients = remember { mutableStateListOf("2 cups flour", "1 tsp salt", "3 eggs") }
    MaterialTheme {
        IngredientsWidget(
            ingredients = ingredients,
            onAddIngredient = { ingredients.add(it) },
            onUpdateIngredient = { i, value -> ingredients[i] = value },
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
            onUpdateIngredient = { _, _ -> },
            onRemoveIngredient = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
