package com.example.myapplication.theme

import android.app.Activity
import android.content.Context
import com.example.myapplication.R

enum class ThemeOption { DEFAULT, PINK, DARK }

object ThemeManager {
    private const val PREF = "theme_pref"
    private const val KEY = "app_theme"

    fun get(context: Context): ThemeOption {
        val idx = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt(KEY, 0)
        return ThemeOption.values().getOrElse(idx) { ThemeOption.DEFAULT }
    }

    fun set(context: Context, option: ThemeOption) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit().putInt(KEY, option.ordinal).apply()
    }

    /** setContentView 이전에 호출 */
    fun apply(activity: Activity) {
        when (get(activity)) {
            ThemeOption.DEFAULT -> activity.setTheme(R.style.ThemeAppDefault)
            ThemeOption.PINK    -> activity.setTheme(R.style.ThemeAppPink)
            ThemeOption.DARK    -> activity.setTheme(R.style.ThemeAppDark)
        }
    }
}
