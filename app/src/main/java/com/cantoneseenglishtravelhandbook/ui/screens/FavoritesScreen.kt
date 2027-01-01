package com.cantoneseenglishtravelhandbook.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cantoneseenglishtravelhandbook.ui.HandbookViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    viewModel: HandbookViewModel,
    onOpenDrawer: () -> Unit,
    onInstallGoogleTts: () -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    val favoritePhrases by viewModel.favoritePhrases.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Favorite Phrases") },
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(Icons.Outlined.Menu, contentDescription = "Open menu")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        bottomBar = bottomBar,
    ) { innerPadding ->
        if (favoritePhrases.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.FavoriteBorder,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "No Favorite Phrases Yet",
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Tap the heart icon on any Cantonese phrase to save it here for quick, one-tap access while traveling.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(favoritePhrases, key = { it.id }) { phrase ->
                    PhraseCard(
                        phrase = phrase,
                        showCategoryChip = true,
                        initiallyExpanded = true,
                        isFavorite = true,
                        canSpeak = ttsState.isInitialized && ttsState.isCantoneseSupported,
                        onToggleFavorite = {
                            viewModel.toggleFavorite(phrase.id) { isNowFav ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (isNowFav) "Added to Favorites" else "Removed from Favorites"
                                    )
                                }
                            }
                        },
                        onSpeak = {
                            val spoken = viewModel.speakPhrase(phrase.travelPhrase.orEmpty())
                            if (!spoken) {
                                scope.launch {
                                    val result = snackbarHostState.showSnackbar(
                                        message = "Cantonese voice not installed.",
                                        actionLabel = "Install",
                                        duration = SnackbarDuration.Short,
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        onInstallGoogleTts()
                                    }
                                }
                            }
                        },
                        onCopy = {
                            val copyText = listOfNotNull(
                                phrase.homePhrase,
                                phrase.travelPhrase,
                                phrase.pronunciation,
                            ).joinToString("\n")
                            clipboard.setText(AnnotatedString(copyText))
                            scope.launch {
                                snackbarHostState.showSnackbar("Copied to clipboard")
                            }
                        },
                        onSaveToNotepad = {
                            viewModel.savePhraseToNotepad(phrase) {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Saved to Notepad")
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}
