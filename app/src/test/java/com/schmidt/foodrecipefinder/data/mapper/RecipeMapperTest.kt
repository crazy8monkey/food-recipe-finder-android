package com.schmidt.foodrecipefinder.data.mapper

import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaRecipeDto
import com.schmidt.foodrecipefinder.data.remote.dto.AlgoliaSearchResponseDto
import org.junit.Assert.assertEquals
import org.junit.Test

class RecipeMapperTest {

    @Test
    fun `toDomain maps AlgoliaRecipeDto to Recipe correctly`() {
        val dto = AlgoliaRecipeDto(
            objectId = "recipe-123",
            name = "Tomato Soup",
            url = "https://example.com/tomato-soup",
            image = "https://example.com/soup.jpg",
            attribution = "Example Kitchen",
            imageWidth = 640,
            imageHeight = 480,
            ingredientIds = listOf("1", "2", "3"),
            categoryIds = listOf("10", "20")
        )

        val recipe = dto.toDomain()

        assertEquals("recipe-123", recipe.id)
        assertEquals("Tomato Soup", recipe.name)
        assertEquals("https://example.com/tomato-soup", recipe.url)
        assertEquals("https://example.com/soup.jpg", recipe.image)
        assertEquals("Example Kitchen", recipe.attribution)
        assertEquals(640, recipe.imageWidth)
        assertEquals(480, recipe.imageHeight)
        assertEquals(listOf("1", "2", "3"), recipe.ingredientIds)
        assertEquals(listOf("10", "20"), recipe.categoryIds)
    }

    @Test
    fun `toDomain normalizes empty image placeholder to blank string`() {
        val recipe = AlgoliaRecipeDto(objectId = "1", name = "No Image", image = "empty").toDomain()

        assertEquals("", recipe.image)
    }

    @Test
    fun `toDomain maps AlgoliaSearchResponseDto to SearchResult correctly`() {
        val dto1 = AlgoliaRecipeDto(objectId = "1", name = "Recipe 1")
        val dto2 = AlgoliaRecipeDto(objectId = "2", name = "Recipe 2")

        val responseDto = AlgoliaSearchResponseDto(
            hits = listOf(dto1, dto2),
            page = 1,
            nbPages = 5,
            nbHits = 100,
            hitsPerPage = 20
        )

        val searchResult = responseDto.toDomain()

        assertEquals(2, searchResult.items.size)
        assertEquals("Recipe 1", searchResult.items[0].name)
        assertEquals("Recipe 2", searchResult.items[1].name)
        assertEquals(1, searchResult.page)
        assertEquals(5, searchResult.totalPages)
        assertEquals(100, searchResult.totalHits)
    }
}
