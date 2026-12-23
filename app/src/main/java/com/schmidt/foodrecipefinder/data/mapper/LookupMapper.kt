package com.schmidt.foodrecipefinder.data.mapper

import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaCategoryDto
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaIngredientDto
import com.schmidt.foodrecipefinder.domain.model.Category
import com.schmidt.foodrecipefinder.domain.model.Ingredient

fun AlgoliaIngredientDto.toDomain(): Ingredient = Ingredient(id = objectId, name = name.trim())

fun AlgoliaCategoryDto.toDomain(): Category = Category(id = objectId, name = name.trim())
