package com.hex.gitareader.di

import android.content.Context
import com.hex.gitareader.data.BookmarkStore
import com.hex.gitareader.data.GitaRepository
import com.hex.gitareader.data.SettingsStore
import com.hex.gitareader.player.PlaybackController

/**
 * Hand-rolled dependency graph. The app has no network layer and no database,
 * so a generated graph would only add build surface for no benefit.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val repository: GitaRepository = GitaRepository(appContext.assets)
    val settingsStore: SettingsStore = SettingsStore(appContext)
    val bookmarkStore: BookmarkStore = BookmarkStore(appContext)
    val playback: PlaybackController = PlaybackController(appContext)
}
