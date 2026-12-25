package com.polovinkin.quicklaunch.index

import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import com.polovinkin.quicklaunch.search.TextNormalizer

/**
 * Resolves an app's launcher label in every language the user has added in system settings.
 *
 * Uses Android's own resource configuration resolution (no hardcoded dictionaries or transliteration).
 * When the device has only one system language, [resolve] is a no-op.
 */
internal class LocalizedLabels(private val appContext: Context) {

    private val pm: PackageManager = appContext.packageManager
    private val configs: Array<Configuration>

    init {
        val locales = Resources.getSystem().configuration.locales
        if (locales.size() <= 1) {
            configs = EMPTY_CONFIGS
        } else {
            val base = appContext.resources.configuration
            val seen = HashSet<String>(locales.size() * 2)
            val list = ArrayList<Configuration>(locales.size())
            for (i in 0 until locales.size()) {
                val locale = locales[i]
                if (seen.add(locale.toLanguageTag())) {
                    val cfg = Configuration(base)
                    cfg.setLocales(LocaleList(locale))
                    list.add(cfg)
                }
            }
            configs = if (list.size <= 1) EMPTY_CONFIGS else list.toTypedArray()
        }
    }

    /**
     * Returns localized variants of [info]'s launcher label that differ (after normalization) from
     * [primaryLabel] and from each other. Runs on the background thread during index revalidation.
     */
    fun resolve(info: LauncherActivityInfo, primaryLabel: String): List<String> {
        if (configs.isEmpty()) return emptyList()
        val labelRes = labelResId(info)
        if (labelRes == 0) return emptyList()

        val appInfo = info.applicationInfo
        val primaryNorm = TextNormalizer.normalize(primaryLabel)
        var alts: ArrayList<String>? = null
        var seenNorms: HashSet<String>? = null

        for (i in configs.indices) {
            val text = loadString(appInfo, configs[i], labelRes) ?: continue
            val norm = TextNormalizer.normalize(text)
            if (norm.isEmpty() || norm == primaryNorm) continue
            if (seenNorms == null) seenNorms = HashSet(configs.size)
            if (!seenNorms.add(norm)) continue
            if (alts == null) alts = ArrayList(configs.size)
            alts.add(text)
        }
        return alts ?: emptyList()
    }

    /**
     * Mirrors Android's ComponentInfo.loadLabel precedence:
     * activity nonLocalizedLabel -> activity labelRes -> application nonLocalizedLabel -> application labelRes.
     * Returns 0 when the label is hardcoded (non-localized) or absent.
     */
    private fun labelResId(info: LauncherActivityInfo): Int {
        val activityInfo: ActivityInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            info.activityInfo
        } else {
            try {
                pm.getActivityInfo(info.componentName, 0)
            } catch (_: PackageManager.NameNotFoundException) {
                null
            } catch (_: RuntimeException) {
                null
            }
        }
        if (activityInfo != null) {
            if (activityInfo.nonLocalizedLabel != null) return 0
            if (activityInfo.labelRes != 0) return activityInfo.labelRes
        }
        val appInfo = info.applicationInfo
        if (appInfo.nonLocalizedLabel != null) return 0
        return appInfo.labelRes
    }

    private fun loadString(appInfo: ApplicationInfo, config: Configuration, resId: Int): String? {
        return try {
            val res = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                pm.getResourcesForApplication(appInfo, config)
            } else {
                appContext.createPackageContext(appInfo.packageName, 0)
                    .createConfigurationContext(config)
                    .resources
            }
            res.getText(resId).toString().trim().ifEmpty { null }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } catch (_: Resources.NotFoundException) {
            null
        } catch (_: SecurityException) {
            null
        } catch (_: RuntimeException) {
            null
        }
    }

    companion object {
        private val EMPTY_CONFIGS = emptyArray<Configuration>()
    }
}
