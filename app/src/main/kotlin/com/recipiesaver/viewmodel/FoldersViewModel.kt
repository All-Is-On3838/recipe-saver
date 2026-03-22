package com.recipiesaver.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.recipiesaver.domain.Folder
import com.recipiesaver.data.repository.FolderRepository
import com.recipiesaver.data.repository.RecipeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FoldersUiState(
    val folders: List<Folder> = emptyList(),
    val isLoading: Boolean = false,
    val showAddDialog: Boolean = false,
    val newFolderName: String = ""
)

class FoldersViewModel(
    private val folderRepository: FolderRepository,
    private val recipeRepository: RecipeRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FoldersUiState())
    val uiState: StateFlow<FoldersUiState> = _uiState.asStateFlow()

    init {
        loadFolders()
    }

    private fun loadFolders() {
        viewModelScope.launch {
            folderRepository.getAllFolders().collect { folders ->
                _uiState.value = _uiState.value.copy(folders = folders)
            }
        }
    }

    fun showAddFolderDialog() {
        _uiState.value = _uiState.value.copy(showAddDialog = true, newFolderName = "")
    }

    fun dismissAddFolderDialog() {
        _uiState.value = _uiState.value.copy(showAddDialog = false, newFolderName = "")
    }

    fun updateNewFolderName(name: String) {
        _uiState.value = _uiState.value.copy(newFolderName = name)
    }

    fun addFolder() {
        viewModelScope.launch {
            val name = _uiState.value.newFolderName.trim()
            if (name.isNotEmpty()) {
                val maxOrder = _uiState.value.folders.maxOfOrNull { it.sortOrder } ?: 0
                folderRepository.insertFolder(name, maxOrder + 1)
                dismissAddFolderDialog()
            }
        }
    }

    fun deleteFolder(folder: Folder) {
        viewModelScope.launch {
            folderRepository.deleteFolder(folder.id)
        }
    }
}
