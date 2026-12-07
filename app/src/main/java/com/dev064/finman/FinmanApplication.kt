package com.dev064.finman

import android.app.Application
import com.dev064.finman.di.AppContainer

class FinmanApplication : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
