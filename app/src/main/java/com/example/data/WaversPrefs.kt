package com.example.data

import android.content.Context
import com.example.domain.TranslateSpeed

private const val PREFS_NAME = "wavers_app_prefs"
private const val KEY_FIRST_RUN_DONE = "first_run_setup_completed"
private const val KEY_TRANSLATE_SPEED = "live_translate_speed"

/**
 * Lightweight SharedPreferences store for one-time onboarding state and app-level flags.
 */
object WaversPrefs {

    fun isFirstRunCompleted(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_FIRST_RUN_DONE, false)

    fun setFirstRunCompleted(context: Context, completed: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_FIRST_RUN_DONE, completed)
            .apply()
    }

    fun getTranslateSpeed(context: Context): TranslateSpeed {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TRANSLATE_SPEED, TranslateSpeed.FAST.name)
        return TranslateSpeed.entries.firstOrNull { it.name == raw } ?: TranslateSpeed.FAST
    }

    fun setTranslateSpeed(context: Context, speed: TranslateSpeed) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TRANSLATE_SPEED, speed.name)
            .apply()
    }
}
