package com.hex.gitareader.data

import android.content.res.AssetManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * Reads the bundled dataset. Everything lives in `assets/data`, so the app never
 * touches the network: 18 chapters x {English, Hindi, Odia} plus a shared set of
 * Sanskrit commentaries.
 */
class GitaRepository(private val assets: AssetManager) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val chapterCache = mutableMapOf<String, ChapterDoc>()
    private val saCache = mutableMapOf<Int, SaChapter>()
    private var cachedIndex: GitaIndex? = null
    private var cachedAudio: AudioManifest? = null
    private val lock = Mutex()

    suspend fun index(): GitaIndex = lock.withLock {
        cachedIndex ?: read("data/index.json", GitaIndex.serializer()).also { cachedIndex = it }
    }

    suspend fun audioManifest(): AudioManifest = lock.withLock {
        cachedAudio ?: read("audio/manifest.json", AudioManifest.serializer())
            .also { cachedAudio = it }
    }

    suspend fun chapter(language: Language, number: Int): ChapterDoc = lock.withLock {
        val key = "${language.key}:$number"
        chapterCache[key] ?: read(
            "data/${language.key}/chapter_$number.json",
            ChapterDoc.serializer()
        ).also { chapterCache[key] = it }
    }

    suspend fun sanskritCommentaries(number: Int): SaChapter = lock.withLock {
        saCache[number] ?: read(
            "data/sa/chapter_$number.json",
            SaChapter.serializer()
        ).also { saCache[number] = it }
    }

    private suspend fun <T> read(path: String, serializer: kotlinx.serialization.DeserializationStrategy<T>): T =
        withContext(Dispatchers.IO) {
            assets.open(path).bufferedReader().use { reader ->
                json.decodeFromString(serializer, reader.readText())
            }
        }
}
