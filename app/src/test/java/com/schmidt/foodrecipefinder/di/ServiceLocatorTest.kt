package com.schmidt.foodrecipefinder.di

import com.schmidt.foodrecipefinder.data.repository.RecipeRepositoryImpl
import com.schmidt.foodrecipefinder.domain.model.Category
import com.schmidt.foodrecipefinder.testing.FakeRecipeRepository
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceLocatorTest {

    @After
    fun tearDown() {
        ServiceLocator.repositoryOverride = null
    }

    @Test
    fun `default repository is the Algolia-backed one and is shared`() {
        // Building it makes no network call; credentials are only fetched on the first search.
        val repository = ServiceLocator.recipeRepository

        assertTrue(repository is RecipeRepositoryImpl)
        assertSame(repository, ServiceLocator.recipeRepository)
    }

    @Test
    fun `use cases use the override repository when set`() = runTest {
        val fake = FakeRecipeRepository(categories = listOf(Category("k", "Korean")))
        ServiceLocator.repositoryOverride = fake

        assertSame(fake, ServiceLocator.recipeRepository)
        assertEquals("Korean", ServiceLocator.getCategoriesUseCase().getOrThrow().single().name)
        ServiceLocator.searchIngredientsUseCase("garlic")
        ServiceLocator.searchRecipesUseCase(categoryIds = listOf("k"))
        assertEquals(1, fake.ingredientSearches.size)
        assertEquals(listOf("k"), fake.recipeSearches.single().categoryIds)
    }
}
