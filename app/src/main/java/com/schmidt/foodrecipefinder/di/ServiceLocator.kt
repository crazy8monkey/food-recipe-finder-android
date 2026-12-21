package com.schmidt.foodrecipefinder.di

import com.schmidt.foodrecipefinder.data.remote.client.AlgoliaApiClient
import com.schmidt.foodrecipefinder.data.remote.client.AlgoliaApiClientImpl
import com.schmidt.foodrecipefinder.data.remote.config.AlgoliaConfig
import com.schmidt.foodrecipefinder.data.remote.datasource.AlgoliaRecipeDataSource
import com.schmidt.foodrecipefinder.data.remote.datasource.AlgoliaRecipeDataSourceImpl
import com.schmidt.foodrecipefinder.data.repository.RecipeRepositoryImpl
import com.schmidt.foodrecipefinder.domain.repository.RecipeRepository
import com.schmidt.foodrecipefinder.domain.usecase.SearchRecipesByIngredientsUseCase
import com.schmidt.foodrecipefinder.domain.usecase.SearchRecipesUseCase

object ServiceLocator {

    @Volatile
    private var algoliaConfig: AlgoliaConfig = AlgoliaConfig()

    @Volatile
    var customApiClient: AlgoliaApiClient? = null

    @Volatile
    var customDataSource: AlgoliaRecipeDataSource? = null

    @Volatile
    var customRepository: RecipeRepository? = null

    fun configure(config: AlgoliaConfig) {
        algoliaConfig = config
    }

    val algoliaApiClient: AlgoliaApiClient
        get() = customApiClient ?: AlgoliaApiClientImpl(config = algoliaConfig)

    val recipeDataSource: AlgoliaRecipeDataSource
        get() = customDataSource ?: AlgoliaRecipeDataSourceImpl(apiClient = algoliaApiClient)

    val recipeRepository: RecipeRepository
        get() = customRepository ?: RecipeRepositoryImpl(remoteDataSource = recipeDataSource)

    val searchRecipesUseCase: SearchRecipesUseCase
        get() = SearchRecipesUseCase(repository = recipeRepository)

    val searchRecipesByIngredientsUseCase: SearchRecipesByIngredientsUseCase
        get() = SearchRecipesByIngredientsUseCase(repository = recipeRepository)

    fun reset() {
        algoliaConfig = AlgoliaConfig()
        customApiClient = null
        customDataSource = null
        customRepository = null
    }
}
