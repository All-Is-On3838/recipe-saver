package com.recipiesaver.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface RecipeFolderDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(recipeFolder: RecipeFolderEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(recipeFolders: List<RecipeFolderEntity>)

    @Query("DELETE FROM recipe_folder WHERE recipeId = :recipeId AND folderId = :folderId")
    suspend fun removeRecipeFromFolder(recipeId: Long, folderId: Long)

    @Query("DELETE FROM recipe_folder WHERE recipeId = :recipeId")
    suspend fun removeAllFoldersForRecipe(recipeId: Long)

    @Query("SELECT folderId FROM recipe_folder WHERE recipeId = :recipeId")
    suspend fun getFolderIdsForRecipe(recipeId: Long): List<Long>
}
