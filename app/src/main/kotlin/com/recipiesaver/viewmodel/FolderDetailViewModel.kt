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
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

data class FolderDetailUiState(
    val folder: Folder? = null,
    val recipes: List<Recipe> = emptyList(),
    val isLoading: Boolean = true
)

class FolderDetailViewModel(
    private val folderId: Long,
    private val recipeRepository: RecipeRepository,
    private val folderRepository: FolderRepository
) : ViewModel() {

    val uiState: StateFlow<FolderDetailUiState> = combine(
        recipeRepository.getRecipesByFolder(folderId),
        flow {
            emit(folderRepository.getFolderById(folderId))
        }
    ) { recipes, folder ->
        FolderDetailUiState(
            folder = folder,
            recipes = recipes,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000),
        initialValue = FolderDetailUiState()
    )
}
