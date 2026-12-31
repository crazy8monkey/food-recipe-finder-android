package com.schmidt.foodrecipefinder.di

import com.schmidt.foodrecipefinder.data.remote.api.ApiClient
import com.schmidt.foodrecipefinder.data.remote.client.AlgoliaApiClient
import com.schmidt.foodrecipefinder.data.remote.client.AlgoliaApiClientImpl
import com.schmidt.foodrecipefinder.data.remote.config.AlgoliaConfig
import com.schmidt.foodrecipefinder.data.remote.datasource.AlgoliaRecipeDataSource
import com.schmidt.foodrecipefinder.data.remote.datasource.AlgoliaRecipeDataSourceImpl
import com.schmidt.foodrecipefinder.data.repository.RecipeRepositoryImpl
import com.schmidt.foodrecipefinder.domain.repository.RecipeRepository
import com.schmidt.foodrecipefinder.domain.usecase.GetCategoriesUseCase
import com.schmidt.foodrecipefinder.domain.usecase.SearchIngredientsUseCase
import com.schmidt.foodrecipefinder.domain.usecase.SearchRecipesByIngredientsUseCase
import com.schmidt.foodrecipefinder.domain.usecase.SearchRecipesUseCase

object ServiceLocator {

    /** Fetches Algolia credentials from the backend (`GET mobile/algolia`). */
    private val defaultConfigProvider: suspend () -> AlgoliaConfig = {
        ApiClient.mobileApi.getAlgoliaConfig()
    }

    @Volatile
    private var algoliaConfigProvider: suspend () -> AlgoliaConfig = defaultConfigProvider

    // One client per config source, so the fetched config is cached across searches.
    @Volatile
    private var defaultApiClient: AlgoliaApiClient? = null

    @Volatile
    var customApiClient: AlgoliaApiClient? = null

    @Volatile
    var customDataSource: AlgoliaRecipeDataSource? = null

    @Volatile
    var customRepository: RecipeRepository? = null

    /** Uses a fixed config instead of the backend (e.g. for tests). */
    fun configure(config: AlgoliaConfig) {
        algoliaConfigProvider = { config }
        defaultApiClient = null
    }

    val algoliaApiClient: AlgoliaApiClient
        get() = customApiClient ?: defaultApiClient ?: synchronized(this) {
            defaultApiClient ?: AlgoliaApiClientImpl(configProvider = algoliaConfigProvider)
                .also { defaultApiClient = it }
        }

    val recipeDataSource: AlgoliaRecipeDataSource
        get() = customDataSource ?: AlgoliaRecipeDataSourceImpl(apiClient = algoliaApiClient)

    val recipeRepository: RecipeRepository
        get() = customRepository ?: RecipeRepositoryImpl(remoteDataSource = recipeDataSource)

    val searchRecipesUseCase: SearchRecipesUseCase
        get() = SearchRecipesUseCase(repository = recipeRepository)

    val searchRecipesByIngredientsUseCase: SearchRecipesByIngredientsUseCase
        get() = SearchRecipesByIngredientsUseCase(repository = recipeRepository)

    val searchIngredientsUseCase: SearchIngredientsUseCase
        get() = SearchIngredientsUseCase(repository = recipeRepository)

    val getCategoriesUseCase: GetCategoriesUseCase
        get() = GetCategoriesUseCase(repository = recipeRepository)

    fun reset() {
        algoliaConfigProvider = defaultConfigProvider
        defaultApiClient = null
        customApiClient = null
        customDataSource = null
        customRepository = null
    }
}
