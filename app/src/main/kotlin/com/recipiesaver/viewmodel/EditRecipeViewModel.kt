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

data class EditRecipeUiState(
    val recipe: Recipe? = null,
    val folders: List<Folder> = emptyList(),
    val isLoading: Boolean = true,
    val isSaved: Boolean = false,
    val error: String? = null
)

class EditRecipeViewModel(
    private val recipeId: Long,
    private val recipeRepository: RecipeRepository,
    private val folderRepository: FolderRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditRecipeUiState())
    val uiState: StateFlow<EditRecipeUiState> = _uiState.asStateFlow()

    init {
        loadRecipe()
        loadFolders()
    }

    private fun loadRecipe() {
        viewModelScope.launch {
            val recipe = recipeRepository.getRecipeById(recipeId)
            _uiState.value = _uiState.value.copy(
                recipe = recipe,
                isLoading = false
            )
        }
    }

    private fun loadFolders() {
        viewModelScope.launch {
            folderRepository.getAllFolders().collect { folders ->
                _uiState.value = _uiState.value.copy(folders = folders)
            }
        }
    }

    fun updateRecipe(
        title: String,
        ingredients: List<String>,
        directions: List<String>,
        imageUrl: String?,
        sourceUrl: String,
        notes: String?,
        folderIds: List<Long>
    ) {
        val recipe = _uiState.value.recipe ?: return
        viewModelScope.launch {
            try {
                recipeRepository.updateRecipe(
                    recipe.copy(
                        title = title,
                        ingredients = ingredients,
                        directions = directions,
                        imageUrl = imageUrl?.takeIf { it.isNotBlank() },
                        sourceUrl = sourceUrl,
                        notes = notes?.takeIf { it.isNotBlank() },
                        folderIds = folderIds.ifEmpty { listOf(1L) }
                    )
                )
                _uiState.value = _uiState.value.copy(isSaved = true)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message ?: "Failed to update")
            }
        }
    }
}
