package com.recipiesaver.domain

data class Recipe(
    val id: Long,
    val title: String,
    val ingredients: List<String>,
    val directions: List<String>,
    val imageUrl: String?,
    val sourceUrl: String,
    val notes: String?,
    val folderIds: List<Long>,
    val createdAt: Long
)

data class ScrapedRecipe(
    val title: String,
    val ingredients: List<String>,
    val directions: List<String>,
    val imageUrl: String?
)
