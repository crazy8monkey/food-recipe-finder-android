package com.schmidt.foodrecipefinder.presentation.recipes

import android.app.Application
import android.content.Intent
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.schmidt.foodrecipefinder.domain.model.Category
import com.schmidt.foodrecipefinder.domain.model.Recipe
import com.schmidt.foodrecipefinder.domain.usecase.GetCategoriesUseCase
import com.schmidt.foodrecipefinder.domain.usecase.SearchIngredientsUseCase
import com.schmidt.foodrecipefinder.domain.usecase.SearchRecipesUseCase
import com.schmidt.foodrecipefinder.testing.FakeRecipeRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class RecipeListContentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val spinner = hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)
    private val fajitas = Recipe(id = "1", name = "Easy Steak Fajitas", url = "https://damndelicious.net/fajitas")

    private fun setContent(
        state: RecipeListUiState,
        onRecipeClick: (Recipe) -> Unit = {},
        onLoadMore: () -> Unit = {},
    ) {
        composeTestRule.setContent {
            MaterialTheme {
                RecipeListContent(
                    uiState = state,
                    onAddIngredient = {},
                    onRemoveIngredient = {},
                    onRecipeClick = onRecipeClick,
                    onLoadMore = onLoadMore,
                )
            }
        }
    }

    /** The footer sits below the fold on the test screen, so it isn't composed until scrolled to. */
    private fun scrollTo(key: String) {
        composeTestRule.onNode(hasScrollToKeyAction()).performScrollToKey(key)
    }

    @Test
    fun nothingSelected_promptsToSearch() {
        setContent(RecipeListUiState())

        composeTestRule.onNodeWithText("Find your Yum Yum").assertIsDisplayed()
    }

    @Test
    fun results_showCountAndCards_andTappingOnePassesTheRecipe() {
        var clicked: Recipe? = null
        setContent(
            RecipeListUiState(selectedCategoryIds = listOf("k"), recipes = listOf(fajitas), totalHits = 12, totalPages = 1),
            onRecipeClick = { clicked = it },
        )

        composeTestRule.onNodeWithText("You found 12 yum yum's").assertIsDisplayed()
        composeTestRule.onNodeWithText("Easy Steak Fajitas").performClick()

        assertEquals(fajitas, clicked)
    }

    @Test
    fun loading_showsSpinnerInsteadOfStatus() {
        setContent(RecipeListUiState(selectedCategoryIds = listOf("k"), isLoading = true))

        composeTestRule.onNode(spinner).assertExists()
        composeTestRule.onNodeWithText("No Yum Yum's yet", substring = true).assertDoesNotExist()
    }

    @Test
    fun error_isShown() {
        setContent(RecipeListUiState(selectedCategoryIds = listOf("k"), error = "Unable to reach Algolia"))

        composeTestRule.onNodeWithText("Unable to reach Algolia").assertIsDisplayed()
    }

    @Test
    fun unknownIngredients_areListedAsNotUsed() {
        setContent(RecipeListUiState(ingredients = listOf("unicorn")))

        composeTestRule.onNodeWithText("Not used in search (unknown ingredient): unicorn").assertIsDisplayed()
    }

    @Test
    fun loadingMore_showsFooterSpinner() {
        setContent(RecipeListUiState(selectedCategoryIds = listOf("k"), recipes = listOf(fajitas), isLoadingMore = true))
        scrollTo("loading_more")

        composeTestRule.onNode(spinner).assertExists()
    }

    @Test
    fun failedPage_retryLoadsMore() {
        var loads = 0
        setContent(
            RecipeListUiState(
                selectedCategoryIds = listOf("k"),
                recipes = listOf(fajitas),
                totalPages = 3,
                loadMoreError = "offline",
            ),
            onLoadMore = { loads++ },
        )
        // A failed page isn't retried automatically.
        assertEquals(0, loads)
        scrollTo("load_more_error")

        composeTestRule.onNodeWithText("Couldn't load more recipes.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Retry").performClick()

        assertEquals(1, loads)
    }

    @Test
    fun nearTheEndWithMorePages_loadsTheNextPage() {
        var loads = 0
        setContent(
            RecipeListUiState(selectedCategoryIds = listOf("k"), recipes = listOf(fajitas), page = 0, totalPages = 2),
            onLoadMore = { loads++ },
        )
        composeTestRule.waitForIdle()

        assertTrue(loads >= 1)
    }

    @Test
    fun lastPageLoaded_doesNotLoadMore() {
        var loads = 0
        setContent(
            RecipeListUiState(selectedCategoryIds = listOf("k"), recipes = listOf(fajitas), page = 1, totalPages = 2),
            onLoadMore = { loads++ },
        )
        composeTestRule.waitForIdle()

        assertEquals(0, loads)
    }

    @Test
    fun previewRenders() {
        composeTestRule.setContent { RecipeListScreenPreview() }

        composeTestRule.onNodeWithText("Pancakes").assertIsDisplayed()
    }

    @Test
    fun screen_withViewModel_opensTheTappedRecipeInACustomTab() {
        val repo = FakeRecipeRepository(categories = listOf(Category("k", "Korean")), recipes = listOf(fajitas))
        val viewModel = RecipeListViewModel(
            searchRecipesUseCase = SearchRecipesUseCase(repo),
            searchIngredientsUseCase = SearchIngredientsUseCase(repo),
            getCategoriesUseCase = GetCategoriesUseCase(repo),
        )
        viewModel.toggleCategory("k")
        composeTestRule.setContent { MaterialTheme { RecipeListScreen(viewModel = viewModel) } }

        composeTestRule.onNodeWithText("Easy Steak Fajitas").performClick()

        val started = shadowOf(ApplicationProvider.getApplicationContext<Application>()).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, started.action)
        assertEquals(fajitas.url, started.dataString)
    }
}
