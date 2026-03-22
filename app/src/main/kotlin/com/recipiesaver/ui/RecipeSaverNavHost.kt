package com.recipiesaver.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.recipiesaver.data.preferences.ThemeMode
import com.recipiesaver.ui.screens.AddRecipeScreen
import com.recipiesaver.ui.screens.EditRecipeScreen
import com.recipiesaver.ui.screens.FolderDetailScreen
import com.recipiesaver.ui.screens.FoldersScreen
import com.recipiesaver.ui.screens.HomeScreen
import com.recipiesaver.ui.screens.RecipeDetailScreen
import com.recipiesaver.ui.screens.SettingsScreen

object Routes {
    const val HOME = "home"
    const val ADD_RECIPE = "add_recipe"
    const val RECIPE_DETAIL = "recipe/{recipeId}"
    const val EDIT_RECIPE = "edit_recipe/{recipeId}"
    const val FOLDERS = "folders"
    const val FOLDER_DETAIL = "folder/{folderId}"
    const val SETTINGS = "settings"

    fun recipeDetail(recipeId: Long) = "recipe/$recipeId"
    fun editRecipe(recipeId: Long) = "edit_recipe/$recipeId"
    fun folderDetail(folderId: Long) = "folder/$folderId"
}

@Composable
fun RecipeSaverNavHost(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                onAddClick = { navController.navigate(Routes.ADD_RECIPE) },
                onRecipeClick = { recipeId -> navController.navigate(Routes.recipeDetail(recipeId)) },
                onFoldersClick = { navController.navigate(Routes.FOLDERS) },
                onSettingsClick = { navController.navigate(Routes.SETTINGS) }
            )
        }
        composable(Routes.ADD_RECIPE) {
            AddRecipeScreen(
                onSaved = { navController.popBackStack() },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = Routes.RECIPE_DETAIL,
            arguments = listOf(navArgument("recipeId") { type = NavType.LongType })
        ) { backStackEntry ->
            val recipeId = backStackEntry.arguments?.getLong("recipeId") ?: 0L
            RecipeDetailScreen(
                recipeId = recipeId,
                onBack = { navController.popBackStack() },
                onEditClick = { id -> navController.navigate(Routes.editRecipe(id)) }
            )
        }
        composable(
            route = Routes.EDIT_RECIPE,
            arguments = listOf(navArgument("recipeId") { type = NavType.LongType })
        ) { backStackEntry ->
            val recipeId = backStackEntry.arguments?.getLong("recipeId") ?: 0L
            EditRecipeScreen(
                recipeId = recipeId,
                onSaved = { navController.popBackStack() },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.FOLDERS) {
            FoldersScreen(
                onFolderClick = { folderId -> navController.navigate(Routes.folderDetail(folderId)) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = Routes.FOLDER_DETAIL,
            arguments = listOf(navArgument("folderId") { type = NavType.LongType })
        ) { backStackEntry ->
            val folderId = backStackEntry.arguments?.getLong("folderId") ?: 0L
            FolderDetailScreen(
                folderId = folderId,
                onRecipeClick = { recipeId -> navController.navigate(Routes.recipeDetail(recipeId)) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                currentThemeMode = themeMode,
                onThemeModeChange = onThemeModeChange
            )
        }
    }
}
