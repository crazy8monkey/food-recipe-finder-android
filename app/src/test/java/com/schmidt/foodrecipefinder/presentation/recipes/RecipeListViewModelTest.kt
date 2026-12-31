package com.schmidt.foodrecipefinder.presentation.recipes

import com.schmidt.foodrecipefinder.domain.model.Category
import com.schmidt.foodrecipefinder.domain.model.Ingredient
import com.schmidt.foodrecipefinder.domain.model.Recipe
import com.schmidt.foodrecipefinder.domain.model.SearchResult
import com.schmidt.foodrecipefinder.domain.repository.RecipeRepository
import com.schmidt.foodrecipefinder.domain.usecase.GetCategoriesUseCase
import com.schmidt.foodrecipefinder.domain.usecase.SearchIngredientsUseCase
import com.schmidt.foodrecipefinder.domain.usecase.SearchRecipesByIngredientsUseCase
import com.schmidt.foodrecipefinder.domain.usecase.SearchRecipesUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecipeListViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    /** Fake ingredients index: case-insensitive "contains" match, like a simplified Algolia. */
    private class FakeRecipeRepository(
        private val ingredientsIndex: List<Ingredient> = listOf(
            Ingredient("id-garlic", "Garlic"),
            Ingredient("id-garlic-powder", "Garlic Powder"),
            Ingredient("id-oil", "Olive Oil"),
        ),
        private val ingredientSearchFails: Boolean = false,
        private val categories: List<Category> = listOf(
            Category("id-korean", "Korean"),
            Category("id-thai", "Thai"),
        ),
        var categoriesFail: Boolean = false
    ) : RecipeRepository {
        val ingredientQueries = mutableListOf<String>()
        val searchedIngredientIds = mutableListOf<List<String>>()
        val searchedCategoryIds = mutableListOf<List<String>>()

        override suspend fun searchIngredients(query: String, limit: Int): Result<List<Ingredient>> {
            ingredientQueries += query
            if (ingredientSearchFails) return Result.failure(RuntimeException("offline"))
            return Result.success(ingredientsIndex.filter { it.name.contains(query, ignoreCase = true) }.take(limit))
        }

        override suspend fun searchRecipes(
            query: String,
            ingredientIds: List<String>,
            categoryIds: List<String>,
            page: Int,
            hitsPerPage: Int
        ): Result<SearchResult<Recipe>> {
            searchedIngredientIds += ingredientIds
            searchedCategoryIds += categoryIds
            return Result.success(SearchResult(listOf(Recipe(id = "r1", name = "Aglio e Olio")), 0, 1, 1))
        }

        override suspend fun searchRecipesByIngredients(
            ingredients: List<String>,
            page: Int,
            hitsPerPage: Int
        ): Result<SearchResult<Recipe>> = Result.success(SearchResult(emptyList(), 0, 0, 0))

        override suspend fun getAllCategories(): Result<List<Category>> =
            if (categoriesFail) Result.failure(RuntimeException("offline")) else Result.success(categories)
    }

    private fun viewModel(repository: RecipeRepository) = RecipeListViewModel(
        searchRecipesUseCase = SearchRecipesUseCase(repository),
        searchRecipesByIngredientsUseCase = SearchRecipesByIngredientsUseCase(repository),
        searchIngredientsUseCase = SearchIngredientsUseCase(repository),
        getCategoriesUseCase = GetCategoriesUseCase(repository)
    )

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `typing queries the ingredients index after the debounce and exposes the results`() = runTest(dispatcher) {
        val repo = FakeRecipeRepository()
        val vm = viewModel(repo)

        vm.onIngredientQueryChange("g")
        vm.onIngredientQueryChange("ga")
        vm.onIngredientQueryChange("gar")
        advanceTimeBy(RecipeListViewModel.INGREDIENT_SEARCH_DEBOUNCE_MILLIS - 1)
        assertTrue(repo.ingredientQueries.isEmpty()) // still within the debounce window
        assertTrue(vm.uiState.value.isSearchingIngredients) // already "searching", so no "no match" flash

        advanceUntilIdle()

        assertEquals(listOf("gar"), repo.ingredientQueries) // only the final text was searched
        assertEquals(listOf("Garlic", "Garlic Powder"), vm.uiState.value.ingredientSuggestions.map { it.name })
        assertFalse(vm.uiState.value.isSearchingIngredients)
    }

    @Test
    fun `picking a suggestion searches recipes by its Algolia id`() = runTest(dispatcher) {
        val repo = FakeRecipeRepository()
        val vm = viewModel(repo)

        vm.onIngredientQueryChange("garlic")
        advanceUntilIdle()
        vm.addIngredient("Garlic")
        advanceUntilIdle()

        vm.onIngredientQueryChange("olive")
        advanceUntilIdle()
        vm.addIngredient("olive oil") // case-insensitive
        advanceUntilIdle()

        assertEquals(listOf("id-garlic", "id-oil"), repo.searchedIngredientIds.last())
        assertTrue(vm.uiState.value.unmatchedIngredients.isEmpty())
        assertTrue(vm.uiState.value.ingredientSuggestions.isEmpty()) // cleared after picking
    }

    @Test
    fun `blank query clears suggestions without calling Algolia`() = runTest(dispatcher) {
        val repo = FakeRecipeRepository()
        val vm = viewModel(repo)

        vm.onIngredientQueryChange("   ")
        advanceUntilIdle()

        assertTrue(repo.ingredientQueries.isEmpty())
        assertTrue(vm.uiState.value.ingredientSuggestions.isEmpty())
    }

    @Test
    fun `failed ingredient search enables free-text fallback and reports unmatched names`() = runTest(dispatcher) {
        val repo = FakeRecipeRepository(ingredientSearchFails = true)
        val vm = viewModel(repo)

        vm.onIngredientQueryChange("garlic")
        advanceUntilIdle()
        assertTrue(vm.uiState.value.ingredientSearchFailed)

        vm.addIngredient("garlic")
        advanceUntilIdle()

        assertEquals(listOf("garlic"), vm.uiState.value.unmatchedIngredients)
        assertEquals(emptyList<String>(), repo.searchedIngredientIds.last())
    }

    @Test
    fun `categories load on start and toggling one filters recipes by its id`() = runTest(dispatcher) {
        val repo = FakeRecipeRepository()
        val vm = viewModel(repo)
        advanceUntilIdle()

        assertEquals(listOf("Korean", "Thai"), vm.uiState.value.categories.map { it.name })

        vm.toggleCategory("id-thai")
        vm.toggleCategory("id-korean")
        advanceUntilIdle()
        assertEquals(listOf("id-thai", "id-korean"), repo.searchedCategoryIds.last())
        assertEquals(listOf("Thai", "Korean"), vm.uiState.value.selectedCategoryNames)

        vm.toggleCategory("id-thai") // deselect
        advanceUntilIdle()
        assertEquals(listOf("id-korean"), repo.searchedCategoryIds.last())
    }

    /** Recipes index with [total] hits, served [hitsPerPage] at a time like Algolia. */
    private class PagedRecipeRepository(private val total: Int, var failPages: Boolean = false) : RecipeRepository {
        val requestedPages = mutableListOf<Int>()

        override suspend fun searchRecipes(
            query: String,
            ingredientIds: List<String>,
            categoryIds: List<String>,
            page: Int,
            hitsPerPage: Int
        ): Result<SearchResult<Recipe>> {
            requestedPages += page
            if (failPages && page > 0) return Result.failure(RuntimeException("offline"))
            val items = (page * hitsPerPage until minOf(total, (page + 1) * hitsPerPage))
                .map { Recipe(id = "r$it", name = "Recipe $it") }
            val totalPages = (total + hitsPerPage - 1) / hitsPerPage
            return Result.success(SearchResult(items, page, totalPages, total))
        }

        override suspend fun searchRecipesByIngredients(ingredients: List<String>, page: Int, hitsPerPage: Int) =
            searchRecipes("", ingredients, emptyList(), page, hitsPerPage)

        override suspend fun searchIngredients(query: String, limit: Int): Result<List<Ingredient>> =
            Result.success(emptyList())

        override suspend fun getAllCategories(): Result<List<Category>> =
            Result.success(listOf(Category("id-korean", "Korean")))
    }

    @Test
    fun `search loads 20 recipes and loadMore appends the next 20 until the last page`() = runTest(dispatcher) {
        val repo = PagedRecipeRepository(total = 45)
        val vm = viewModel(repo)
        advanceUntilIdle()

        vm.toggleCategory("id-korean")
        advanceUntilIdle()
        assertEquals(20, vm.uiState.value.recipes.size)
        assertEquals(45, vm.uiState.value.totalHits)
        assertTrue(vm.uiState.value.canLoadMore)

        vm.loadMore()
        vm.loadMore() // ignored: a page is already loading
        advanceUntilIdle()
        assertEquals(40, vm.uiState.value.recipes.size)

        vm.loadMore()
        advanceUntilIdle()
        assertEquals(45, vm.uiState.value.recipes.size)
        assertEquals("r44", vm.uiState.value.recipes.last().id)
        assertFalse(vm.uiState.value.canLoadMore)

        vm.loadMore() // no more pages
        advanceUntilIdle()
        assertEquals(listOf(0, 1, 2), repo.requestedPages)
    }

    @Test
    fun `a new search starts again from the first page`() = runTest(dispatcher) {
        val repo = PagedRecipeRepository(total = 45)
        val vm = viewModel(repo)
        vm.toggleCategory("id-korean")
        advanceUntilIdle()
        vm.loadMore()
        advanceUntilIdle()

        vm.toggleCategory("id-thai") // filters changed
        advanceUntilIdle()

        assertEquals(20, vm.uiState.value.recipes.size)
        assertEquals(0, vm.uiState.value.page)
    }

    @Test
    fun `failed page keeps loaded recipes and can be retried`() = runTest(dispatcher) {
        val repo = PagedRecipeRepository(total = 45, failPages = true)
        val vm = viewModel(repo)
        vm.toggleCategory("id-korean")
        advanceUntilIdle()

        vm.loadMore()
        advanceUntilIdle()
        assertEquals(20, vm.uiState.value.recipes.size)
        assertTrue(vm.uiState.value.loadMoreError != null)

        repo.failPages = false
        vm.loadMore()
        advanceUntilIdle()
        assertEquals(40, vm.uiState.value.recipes.size)
        assertEquals(null, vm.uiState.value.loadMoreError)
    }

    @Test
    fun `failed category load can be retried`() = runTest(dispatcher) {
        val repo = FakeRecipeRepository(categoriesFail = true)
        val vm = viewModel(repo)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.categoriesLoadFailed)

        repo.categoriesFail = false
        vm.loadCategories()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.categoriesLoadFailed)
        assertEquals(2, vm.uiState.value.categories.size)
    }
}
