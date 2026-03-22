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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val recipes: List<Recipe> = emptyList(),
    val folders: List<Folder> = emptyList(),
    val selectedFolderId: Long? = null,
    val isLoading: Boolean = false
)

class HomeViewModel(
    private val recipeRepository: RecipeRepository,
    private val folderRepository: FolderRepository
) : ViewModel() {

    private val _selectedFolderId = MutableStateFlow<Long?>(null)
    val selectedFolderId: StateFlow<Long?> = _selectedFolderId.asStateFlow()

    val uiState: StateFlow<HomeUiState> = combine(
        recipeRepository.getAllRecipes(),
        folderRepository.getAllFolders(),
        _selectedFolderId
    ) { recipes, folders, selectedFolderId ->
        HomeUiState(
            recipes = recipes,
            folders = folders,
            selectedFolderId = selectedFolderId
        )
    }.stateIn(
        scope = viewModelScope,
        started = kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    fun selectFolder(folderId: Long?) {
        _selectedFolderId.value = folderId
    }

    fun getFilteredRecipes(): List<Recipe> {
        val state = uiState.value
        return if (state.selectedFolderId != null) {
            state.recipes.filter { it.folderIds.contains(state.selectedFolderId) }
        } else {
            state.recipes
        }
    }
}
