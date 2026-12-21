package com.schmidt.foodrecipefinder.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AlgoliaSearchResponseDto<T>(
    @SerialName("hits") val hits: List<T> = emptyList(),
    @SerialName("page") val page: Int = 0,
    @SerialName("nbPages") val nbPages: Int = 0,
    @SerialName("nbHits") val nbHits: Int = 0,
    @SerialName("hitsPerPage") val hitsPerPage: Int = 20
)
