package com.schmidt.foodrecipefinder.domain.model

data class Recipe(
    val id: String,
    val name: String,
    val url: String = "",
    val image: String = "",
    val attribution: String = "",
    val imageWidth: Int = 0,
    val imageHeight: Int = 0,
    val ingredientIds: List<String> = emptyList(),
    val categoryIds: List<String> = emptyList()
)
