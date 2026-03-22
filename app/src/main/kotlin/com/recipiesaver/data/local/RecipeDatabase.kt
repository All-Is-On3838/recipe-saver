package com.recipiesaver.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE recipe_folder (
                recipeId INTEGER NOT NULL,
                folderId INTEGER NOT NULL,
                PRIMARY KEY(recipeId, folderId),
                FOREIGN KEY(recipeId) REFERENCES recipes(id) ON DELETE CASCADE,
                FOREIGN KEY(folderId) REFERENCES folders(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("INSERT INTO recipe_folder (recipeId, folderId) SELECT id, folderId FROM recipes WHERE folderId IS NOT NULL")

        db.execSQL("PRAGMA foreign_keys=OFF")
        db.execSQL("""
            CREATE TABLE recipes_new (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                ingredients TEXT NOT NULL,
                directions TEXT NOT NULL,
                imageUrl TEXT,
                sourceUrl TEXT NOT NULL,
                notes TEXT,
                createdAt INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("INSERT INTO recipes_new SELECT id, title, ingredients, directions, imageUrl, sourceUrl, notes, createdAt FROM recipes")
        db.execSQL("DROP TABLE recipes")
        db.execSQL("ALTER TABLE recipes_new RENAME TO recipes")
        db.execSQL("PRAGMA foreign_keys=ON")
    }
}

@Database(
    entities = [RecipeEntity::class, FolderEntity::class, RecipeFolderEntity::class],
    version = 2,
    exportSchema = false
)
abstract class RecipeDatabase : RoomDatabase() {
    abstract fun recipeDao(): RecipeDao
    abstract fun folderDao(): FolderDao
    abstract fun recipeFolderDao(): RecipeFolderDao

    companion object {
        private const val DATABASE_NAME = "recipe_saver.db"

        @Volatile
        private var INSTANCE: RecipeDatabase? = null

        fun getInstance(context: Context): RecipeDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    RecipeDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(SeedDataCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class SeedDataCallback : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            db.execSQL("INSERT INTO folders (id, name, sortOrder) VALUES (1, 'Favorites', 0)")
            db.execSQL("UPDATE sqlite_sequence SET seq = 1 WHERE name = 'folders'")
        }
    }
}
