package com.schmidt.foodrecipefinder

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import com.schmidt.foodrecipefinder.di.ServiceLocator
import com.schmidt.foodrecipefinder.domain.model.Category
import com.schmidt.foodrecipefinder.testing.FakeRecipeRepository
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MainActivityTest {

    @get:Rule
    val composeTestRule = createEmptyComposeRule()

    @Before
    fun setUp() {
        // No network in tests: the app talks to an in-memory repository.
        ServiceLocator.repositoryOverride = FakeRecipeRepository(categories = listOf(Category("k", "Korean")))
    }

    @After
    fun tearDown() {
        ServiceLocator.repositoryOverride = null
    }

    @Test
    fun launch_showsTheRecipeFinder() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeTestRule.onNodeWithContentDescription("FoodRecipeFinder logo").assertIsDisplayed()
            composeTestRule.onNodeWithText("Add an ingredient").assertIsDisplayed()
            composeTestRule.onNodeWithText("Find your Yum Yum").assertIsDisplayed()

            composeTestRule.onNodeWithText("Categories").performClick()
            composeTestRule.onNodeWithText("Korean").assertIsDisplayed()
        }
    }
}
