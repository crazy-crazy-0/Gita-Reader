package com.hex.gitareader.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File

/** Bookmarks are a small JSON file in the app's private storage — no database needed. */
class BookmarkStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = false }
    private val file: File get() = File(context.filesDir, "bookmarks.json")
    private val serializer = ListSerializer(Bookmark.serializer())

    private val _bookmarks = MutableStateFlow<List<Bookmark>>(emptyList())
    val bookmarks: StateFlow<List<Bookmark>> = _bookmarks.asStateFlow()

    suspend fun load() = withContext(Dispatchers.IO) {
        val text = if (file.exists()) file.readText() else "[]"
        _bookmarks.value = runCatching { json.decodeFromString(serializer, text) }
            .getOrDefault(emptyList())
    }

    suspend fun toggle(bookmark: Bookmark) = withContext(Dispatchers.IO) {
        val current = _bookmarks.value
        val existing = current.firstOrNull {
            it.chapter == bookmark.chapter && it.verse == bookmark.verse
        }
        val updated = if (existing != null) current - existing else current + bookmark
        _bookmarks.value = updated
        file.writeText(json.encodeToString(serializer, updated))
    }

    fun isBookmarked(chapter: Int, verse: Int): Boolean =
        _bookmarks.value.any { it.chapter == chapter && it.verse == verse }
}
