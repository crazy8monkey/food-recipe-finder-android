package com.schmidt.foodrecipefinder.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.schmidt.foodrecipefinder.domain.model.Recipe
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RecipeCardTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun setCard(recipe: Recipe, onClick: () -> Unit = {}) {
        composeTestRule.setContent {
            MaterialTheme { RecipeCard(recipe = recipe, onClick = onClick) }
        }
    }

    @Test
    fun showsNameAndAttribution() {
        setCard(Recipe(id = "1", name = "Easy Steak Fajitas", attribution = "Damn Delicious"))

        composeTestRule.onNodeWithText("Easy Steak Fajitas").assertIsDisplayed()
        composeTestRule.onNodeWithText("By Damn Delicious").assertIsDisplayed()
    }

    @Test
    fun blankAttribution_hidesTheByLine() {
        setCard(Recipe(id = "1", name = "Pancakes", attribution = " "))

        composeTestRule.onNodeWithText("By", substring = true).assertDoesNotExist()
    }

    @Test
    fun noRemoveButton() {
        setCard(Recipe(id = "1", name = "Pancakes"))

        composeTestRule.onNodeWithText("Remove?").assertDoesNotExist()
    }

    @Test
    fun tappingTheCardCallsOnClick() {
        var clicks = 0
        setCard(Recipe(id = "1", name = "Pancakes"), onClick = { clicks++ })

        composeTestRule.onNodeWithText("Pancakes").performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun recipeWithImage_stillShowsItsText() {
        // A local path, so the test never goes to the network; the placeholder stays underneath.
        setCard(Recipe(id = "1", name = "Noodle Soup", image = "file:///does-not-exist.jpg"))

        composeTestRule.onNodeWithText("Noodle Soup").assertIsDisplayed()
    }

    @Test
    fun previewRenders() {
        composeTestRule.setContent { RecipeCardPreview() }

        composeTestRule.onNodeWithText("Onglet Steak with Green Peppercorn Sauce").assertIsDisplayed()
    }
}
