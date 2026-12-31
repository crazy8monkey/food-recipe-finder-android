package com.schmidt.foodrecipefinder.di

import androidx.annotation.VisibleForTesting
import com.schmidt.foodrecipefinder.data.remote.api.ApiClient
import com.schmidt.foodrecipefinder.data.remote.client.AlgoliaApiClientImpl
import com.schmidt.foodrecipefinder.data.remote.datasource.AlgoliaRecipeDataSourceImpl
import com.schmidt.foodrecipefinder.data.repository.RecipeRepositoryImpl
import com.schmidt.foodrecipefinder.domain.repository.RecipeRepository
import com.schmidt.foodrecipefinder.domain.usecase.GetCategoriesUseCase
import com.schmidt.foodrecipefinder.domain.usecase.SearchIngredientsUseCase
import com.schmidt.foodrecipefinder.domain.usecase.SearchRecipesUseCase

/** Wires the app's dependencies. One repository (and so one cached Algolia client) per process. */
object ServiceLocator {

    private val defaultRepository: RecipeRepository by lazy {
        // Algolia credentials come from the backend (`GET mobile/algolia`) on first use.
        val algoliaClient = AlgoliaApiClientImpl(configProvider = { ApiClient.mobileApi.getAlgoliaConfig() })
        RecipeRepositoryImpl(remoteDataSource = AlgoliaRecipeDataSourceImpl(apiClient = algoliaClient))
    }

    /** Replaces the real repository (e.g. with a fake in UI tests); set back to null to restore it. */
    @VisibleForTesting
    @Volatile
    var repositoryOverride: RecipeRepository? = null

    val recipeRepository: RecipeRepository
        get() = repositoryOverride ?: defaultRepository

    val searchRecipesUseCase: SearchRecipesUseCase
        get() = SearchRecipesUseCase(recipeRepository)

    val searchIngredientsUseCase: SearchIngredientsUseCase
        get() = SearchIngredientsUseCase(recipeRepository)

    val getCategoriesUseCase: GetCategoriesUseCase
        get() = GetCategoriesUseCase(recipeRepository)
}
