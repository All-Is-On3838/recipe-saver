package com.recipiesaver

import android.app.Application
import com.recipiesaver.viewmodel.AddRecipeViewModel
import com.recipiesaver.viewmodel.EditRecipeViewModel
import com.recipiesaver.viewmodel.FolderDetailViewModel
import com.recipiesaver.viewmodel.FoldersViewModel
import com.recipiesaver.viewmodel.HomeViewModel
import com.recipiesaver.viewmodel.RecipeDetailViewModel
import com.recipiesaver.data.local.RecipeDatabase
import com.recipiesaver.data.repository.FolderRepository
import com.recipiesaver.data.repository.RecipeRepository
import com.recipiesaver.data.scraper.RecipeScraper
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.core.context.startKoin
import org.koin.dsl.module

class RecipeSaverApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@RecipeSaverApp)
            modules(appModule)
        }
    }
}

val appModule = module {
    single { RecipeDatabase.getInstance(get()) }
    single { get<RecipeDatabase>().recipeDao() }
    single { get<RecipeDatabase>().folderDao() }
    single { get<RecipeDatabase>().recipeFolderDao() }
    single { RecipeRepository(get(), get()) }
    single { FolderRepository(get()) }
    single { RecipeScraper() }

    viewModel { HomeViewModel(get(), get()) }
    viewModel { AddRecipeViewModel(get(), get(), get()) }
    viewModel { (recipeId: Long) -> RecipeDetailViewModel(recipeId, get(), get()) }
    viewModel { (recipeId: Long) -> EditRecipeViewModel(recipeId, get(), get()) }
    viewModel { FoldersViewModel(get(), get()) }
    viewModel { (folderId: Long) -> FolderDetailViewModel(folderId, get(), get()) }
}
