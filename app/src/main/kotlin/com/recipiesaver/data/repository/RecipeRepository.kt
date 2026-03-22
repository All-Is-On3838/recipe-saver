package com.recipiesaver.data.repository

import com.recipiesaver.data.local.RecipeDao
import com.recipiesaver.data.local.RecipeEntity
import com.recipiesaver.data.local.RecipeFolderDao
import com.recipiesaver.data.local.RecipeFolderEntity
import com.recipiesaver.domain.Recipe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class RecipeRepository(
    private val recipeDao: RecipeDao,
    private val recipeFolderDao: RecipeFolderDao
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun getAllRecipes(): Flow<List<Recipe>> = flow {
        recipeDao.getAllRecipes().collect { entities ->
            val recipes = entities.map { entity ->
                entity.toDomain(recipeFolderDao.getFolderIdsForRecipe(entity.id))
            }
            emit(recipes)
        }
    }

    fun getRecipesByFolder(folderId: Long): Flow<List<Recipe>> = flow {
        recipeDao.getRecipesByFolder(folderId).collect { entities ->
            val recipes = entities.map { entity ->
                entity.toDomain(recipeFolderDao.getFolderIdsForRecipe(entity.id))
            }
            emit(recipes)
        }
    }

    suspend fun getRecipeById(id: Long): Recipe? {
        val entity = recipeDao.getRecipeById(id) ?: return null
        val folderIds = recipeFolderDao.getFolderIdsForRecipe(id)
        return entity.toDomain(folderIds)
    }

    suspend fun insertRecipe(
        title: String,
        ingredients: List<String>,
        directions: List<String>,
        imageUrl: String?,
        sourceUrl: String,
        notes: String?,
        folderIds: List<Long>
    ): Long {
        val entity = RecipeEntity(
            title = title,
            ingredients = json.encodeToString(ingredients),
            directions = json.encodeToString(directions),
            imageUrl = imageUrl,
            sourceUrl = sourceUrl,
            notes = notes,
            createdAt = System.currentTimeMillis()
        )
        val recipeId = recipeDao.insert(entity)
        folderIds.forEach { folderId ->
            recipeFolderDao.insert(RecipeFolderEntity(recipeId = recipeId, folderId = folderId))
        }
        return recipeId
    }

    suspend fun updateRecipe(recipe: Recipe) {
        recipeDao.update(
            RecipeEntity(
                id = recipe.id,
                title = recipe.title,
                ingredients = json.encodeToString(recipe.ingredients),
                directions = json.encodeToString(recipe.directions),
                imageUrl = recipe.imageUrl,
                sourceUrl = recipe.sourceUrl,
                notes = recipe.notes,
                createdAt = recipe.createdAt
            )
        )
        recipeFolderDao.removeAllFoldersForRecipe(recipe.id)
        recipe.folderIds.forEach { folderId ->
            recipeFolderDao.insert(RecipeFolderEntity(recipeId = recipe.id, folderId = folderId))
        }
    }

    suspend fun addRecipeToFolder(recipeId: Long, folderId: Long) {
        recipeFolderDao.insert(RecipeFolderEntity(recipeId = recipeId, folderId = folderId))
    }

    suspend fun removeRecipeFromFolder(recipeId: Long, folderId: Long) {
        recipeFolderDao.removeRecipeFromFolder(recipeId, folderId)
    }

    suspend fun deleteRecipe(id: Long) {
        recipeFolderDao.removeAllFoldersForRecipe(id)
        recipeDao.deleteById(id)
    }

    private fun RecipeEntity.toDomain(folderIds: List<Long>): Recipe {
        return Recipe(
            id = id,
            title = title,
            ingredients = json.decodeFromString(ingredients),
            directions = json.decodeFromString(directions),
            imageUrl = imageUrl,
            sourceUrl = sourceUrl,
            notes = notes,
            folderIds = folderIds,
            createdAt = createdAt
        )
    }
}
