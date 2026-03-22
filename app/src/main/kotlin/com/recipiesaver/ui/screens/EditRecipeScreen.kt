package com.recipiesaver.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.recipiesaver.viewmodel.EditRecipeViewModel
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditRecipeScreen(
    recipeId: Long,
    onSaved: () -> Unit,
    onBack: () -> Unit,
    viewModel: EditRecipeViewModel = koinViewModel(parameters = { parametersOf(recipeId) })
) {
    val uiState by viewModel.uiState.collectAsState()

    if (uiState.isSaved) {
        onSaved()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Recipe") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        when {
            uiState.isLoading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Loading recipe...")
                }
            }
            uiState.recipe == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Recipe not found")
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = onBack) {
                        Text("Back")
                    }
                }
            }
            else -> EditRecipeContent(
                modifier = Modifier.padding(paddingValues),
                recipe = uiState.recipe!!,
                folders = uiState.folders,
                error = uiState.error,
                onSave = { title, ingredients, directions, imageUrl, notes, folderIds ->
                    viewModel.updateRecipe(
                        title, ingredients, directions, imageUrl,
                        uiState.recipe!!.sourceUrl, notes, folderIds
                    )
                },
                onBack = onBack
            )
        }
    }
}

@Composable
private fun EditRecipeContent(
    modifier: Modifier,
    recipe: com.recipiesaver.domain.Recipe,
    folders: List<com.recipiesaver.domain.Folder>,
    error: String?,
    onSave: (String, List<String>, List<String>, String?, String?, List<Long>) -> Unit,
    onBack: () -> Unit
) {
    var title by remember { mutableStateOf(recipe.title) }
    var ingredients by remember { mutableStateOf(recipe.ingredients.joinToString("\n")) }
    var directions by remember { mutableStateOf(recipe.directions.joinToString("\n")) }
    var imageUrl by remember { mutableStateOf(recipe.imageUrl ?: "") }
    var notes by remember { mutableStateOf(recipe.notes ?: "") }
    var selectedFolderIds by remember { mutableStateOf(recipe.folderIds.toSet()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Edit recipe",
            style = MaterialTheme.typography.titleMedium
        )
        error?.let { msg ->
            Text(msg, color = MaterialTheme.colorScheme.error)
        }
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Title") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = ingredients,
            onValueChange = { ingredients = it },
            label = { Text("Ingredients (one per line)") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 4
        )
        OutlinedTextField(
            value = directions,
            onValueChange = { directions = it },
            label = { Text("Directions (one per step)") },
            supportingText = { Text("Add one step per line. Numbers will appear automatically when viewing the recipe.") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 4
        )
        OutlinedTextField(
            value = imageUrl,
            onValueChange = { imageUrl = it },
            label = { Text("Image URL") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Notes") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2
        )
        if (folders.isNotEmpty()) {
            Text("Folders (select one or more)", style = MaterialTheme.typography.labelMedium)
            folders.forEach { folder ->
                val isSelected = selectedFolderIds.contains(folder.id)
                Button(
                    onClick = {
                        selectedFolderIds = if (isSelected) {
                            if (selectedFolderIds.size > 1) selectedFolderIds - folder.id else selectedFolderIds
                        } else {
                            selectedFolderIds + folder.id
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Text(if (isSelected) "✓ ${folder.name}" else folder.name)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = {
                onSave(
                    title,
                    ingredients.split("\n").map { it.trim() }.filter { it.isNotEmpty() },
                    directions.split("\n").map { it.trim() }.filter { it.isNotEmpty() },
                    imageUrl.ifBlank { null },
                    notes.ifBlank { null },
                    selectedFolderIds.toList()
                )
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = title.isNotBlank()
        ) {
            Text("Save Changes")
        }
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Cancel")
        }
    }
}
