package com.schmidt.foodrecipefinder.data.mapper

import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaRecipeDto
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaSearchResponseDto
import com.schmidt.foodrecipefinder.domain.model.Recipe
import com.schmidt.foodrecipefinder.domain.model.SearchResult

private val MISSING_IMAGE_VALUES = setOf("", "empty")

fun AlgoliaRecipeDto.toDomain(): Recipe {
    return Recipe(
        id = objectId,
        name = name,
        url = url,
        image = image.takeUnless { it.trim() in MISSING_IMAGE_VALUES } ?: "",
        attribution = attribution,
        imageWidth = imageWidth,
        imageHeight = imageHeight,
        ingredientIds = ingredientIds,
        categoryIds = categoryIds
    )
}

fun AlgoliaSearchResponseDto<AlgoliaRecipeDto>.toDomain(): SearchResult<Recipe> {
    return SearchResult(
        items = hits.map { it.toDomain() },
        page = page,
        totalPages = nbPages,
        totalHits = nbHits
    )
}
