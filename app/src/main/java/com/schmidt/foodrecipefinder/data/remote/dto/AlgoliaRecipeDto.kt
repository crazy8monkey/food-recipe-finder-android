package com.schmidt.foodrecipefinder.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonTransformingSerializer
import kotlinx.serialization.json.jsonPrimitive

/**
 * Recipe record as stored in the Algolia index.
 */
@Serializable
data class AlgoliaRecipeDto(
    @SerialName("objectID") val objectId: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("url") val url: String = "",
    @SerialName("image") val image: String = "",
    @SerialName("attribution") val attribution: String = "",
    @SerialName("image_width") val imageWidth: Int = 0,
    @SerialName("image_height") val imageHeight: Int = 0,
    @Serializable(with = IdListSerializer::class)
    @SerialName("ingredientIds") val ingredientIds: List<String> = emptyList(),
    @Serializable(with = IdListSerializer::class)
    @SerialName("categoryIds") val categoryIds: List<String> = emptyList()
)

/**
 * Accepts ID arrays containing either strings or numbers (e.g. `[12, "34"]`)
 * and normalizes every element to a String.
 */
internal object IdListSerializer : JsonTransformingSerializer<List<String>>(
    ListSerializer(String.serializer())
) {
    override fun transformDeserialize(element: JsonElement): JsonElement =
        if (element is JsonArray) {
            JsonArray(element.map { JsonPrimitive(it.jsonPrimitive.content) })
        } else {
            element
        }
}
