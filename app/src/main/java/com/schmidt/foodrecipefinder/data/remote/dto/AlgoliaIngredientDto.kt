package com.schmidt.foodrecipefinder.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Record in the ingredients index; [objectId] is what recipes reference in `ingredientIds`. */
@Serializable
data class AlgoliaIngredientDto(
    @SerialName("objectID") val objectId: String = "",
    @SerialName("name") val name: String = ""
)
