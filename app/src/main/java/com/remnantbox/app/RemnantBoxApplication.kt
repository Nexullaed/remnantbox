package com.remnantbox.app

import android.app.Application
import com.remnantbox.app.core.di.AppContainer

class RemnantBoxApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
