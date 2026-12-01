package com.polovinkin.quicklaunch.settings

import android.content.Context
import android.content.SharedPreferences

/**
 * Persistent user preferences stored in the shared "ql" preferences file.
 * Keeps keys in one place so LauncherPanel and SettingsActivity stay in sync.
 */
object AppSettings {
    const val PREFS_NAME = "ql"
    private const val KEY_CLIPBOARD_LINKS = "clipboard_links_enabled"
    private const val KEY_CALCULATOR = "calculator_enabled"

    fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isClipboardLinksEnabled(prefs: SharedPreferences): Boolean =
        prefs.getBoolean(KEY_CLIPBOARD_LINKS, false)

    fun setClipboardLinksEnabled(prefs: SharedPreferences, enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CLIPBOARD_LINKS, enabled).apply()
    }

    fun isCalculatorEnabled(prefs: SharedPreferences): Boolean =
        prefs.getBoolean(KEY_CALCULATOR, true)

    fun setCalculatorEnabled(prefs: SharedPreferences, enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CALCULATOR, enabled).apply()
    }
}
