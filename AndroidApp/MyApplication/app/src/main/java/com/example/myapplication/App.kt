package com.example.myapplication

import android.app.Application

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
        applySavedTheme()
    }

    private fun applySavedTheme() {
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)
        when (prefs.getString("theme", "default")) {
            "pink" -> setTheme(R.style.ThemeAppPink)
            "dark" -> setTheme(R.style.ThemeAppDark)
            else -> setTheme(R.style.ThemeAppDefault)
        }
    }

    companion object {
        lateinit var instance: App
            private set
    }
}
