package com.hex.gitareader.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore("gita_settings")

/** Everything the reader can change. Persisted, so the choice survives restarts. */
data class Settings(
    val language: Language = Language.ENGLISH,
    val versionByLanguage: Map<String, String> = emptyMap(),
    val fontScale: Float = 1f,
    val darkTheme: Boolean = false,
    val lastChapter: Int = 1,
    val lastVerse: Int = 1
) {
    fun versionFor(language: Language): String? = versionByLanguage[language.key]
}

class SettingsStore(private val context: Context) {

    private object Keys {
        val language = stringPreferencesKey("language")
        val fontScale = floatPreferencesKey("font_scale")
        val darkTheme = booleanPreferencesKey("dark_theme")
        val lastChapter = intPreferencesKey("last_chapter")
        val lastVerse = intPreferencesKey("last_verse")
        fun version(language: Language) = stringPreferencesKey("version_${language.key}")
    }

    val settings: Flow<Settings> = context.settingsDataStore.data.map { prefs ->
        Settings(
            language = Language.from(prefs[Keys.language]),
            versionByLanguage = buildMap {
                Language.entries.forEach { language ->
                    prefs[Keys.version(language)]?.let { put(language.key, it) }
                }
            },
            fontScale = prefs[Keys.fontScale] ?: 1f,
            darkTheme = prefs[Keys.darkTheme] ?: false,
            lastChapter = prefs[Keys.lastChapter] ?: 1,
            lastVerse = prefs[Keys.lastVerse] ?: 1
        )
    }

    suspend fun setLanguage(language: Language) = context.settingsDataStore.edit {
        it[Keys.language] = language.key
    }

    suspend fun setVersion(language: Language, versionKey: String) = context.settingsDataStore.edit {
        it[Keys.version(language)] = versionKey
    }

    suspend fun setFontScale(scale: Float) = context.settingsDataStore.edit {
        it[Keys.fontScale] = scale.coerceIn(0.8f, 1.8f)
    }

    suspend fun setDarkTheme(enabled: Boolean) = context.settingsDataStore.edit {
        it[Keys.darkTheme] = enabled
    }

    suspend fun setLastRead(chapter: Int, verse: Int) = context.settingsDataStore.edit {
        it[Keys.lastChapter] = chapter
        it[Keys.lastVerse] = verse
    }
}
