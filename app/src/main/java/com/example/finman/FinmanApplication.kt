package com.example.finman

import android.app.Application
import com.example.finman.di.AppContainer

class FinmanApplication : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
