package com.berbersoft.soranfrenchapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.berbersoft.soranfrenchapp.data.DictionaryEngine
import com.berbersoft.soranfrenchapp.data.SavedWordsManager
import com.berbersoft.soranfrenchapp.data.TextToSpeechManager
import com.berbersoft.soranfrenchapp.data.VocabularyItem
import com.berbersoft.soranfrenchapp.navigation.Screen
import com.berbersoft.soranfrenchapp.ui.theme.BlueFrance
import com.berbersoft.soranfrenchapp.ui.theme.DesignSystem
import com.berbersoft.soranfrenchapp.ui.theme.LanguageTypography

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedWordsScreen(navController: NavController) {
    val context = LocalContext.current
    val ttsManager = remember { TextToSpeechManager.getInstance(context) }
    val savedIds by SavedWordsManager.savedIds.collectAsState()
    val catalog = remember { DictionaryEngine.buildDictionaryCatalog() }
    val savedWords = remember(savedIds, catalog) {
        SavedWordsManager.resolveWordsForIds(savedIds, catalog)
    }
    var searchQuery by remember { mutableStateOf("") }
    var showClearConfirmation by remember { mutableStateOf(false) }

    val displayedWords = remember(savedWords, searchQuery) {
        DictionaryEngine.filterAndSearch(
            items = savedWords,
            query = searchQuery
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Saved Words (${savedWords.size})") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (savedWords.isNotEmpty()) {
                        IconButton(onClick = { showClearConfirmation = true }) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Clear all saved words"
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        if (savedWords.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No saved words yet",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Save words from lessons or the dictionary to review them here",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { navController.navigate(Screen.Dictionary.route) }) {
                        Text("Browse Dictionary")
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Filter saved words...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search saved words"
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear filter"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = DesignSystem.Shapes.searchBarShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )

                if (displayedWords.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No saved words match \"$searchQuery\"",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(displayedWords, key = { it.id }) { word ->
                            SavedWordCard(
                                word = word,
                                onSpeakFrench = { ttsManager.speakFrench(word.french) },
                                onSpeakKurdish = { ttsManager.speakKurdish(word.kurdish) },
                                onRemove = { SavedWordsManager.unsave(word.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title = { Text("Clear all saved words?") },
            text = { Text("This will remove all ${savedWords.size} bookmarked words from your saved list.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        SavedWordsManager.clearAll()
                        searchQuery = ""
                        showClearConfirmation = false
                    }
                ) {
                    Text("Clear All", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmation = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SavedWordCard(
    word: VocabularyItem,
    onSpeakFrench: () -> Unit,
    onSpeakKurdish: () -> Unit,
    onRemove: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = DesignSystem.Shapes.cardShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = word.french,
                        style = LanguageTypography.frenchVocabulary.copy(fontWeight = FontWeight.Bold),
                        color = BlueFrance
                    )
                    if (word.pronunciation.isNotBlank()) {
                        Text(
                            text = word.pronunciation,
                            style = LanguageTypography.pronunciation.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onSpeakFrench) {
                        Icon(
                            imageVector = Icons.Default.VolumeUp,
                            contentDescription = "Listen French",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onSpeakKurdish) {
                        Icon(
                            imageVector = Icons.Default.VolumeUp,
                            contentDescription = "Listen Kurdish",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(onClick = onRemove) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Remove saved word",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = word.english,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = word.kurdish,
                style = LanguageTypography.kurdishTranslation
            )
            if (word.example.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = word.example,
                    style = LanguageTypography.example,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
