package com.tazzifood.app

import android.app.Application
import com.tazzifood.app.di.AppContainer

class TazziApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(applicationContext)
    }
}
