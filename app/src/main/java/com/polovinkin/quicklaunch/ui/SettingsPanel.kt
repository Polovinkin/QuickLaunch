package com.polovinkin.quicklaunch.ui

import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.provider.Settings
import android.util.Log
import android.view.View
import android.widget.Switch
import android.widget.TextView
import com.polovinkin.quicklaunch.QuickLaunchApp
import com.polovinkin.quicklaunch.R
import com.polovinkin.quicklaunch.index.UsageSource
import com.polovinkin.quicklaunch.settings.AppSettings

/**
 * Controller for the minimalist settings view hosted inside the launcher card.
 * Keeps settings UI self-contained without leaving the active overlay or activity window.
 */
class SettingsPanel(
    private val app: QuickLaunchApp,
    val view: View,
    private val prefs: SharedPreferences,
    private val onBack: () -> Unit,
    private val onOpenSystemSettings: () -> Unit,
) {
    private val clipboardSwitch: Switch = view.findViewById(R.id.setting_clipboard_switch)
    private val calculatorSwitch: Switch = view.findViewById(R.id.setting_calculator_switch)
    private val usageStatus: TextView = view.findViewById(R.id.setting_usage_status)
    private val overlayStatus: TextView = view.findViewById(R.id.setting_overlay_status)

    init {
        view.findViewById<View>(R.id.settings_back).setOnClickListener { onBack() }

        view.findViewById<View>(R.id.setting_clipboard_row).setOnClickListener {
            val next = !clipboardSwitch.isChecked
            clipboardSwitch.isChecked = next
            AppSettings.setClipboardLinksEnabled(prefs, next)
        }

        view.findViewById<View>(R.id.setting_calculator_row).setOnClickListener {
            val next = !calculatorSwitch.isChecked
            calculatorSwitch.isChecked = next
            AppSettings.setCalculatorEnabled(prefs, next)
        }

        view.findViewById<View>(R.id.setting_usage_row).setOnClickListener {
            try {
                app.startActivity(
                    Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            } catch (e: RuntimeException) {
                Log.w(QuickLaunchApp.TAG, "usage access settings unavailable", e)
            }
            onOpenSystemSettings()
        }

        view.findViewById<View>(R.id.setting_overlay_row).setOnClickListener {
            try {
                app.startActivity(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${app.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            } catch (e: RuntimeException) {
                Log.w(QuickLaunchApp.TAG, "overlay settings unavailable", e)
            }
            onOpenSystemSettings()
        }
    }

    fun refresh() {
        clipboardSwitch.isChecked = AppSettings.isClipboardLinksEnabled(prefs)
        calculatorSwitch.isChecked = AppSettings.isCalculatorEnabled(prefs)
        usageStatus.setText(if (UsageSource.isGranted(app)) R.string.settings_status_on else R.string.settings_status_off)
        overlayStatus.setText(if (Settings.canDrawOverlays(app)) R.string.settings_status_on else R.string.settings_status_off)
    }
}
