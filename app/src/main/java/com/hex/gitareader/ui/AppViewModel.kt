package com.hex.gitareader.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hex.gitareader.data.Bookmark
import com.hex.gitareader.data.ChapterDoc
import com.hex.gitareader.data.GitaIndex
import com.hex.gitareader.data.Language
import com.hex.gitareader.data.Settings
import com.hex.gitareader.data.VersionEntry
import com.hex.gitareader.data.VersionText
import com.hex.gitareader.data.VerseDoc
import com.hex.gitareader.di.AppContainer
import com.hex.gitareader.player.PlaybackState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AppUiState(
    val settings: Settings = Settings(),
    val index: GitaIndex = GitaIndex(),
    val chapter: ChapterDoc? = null,
    val sanskritVerses: Map<Int, Map<String, VersionText>> = emptyMap(),
    val bookmarks: List<Bookmark> = emptyList(),
    val audioFiles: Map<String, String> = emptyMap(),
    val loadingChapter: Boolean = false,
    val ready: Boolean = false,
    val error: String? = null
) {
    val language: Language get() = settings.language

    fun versions(): List<VersionEntry> = index.versionsFor(language)

    /** The version the reader last picked for this language, else the first one. */
    fun activeVersionKey(): String? =
        settings.versionFor(language) ?: versions().firstOrNull()?.key

    fun activeVersion(): VersionEntry? = versions().firstOrNull { it.key == activeVersionKey() }

    fun verse(number: Int): VerseDoc? = chapter?.verses?.firstOrNull { it.v == number }

    fun isBookmarked(chapter: Int, verse: Int): Boolean =
        bookmarks.any { it.chapter == chapter && it.verse == verse }

    /** Asset path of the recitation for this verse, or null when none is bundled. */
    fun audioFor(chapter: Int, verse: Int): String? = audioFiles["$chapter.$verse"]
}

class AppViewModel(private val container: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    /** Recitation playback, owned by the application-scoped controller. */
    val playback: StateFlow<PlaybackState> = container.playback.state

    private var loadedChapter = 0

    init {
        viewModelScope.launch {
            container.settingsStore.settings.collect { settings ->
                val languageChanged = _state.value.settings.language != settings.language
                _state.update { it.copy(settings = settings) }
                if (languageChanged && loadedChapter > 0) openChapter(loadedChapter, force = true)
            }
        }
        viewModelScope.launch {
            container.bookmarkStore.load()
            container.bookmarkStore.bookmarks.collect { list ->
                _state.update { it.copy(bookmarks = list) }
            }
        }
        viewModelScope.launch {
            runCatching { container.repository.audioManifest() }
                .onSuccess { manifest ->
                    _state.update { it.copy(audioFiles = manifest.files) }
                }
        }
        viewModelScope.launch {
            runCatching { container.repository.index() }
                .onSuccess { index -> _state.update { it.copy(index = index, ready = true) } }
                .onFailure { error ->
                    _state.update { it.copy(ready = true, error = error.message) }
                }
        }
    }

    fun openChapter(number: Int, force: Boolean = false) {
        if (!force && loadedChapter == number && _state.value.chapter?.chapter == number) return
        viewModelScope.launch {
            _state.update { it.copy(loadingChapter = true, error = null) }
            val language = _state.value.settings.language
            runCatching {
                val chapter = container.repository.chapter(language, number)
                val sanskrit = container.repository.sanskritCommentaries(number)
                chapter to sanskrit.verses.associate { it.v to it.versions }
            }.onSuccess { (chapter, sanskrit) ->
                loadedChapter = number
                _state.update {
                    it.copy(
                        chapter = chapter,
                        sanskritVerses = sanskrit,
                        loadingChapter = false
                    )
                }
            }.onFailure { error ->
                _state.update { it.copy(loadingChapter = false, error = error.message) }
            }
        }
    }

    fun toggleAudio(chapter: Int, verse: Int) {
        val path = _state.value.audioFor(chapter, verse) ?: return
        container.playback.toggle(chapter, verse, path)
    }

    fun stopAudio() {
        container.playback.stop()
    }

    fun setLanguage(language: Language) = viewModelScope.launch {
        container.settingsStore.setLanguage(language)
    }

    fun setVersion(language: Language, versionKey: String) = viewModelScope.launch {
        container.settingsStore.setVersion(language, versionKey)
    }

    fun setFontScale(scale: Float) = viewModelScope.launch {
        container.settingsStore.setFontScale(scale)
    }

    fun setDarkTheme(enabled: Boolean) = viewModelScope.launch {
        container.settingsStore.setDarkTheme(enabled)
    }

    fun markRead(chapter: Int, verse: Int) = viewModelScope.launch {
        container.settingsStore.setLastRead(chapter, verse)
    }

    fun toggleBookmark(chapter: Int, verse: Int, title: String, preview: String) =
        viewModelScope.launch {
            container.bookmarkStore.toggle(
                Bookmark(
                    chapter = chapter,
                    verse = verse,
                    chapterTitle = title,
                    preview = preview.take(140),
                    createdAt = System.currentTimeMillis()
                )
            )
        }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AppViewModel(container) as T
    }
}
