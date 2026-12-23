package com.schmidt.foodrecipefinder.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Record in the categories index; [objectId] is what recipes reference in `categoryIds`. */
@Serializable
data class AlgoliaCategoryDto(
    @SerialName("objectID") val objectId: String = "",
    @SerialName("name") val name: String = ""
)
