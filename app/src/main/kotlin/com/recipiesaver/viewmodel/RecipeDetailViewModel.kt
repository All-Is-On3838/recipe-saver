package com.recipiesaver.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.recipiesaver.domain.Recipe
import com.recipiesaver.domain.Folder
import com.recipiesaver.data.repository.RecipeRepository
import com.recipiesaver.data.repository.FolderRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class RecipeDetailUiState(
    val recipe: Recipe? = null,
    val recipeFolders: List<Folder> = emptyList(),
    val allFolders: List<Folder> = emptyList(),
    val showFolderPicker: Boolean = false,
    val isLoading: Boolean = true
)

class RecipeDetailViewModel(
    private val recipeId: Long,
    private val recipeRepository: RecipeRepository,
    private val folderRepository: FolderRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecipeDetailUiState())
    val uiState: StateFlow<RecipeDetailUiState> = _uiState.asStateFlow()

    init {
        loadFolders()
    }

    private fun loadFolders() {
        viewModelScope.launch {
            folderRepository.getAllFolders().collect { folders ->
                _uiState.value = _uiState.value.copy(allFolders = folders)
            }
        }
    }

    private fun loadRecipe() {
        viewModelScope.launch {
            val recipe = recipeRepository.getRecipeById(recipeId)
            val recipeFolders = recipe?.folderIds?.mapNotNull { folderRepository.getFolderById(it) } ?: emptyList()
            _uiState.value = _uiState.value.copy(
                recipe = recipe,
                recipeFolders = recipeFolders,
                isLoading = false
            )
        }
    }

    fun showFolderPicker(show: Boolean) {
        _uiState.value = _uiState.value.copy(showFolderPicker = show)
    }

    fun refresh() {
        loadRecipe()
    }

    fun addRecipeToFolder(recipeId: Long, folderId: Long) {
        viewModelScope.launch {
            recipeRepository.addRecipeToFolder(recipeId, folderId)
            loadRecipe()
        }
    }

    fun removeRecipeFromFolder(recipeId: Long, folderId: Long) {
        viewModelScope.launch {
            recipeRepository.removeRecipeFromFolder(recipeId, folderId)
            loadRecipe()
        }
    }

    fun deleteRecipe(recipe: Recipe, onDeleted: () -> Unit) {
        viewModelScope.launch {
            recipeRepository.deleteRecipe(recipe.id)
            onDeleted()
        }
    }
}
