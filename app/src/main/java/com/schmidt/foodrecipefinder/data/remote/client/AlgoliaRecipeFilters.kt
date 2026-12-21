package com.schmidt.foodrecipefinder.data.remote.client

/**
 * Builds the Algolia `filters` expression for recipe searches.
 *
 * - Ingredients are AND-ed: a recipe must contain every selected ingredient.
 * - Categories are OR-ed in a group: a recipe may be in any selected category.
 *
 * Example: `ingredientIds:1 AND ingredientIds:2 AND (categoryIds:7 OR categoryIds:9)`
 */
object AlgoliaRecipeFilters {

    private const val INGREDIENT_ATTRIBUTE = "ingredientIds"
    private const val CATEGORY_ATTRIBUTE = "categoryIds"

    /** Returns the filters expression, or `null` when there is nothing to filter on. */
    fun build(ingredientIds: List<String>, categoryIds: List<String>): String? {
        val ingredientFilter = ingredientIds.clean()
            .joinToString(" AND ") { "$INGREDIENT_ATTRIBUTE:$it" }

        val categoryFilter = categoryIds.clean()
            .takeIf { it.isNotEmpty() }
            ?.joinToString(separator = " OR ", prefix = "(", postfix = ")") { "$CATEGORY_ATTRIBUTE:$it" }
            .orEmpty()

        return listOf(ingredientFilter, categoryFilter)
            .filter { it.isNotEmpty() }
            .joinToString(" AND ")
            .ifEmpty { null }
    }

    private fun List<String>.clean(): List<String> =
        map { it.trim() }.filter { it.isNotEmpty() }.distinct()
}
