package com.recipiesaver.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val ingredients: String, // JSON array stored as string
    val directions: String, // JSON array stored as string
    val imageUrl: String?,
    val sourceUrl: String,
    val notes: String?,
    val createdAt: Long
)
