package com.recipiesaver.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.recipiesaver.domain.Folder
import com.recipiesaver.domain.ScrapedRecipe
import com.recipiesaver.data.repository.RecipeRepository
import com.recipiesaver.data.repository.FolderRepository
import com.recipiesaver.data.scraper.RecipeScraper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class AddRecipeUiState {
    data object UrlInput : AddRecipeUiState()
    data object Loading : AddRecipeUiState()
    data class ScrapedSuccess(val scraped: ScrapedRecipe, val sourceUrl: String) : AddRecipeUiState()
    data class ManualEntry(val sourceUrl: String) : AddRecipeUiState()
    data object Saved : AddRecipeUiState()
    data class Error(val message: String) : AddRecipeUiState()
}

class AddRecipeViewModel(
    private val recipeRepository: RecipeRepository,
    private val folderRepository: FolderRepository,
    private val recipeScraper: RecipeScraper
) : ViewModel() {

    private val _uiState = MutableStateFlow<AddRecipeUiState>(AddRecipeUiState.UrlInput)
    val uiState: StateFlow<AddRecipeUiState> = _uiState.asStateFlow()

    private val _folders = MutableStateFlow<List<Folder>>(emptyList())
    val folders: StateFlow<List<Folder>> = _folders.asStateFlow()

    init {
        viewModelScope.launch {
            folderRepository.getAllFolders().collect { _folders.value = it }
        }
    }

    fun scrapeUrl(url: String) {
        viewModelScope.launch {
            _uiState.value = AddRecipeUiState.Loading
            val result = recipeScraper.scrape(url)
            _uiState.value = if (result != null) {
                AddRecipeUiState.ScrapedSuccess(result, url)
            } else {
                AddRecipeUiState.ManualEntry(url)
            }
        }
    }

    fun saveRecipe(
        title: String,
        ingredients: List<String>,
        directions: List<String>,
        imageUrl: String?,
        sourceUrl: String,
        notes: String?,
        folderIds: List<Long>
    ) {
        viewModelScope.launch {
            try {
                recipeRepository.insertRecipe(
                    title = title,
                    ingredients = ingredients,
                    directions = directions,
                    imageUrl = imageUrl?.takeIf { it.isNotBlank() },
                    sourceUrl = sourceUrl,
                    notes = notes?.takeIf { it.isNotBlank() },
                    folderIds = folderIds.ifEmpty { listOf(getDefaultFolderId()) }
                )
                _uiState.value = AddRecipeUiState.Saved
            } catch (e: Exception) {
                _uiState.value = AddRecipeUiState.Error(e.message ?: "Failed to save")
            }
        }
    }

    fun resetToUrlInput() {
        _uiState.value = AddRecipeUiState.UrlInput
    }

    fun getDefaultFolderId(): Long = 1L
}
