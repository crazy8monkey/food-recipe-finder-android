package com.schmidt.foodrecipefinder.domain.model

data class SearchResult<T>(
    val items: List<T>,
    val page: Int,
    val totalPages: Int,
    val totalHits: Int
)
