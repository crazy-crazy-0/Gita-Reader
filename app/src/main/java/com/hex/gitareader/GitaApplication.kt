package com.hex.gitareader

import android.app.Application
import com.hex.gitareader.di.AppContainer

class GitaApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
