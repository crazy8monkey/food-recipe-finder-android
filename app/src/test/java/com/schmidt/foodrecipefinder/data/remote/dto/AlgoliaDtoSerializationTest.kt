package com.schmidt.foodrecipefinder.data.remote.dto

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class AlgoliaDtoSerializationTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun recipe(fields: String) = json.decodeFromString<AlgoliaRecipeDto>("""{"objectID":"1",$fields}""")

    @Test
    fun `image dimensions accept ints, decimals, numeric strings and null`() {
        assertEquals(640, recipe(""""image_width":640,"image_height":480""").imageWidth)
        assertEquals(640, recipe(""""image_width":640.9""").imageWidth) // truncated
        assertEquals(480, recipe(""""image_height":"480"""").imageHeight)
        assertEquals(0, recipe(""""image_width":null""").imageWidth)
    }

    @Test
    fun `unparseable image dimensions become zero`() {
        assertEquals(0, recipe(""""image_width":"wide"""").imageWidth)
        assertEquals(0, recipe(""""image_height":{"px":3}""").imageHeight)
    }

    @Test
    fun `id lists accept numbers and strings and normalize to strings`() {
        val dto = recipe(""""ingredientIds":[12,"34"],"categoryIds":[7]""")

        assertEquals(listOf("12", "34"), dto.ingredientIds)
        assertEquals(listOf("7"), dto.categoryIds)
    }

    @Test(expected = SerializationException::class)
    fun `id list that isn't an array is rejected`() {
        recipe(""""ingredientIds":"12"""")
    }

    @Test
    fun `missing fields fall back to defaults`() {
        val dto = json.decodeFromString<AlgoliaRecipeDto>("{}")

        assertEquals(AlgoliaRecipeDto(), dto)
        assertEquals(emptyList<String>(), dto.ingredientIds)
    }

    @Test
    fun `lookup records read objectID and name`() {
        assertEquals(
            AlgoliaIngredientDto(objectId = "g", name = "Garlic"),
            json.decodeFromString<AlgoliaIngredientDto>("""{"objectID":"g","name":"Garlic","extra":1}"""),
        )
        assertEquals(
            AlgoliaCategoryDto(objectId = "k", name = "Korean"),
            json.decodeFromString<AlgoliaCategoryDto>("""{"objectID":"k","name":"Korean"}"""),
        )
        assertEquals(AlgoliaCategoryDto(), json.decodeFromString<AlgoliaCategoryDto>("{}"))
        assertEquals(AlgoliaIngredientDto(), json.decodeFromString<AlgoliaIngredientDto>("{}"))
    }
}
