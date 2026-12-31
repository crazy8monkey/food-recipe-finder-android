package com.schmidt.foodrecipefinder.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.schmidt.foodrecipefinder.R
import com.schmidt.foodrecipefinder.domain.model.Category
import com.schmidt.foodrecipefinder.ui.theme.HeaderNavyBlue

/**
 * Collapsible card (accordion) of category filter chips, collapsed by default. Any number can be
 * selected; recipes in at least one of them match. When collapsed, the header still shows what's
 * selected and how many.
 */
@Composable
fun CategoryFilterPanel(
    categories: List<Category>,
    selectedIds: List<String>,
    onToggleCategory: (id: String) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    loadFailed: Boolean = false,
    onRetry: () -> Unit = {},
    initiallyExpanded: Boolean = false,
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val selectedNames = selectedIds.mapNotNull { id -> categories.firstOrNull { it.id == id }?.name }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        // Only the header toggles, so a tap between chips doesn't collapse the panel.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = if (expanded) "Collapse categories" else "Expand categories") {
                    expanded = !expanded
                }
                .semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" }
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Categories", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (selectedNames.isEmpty()) "Any category" else "Selected: ${selectedNames.joinToString(", ")}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (selectedIds.isNotEmpty()) {
                Badge(
                    containerColor = HeaderNavyBlue,
                    contentColor = Color.White,
                    modifier = Modifier.semantics { contentDescription = "${selectedIds.size} selected" },
                ) {
                    Text(selectedIds.size.toString())
                }
            }
            Icon(
                painter = painterResource(R.drawable.ic_chevron_up),
                contentDescription = null,
                modifier = Modifier
                    .padding(start = 12.dp)
                    // Points down when collapsed, up when expanded.
                    .rotate(if (expanded) 0f else 180f),
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column {
                HorizontalDivider()
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    when {
                        categories.isNotEmpty() -> CategoryChips(categories, selectedIds, onToggleCategory)
                        isLoading -> CircularProgressIndicator(
                            modifier = Modifier
                                .size(24.dp)
                                .align(Alignment.Center),
                        )
                        loadFailed -> Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Couldn't load categories.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = onRetry) { Text("Retry") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryChips(
    categories: List<Category>,
    selectedIds: List<String>,
    onToggle: (String) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        categories.forEach { category ->
            val selected = category.id in selectedIds
            FilterChip(
                selected = selected,
                onClick = { onToggle(category.id) },
                label = { Text(category.name) },
                leadingIcon = if (selected) {
                    {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize),
                        )
                    }
                } else {
                    null
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = HeaderNavyBlue,
                    selectedLabelColor = Color.White,
                    selectedLeadingIconColor = Color.White,
                ),
            )
        }
    }
}

private val previewCategories = listOf(
    "Side Dish", "Korean", "German", "French", "Breakfast", "American", "African", "Tuscan",
    "Japanese", "Mediterranean", "Mexican", "Indian", "Caribbean", "Vietnamese", "Main Course",
).mapIndexed { i, name -> Category(id = "c$i", name = name) }

@Preview(showBackground = true, widthDp = 360)
@Composable
internal fun CategoryFilterPanelPreview() {
    val selected = remember { mutableStateListOf("c1") }
    MaterialTheme {
        CategoryFilterPanel(
            categories = previewCategories,
            selectedIds = selected,
            onToggleCategory = { id -> if (id in selected) selected.remove(id) else selected.add(id) },
            initiallyExpanded = true,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
internal fun CategoryFilterPanelCollapsedPreview() {
    MaterialTheme {
        CategoryFilterPanel(
            categories = previewCategories,
            selectedIds = listOf("c1", "c10"),
            onToggleCategory = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
internal fun CategoryFilterPanelFailedPreview() {
    MaterialTheme {
        CategoryFilterPanel(
            categories = emptyList(),
            selectedIds = emptyList(),
            onToggleCategory = {},
            loadFailed = true,
            initiallyExpanded = true,
            modifier = Modifier.padding(16.dp),
        )
    }
}
