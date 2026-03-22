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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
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
import com.recipiesaver.viewmodel.AddRecipeUiState
import com.recipiesaver.viewmodel.AddRecipeViewModel
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRecipeScreen(
    onSaved: () -> Unit,
    onBack: () -> Unit,
    viewModel: AddRecipeViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val folders by viewModel.folders.collectAsState()

    when (val state = uiState) {
        is AddRecipeUiState.Saved -> onSaved()
        else -> {}
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Recipe") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        when (val state = uiState) {
            is AddRecipeUiState.UrlInput -> UrlInputContent(
                modifier = Modifier.padding(paddingValues),
                onScrape = { viewModel.scrapeUrl(it) }
            )
            is AddRecipeUiState.Loading -> LoadingContent(
                modifier = Modifier.padding(paddingValues)
            )
            is AddRecipeUiState.ScrapedSuccess -> RecipePreviewContent(
                modifier = Modifier.padding(paddingValues),
                title = state.scraped.title,
                ingredients = state.scraped.ingredients,
                directions = state.scraped.directions,
                imageUrl = state.scraped.imageUrl,
                sourceUrl = state.sourceUrl,
                folders = folders,
                defaultFolderId = viewModel.getDefaultFolderId(),
                onSave = { title, ingredients, directions, imageUrl, notes, folderIds ->
                    viewModel.saveRecipe(
                        title, ingredients, directions, imageUrl,
                        state.sourceUrl, notes, folderIds
                    )
                },
                onBack = onBack
            )
            is AddRecipeUiState.ManualEntry -> ManualEntryContent(
                modifier = Modifier.padding(paddingValues),
                sourceUrl = state.sourceUrl,
                folders = folders,
                defaultFolderId = viewModel.getDefaultFolderId(),
                onSave = { title, ingredients, directions, imageUrl, notes, folderIds ->
                    viewModel.saveRecipe(
                        title, ingredients, directions, imageUrl,
                        state.sourceUrl, notes, folderIds
                    )
                },
                onBack = onBack
            )
            is AddRecipeUiState.Saved -> {}
            is AddRecipeUiState.Error -> ErrorContent(
                modifier = Modifier.padding(paddingValues),
                message = state.message,
                onRetry = { viewModel.resetToUrlInput() }
            )
        }
    }
}

@Composable
private fun UrlInputContent(
    modifier: Modifier,
    onScrape: (String) -> Unit
) {
    var url by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Enter recipe URL",
            style = MaterialTheme.typography.titleMedium
        )
        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text("URL") },
            placeholder = { Text("https://example.com/recipe") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Button(
            onClick = { onScrape(url.trim()) },
            modifier = Modifier.fillMaxWidth(),
            enabled = url.trim().isNotEmpty()
        ) {
            Text("Save")
        }
    }
}

@Composable
private fun LoadingContent(modifier: Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator()
        Spacer(modifier = Modifier.height(16.dp))
        Text("Scraping recipe...")
    }
}

@Composable
private fun RecipePreviewContent(
    modifier: Modifier,
    title: String,
    ingredients: List<String>,
    directions: List<String>,
    imageUrl: String?,
    sourceUrl: String,
    folders: List<com.recipiesaver.domain.Folder>,
    defaultFolderId: Long,
    onSave: (String, List<String>, List<String>, String?, String?, List<Long>) -> Unit,
    onBack: () -> Unit
) {
    var editedTitle by remember { mutableStateOf(title) }
    var editedIngredients by remember { mutableStateOf(ingredients.joinToString("\n")) }
    var editedDirections by remember { mutableStateOf(directions.joinToString("\n")) }
    var editedImageUrl by remember { mutableStateOf(imageUrl ?: "") }
    var notes by remember { mutableStateOf("") }
    var selectedFolderIds by remember { mutableStateOf(setOf(defaultFolderId)) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Review and edit scraped data", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = editedTitle,
            onValueChange = { editedTitle = it },
            label = { Text("Title") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = editedIngredients,
            onValueChange = { editedIngredients = it },
            label = { Text("Ingredients (one per line)") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 4
        )
        OutlinedTextField(
            value = editedDirections,
            onValueChange = { editedDirections = it },
            label = { Text("Directions (one per step)") },
            supportingText = { Text("Add one step per line. Numbers will appear automatically when viewing the recipe.") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 4
        )
        OutlinedTextField(
            value = editedImageUrl,
            onValueChange = { editedImageUrl = it },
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
                    editedTitle,
                    editedIngredients.split("\n").map { it.trim() }.filter { it.isNotEmpty() },
                    editedDirections.split("\n").map { it.trim() }.filter { it.isNotEmpty() },
                    editedImageUrl.ifBlank { null },
                    notes.ifBlank { null },
                    selectedFolderIds.toList()
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save Recipe")
        }
        Button(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Cancel")
        }
    }
}

@Composable
private fun ManualEntryContent(
    modifier: Modifier,
    sourceUrl: String,
    folders: List<com.recipiesaver.domain.Folder>,
    defaultFolderId: Long,
    onSave: (String, List<String>, List<String>, String?, String?, List<Long>) -> Unit,
    onBack: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var ingredients by remember { mutableStateOf("") }
    var directions by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedFolderIds by remember { mutableStateOf(setOf(defaultFolderId)) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Could not scrape recipe. Enter manually.",
            style = MaterialTheme.typography.titleMedium
        )
        Text("Source: $sourceUrl", style = MaterialTheme.typography.bodySmall)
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
            label = { Text("Image URL (optional)") },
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
            Text("Save Recipe")
        }
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Cancel")
        }
    }
}

@Composable
private fun ErrorContent(
    modifier: Modifier,
    message: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(message, color = MaterialTheme.colorScheme.error)
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Text("Try Again")
        }
    }
}
