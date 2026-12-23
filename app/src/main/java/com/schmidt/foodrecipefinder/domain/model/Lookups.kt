package com.schmidt.foodrecipefinder.domain.model

/** An ingredient. [id] matches the values stored in a recipe's `ingredientIds`. */
data class Ingredient(
    val id: String,
    val name: String
)

/** A recipe category. [id] matches the values stored in a recipe's `categoryIds`. */
data class Category(
    val id: String,
    val name: String
)
