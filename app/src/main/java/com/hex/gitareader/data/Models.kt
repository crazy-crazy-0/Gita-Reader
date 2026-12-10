package com.hex.gitareader.data

import kotlinx.serialization.Serializable

/**
 * The three reading languages. The Sanskrit shloka itself is identical in every
 * language; what changes is the interface, the chapter description, the verse
 * translation and the commentary.
 */
enum class Language(val key: String, val label: String, val nativeLabel: String) {
    ENGLISH("en", "English", "English"),
    HINDI("hi", "Hindi", "हिन्दी"),
    ODIA("od", "Odia", "ଓଡ଼ିଆ");

    companion object {
        fun from(key: String?): Language = entries.firstOrNull { it.key == key } ?: ENGLISH
    }
}

@Serializable
data class VersionText(
    val a: String = "",
    val tr: String = "",
    val cm: String = ""
)

@Serializable
data class VerseDoc(
    val v: Int,
    val slok: String = "",
    val translit: String = "",
    val speaker: String = "",
    val versions: Map<String, VersionText> = emptyMap()
)

@Serializable
data class ChapterDoc(
    val chapter: Int,
    val name: String = "",
    val translation: String = "",
    val transliteration: String = "",
    val meaning: String = "",
    val summary: String = "",
    val verses: List<VerseDoc> = emptyList()
)

@Serializable
data class ChapterSummary(
    val n: Int,
    val verses: Int = 0,
    val name: String = "",
    val translation: String = "",
    val meaning: Map<String, String> = emptyMap()
) {
    fun meaningIn(language: Language): String = meaning[language.key] ?: meaning["en"].orEmpty()
}

@Serializable
data class VersionEntry(val key: String, val author: String = "")

@Serializable
data class GitaIndex(
    val chapters: List<ChapterSummary> = emptyList(),
    val versions: Map<String, List<VersionEntry>> = emptyMap()
) {
    fun versionsFor(language: Language): List<VersionEntry> =
        versions[language.key].orEmpty()

    val sanskritVersions: List<VersionEntry>
        get() = versions["sa"].orEmpty()
}

@Serializable
data class SaVerse(val v: Int, val versions: Map<String, VersionText> = emptyMap())

@Serializable
data class SaChapter(val chapter: Int, val verses: List<SaVerse> = emptyList())

/** `chapter.verse` -> asset path, for the bundled Sanskrit recitations. */
@Serializable
data class AudioManifest(
    val count: Int = 0,
    val files: Map<String, String> = emptyMap()
)

/** A saved place in the text. */
@Serializable
data class Bookmark(
    val chapter: Int,
    val verse: Int,
    val chapterTitle: String = "",
    val preview: String = "",
    val createdAt: Long = 0L
)
