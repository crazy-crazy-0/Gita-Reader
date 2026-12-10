package com.hex.gitareader.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.hex.gitareader.data.Language
import com.hex.gitareader.ui.AppUiState
import com.hex.gitareader.ui.LocalStrings
import com.hex.gitareader.player.PlaybackState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerseScreen(
    state: AppUiState,
    chapterNumber: Int,
    verseNumber: Int,
    onBack: () -> Unit,
    onOpenVerse: (Int) -> Unit,
    onToggleBookmark: (String) -> Unit,
    playback: PlaybackState,
    onToggleAudio: () -> Unit
) {
    val strings = LocalStrings.current
    val chapter = state.chapter
    val verse = if (chapter?.chapter == chapterNumber) state.verse(verseNumber) else null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${strings.verse} $chapterNumber.$verseNumber") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text(strings.back) }
                },
                actions = {
                    if (verse != null) {
                        val saved = state.isBookmarked(chapterNumber, verseNumber)
                        val preview = state.activeVersionKey()
                            ?.let { key -> verse.versions[key]?.tr }
                            .orEmpty()
                        TextButton(onClick = { onToggleBookmark(preview) }) {
                            Text(if (saved) strings.bookmarked else strings.addBookmark)
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (verse == null) {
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

        val versionKey = state.activeVersionKey()
        val version = versionKey?.let { verse.versions[it] }
        val sanskrit = state.sanskritVerses[verseNumber].orEmpty()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            if (verse.speaker.isNotBlank()) {
                Text(
                    verse.speaker,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(6.dp))
            }

            Text(
                verse.slok,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Text(
                verse.translit,
                style = MaterialTheme.typography.bodySmall,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val audioPath = state.audioFor(chapterNumber, verseNumber)
            if (audioPath != null) {
                Spacer(Modifier.height(14.dp))
                val active = playback.matches(chapterNumber, verseNumber)
                val playing = active && playback.isPlaying
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(onClick = onToggleAudio) {
                        Text(if (playing) strings.pauseAudio else strings.listen)
                    }
                    if (active) {
                        Spacer(Modifier.width(14.dp))
                        LinearProgressIndicator(
                            progress = { playback.progress },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionCard(
                title = strings.translation,
                subtitle = version?.a.orEmpty()
            ) {
                if (version == null || version.tr.isBlank()) {
                    Text(
                        strings.noCommentary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(version.tr, style = MaterialTheme.typography.bodyLarge)
                }
            }

            val commentaryText = version?.cm.orEmpty()
            if (commentaryText.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                SectionCard(title = strings.commentary, subtitle = version?.a.orEmpty()) {
                    Text(commentaryText, style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (sanskrit.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                var expanded by remember(verseNumber) { mutableStateOf(false) }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expanded = !expanded },
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(
                            strings.sanskritCommentaries,
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (!expanded) {
                            Text(
                                sanskrit.entries.joinToString(", ") { it.value.a },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            sanskrit.forEach { (_, text) ->
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text.a,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(text.cm, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    onClick = { onOpenVerse(verseNumber - 1) },
                    enabled = verseNumber > 1
                ) { Text(strings.previous) }
                TextButton(
                    onClick = { onOpenVerse(verseNumber + 1) },
                    enabled = chapter != null && verseNumber < chapter.verses.size
                ) { Text(strings.next) }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.labelMedium)
                if (subtitle.isNotBlank()) {
                    Spacer(Modifier.height(0.dp))
                    Text(
                        " · $subtitle",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: AppUiState,
    onBack: () -> Unit,
    onLanguage: (Language) -> Unit,
    onVersion: (String) -> Unit,
    onFontScale: (Float) -> Unit,
    onDarkTheme: (Boolean) -> Unit
) {
    val strings = LocalStrings.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.settings) },
                navigationIcon = { TextButton(onClick = onBack) { Text(strings.back) } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(strings.language, style = MaterialTheme.typography.titleSmall)
            Language.entries.forEach { language ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLanguage(language) }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = state.language == language,
                        onClick = { onLanguage(language) }
                    )
                    Column(Modifier.padding(start = 8.dp)) {
                        Text(language.nativeLabel, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            language.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider(Modifier.padding(vertical = 12.dp))

            Text(strings.version, style = MaterialTheme.typography.titleSmall)
            state.versions().forEach { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onVersion(entry.key) }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = state.activeVersionKey() == entry.key,
                        onClick = { onVersion(entry.key) }
                    )
                    Text(
                        entry.author,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }

            HorizontalDivider(Modifier.padding(vertical = 12.dp))

            Text(
                "${strings.textSize} · ${(state.settings.fontScale * 100).roundToInt()}%",
                style = MaterialTheme.typography.titleSmall
            )
            Slider(
                value = state.settings.fontScale,
                onValueChange = onFontScale,
                valueRange = 0.8f..1.8f,
                steps = 9
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(strings.darkTheme, style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = state.settings.darkTheme,
                    onCheckedChange = onDarkTheme
                )
            }

            HorizontalDivider(Modifier.padding(vertical = 12.dp))

            Text(strings.about, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Text(strings.offlineNote, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            Text(
                strings.odiaNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Dataset: vedicscriptures/bhagavad-gita (MIT). 22 commentaries, 18 chapters.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksScreen(
    state: AppUiState,
    onBack: () -> Unit,
    onOpen: (Int, Int) -> Unit
) {
    val strings = LocalStrings.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.bookmarks) },
                navigationIcon = { TextButton(onClick = onBack) { Text(strings.back) } }
            )
        }
    ) { padding ->
        if (state.bookmarks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    strings.noBookmarks,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.bookmarks, key = { "${it.chapter}.${it.verse}" }) { bookmark ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(bookmark.chapter, bookmark.verse) },
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(
                            "${bookmark.chapter}.${bookmark.verse} · ${bookmark.chapterTitle}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (bookmark.preview.isNotBlank()) {
                            Text(
                                bookmark.preview,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}
