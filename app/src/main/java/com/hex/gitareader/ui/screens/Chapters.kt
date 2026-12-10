package com.hex.gitareader.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hex.gitareader.data.Language
import com.hex.gitareader.data.VerseDoc
import com.hex.gitareader.ui.AppUiState
import com.hex.gitareader.ui.LocalStrings
import com.hex.gitareader.player.PlaybackState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterListScreen(
    state: AppUiState,
    onOpenChapter: (Int) -> Unit,
    onContinue: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBookmarks: () -> Unit
) {
    val strings = LocalStrings.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.appTitle, fontWeight = FontWeight.SemiBold) },
                actions = {
                    TextButton(onClick = onOpenBookmarks) { Text(strings.bookmarks) }
                    TextButton(onClick = onOpenSettings) { Text(strings.settings) }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                ContinueCard(
                    chapter = state.settings.lastChapter,
                    verse = state.settings.lastVerse,
                    onClick = onContinue
                )
            }
            items(state.index.chapters, key = { it.n }) { chapter ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenChapter(chapter.n) },
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                chapter.n.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(Modifier.size(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                chapter.meaningIn(state.language),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "${chapter.name} · ${chapter.translation}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "${chapter.verses} ${strings.verses}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            item {
                Text(
                    strings.offlineNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun ContinueCard(chapter: Int, verse: Int, onClick: () -> Unit) {
    val strings = LocalStrings.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                strings.continueReading,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                "$chapter.$verse",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterScreen(
    state: AppUiState,
    chapterNumber: Int,
    onBack: () -> Unit,
    onOpenVerse: (Int) -> Unit,
    onSelectVersion: (String) -> Unit,
    playback: PlaybackState
) {
    val strings = LocalStrings.current
    val chapter = state.chapter

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(chapter?.meaning ?: strings.chapters) },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text(strings.back) }
                }
            )
        }
    ) { padding ->
        if (chapter == null || chapter.chapter != chapterNumber) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Column {
                    Text(chapter.name, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        chapter.translation,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(chapter.summary, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        strings.version,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item {
                VersionRow(state, onSelectVersion)
            }
            item {
                Text(
                    strings.verses + " · " + chapter.verses.size,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            items(chapter.verses, key = { it.v }) { verse ->
                VerseRow(
                    verse = verse,
                    state = state,
                    isPlaying = playback.matches(chapterNumber, verse.v) && playback.isPlaying,
                    onClick = { onOpenVerse(verse.v) }
                )
            }
        }
    }
}

@Composable
fun VersionRow(state: AppUiState, onSelect: (String) -> Unit) {
    val active = state.activeVersionKey()
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(state.versions(), key = { it.key }) { entry ->
            FilterChip(
                selected = entry.key == active,
                onClick = { onSelect(entry.key) },
                label = { Text(entry.author, style = MaterialTheme.typography.labelMedium) }
            )
        }
    }
}

@Composable
private fun VerseRow(
    verse: VerseDoc,
    state: AppUiState,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    val key = state.activeVersionKey()
    val text = key?.let { verse.versions[it] }?.tr.orEmpty()
    val preview = text.ifBlank { verse.slok }.replace('\n', ' ').take(110)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (isPlaying) {
                Text(
                    "\u266A",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                verse.v.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Start,
                modifier = Modifier.width(34.dp)
            )
            Text(
                preview,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** Language labels come from the enum so the picker never shows a stale locale. */
fun languageLabel(language: Language): String = language.nativeLabel
