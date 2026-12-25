package com.polovinkin.quicklaunch

import android.app.Application
import android.content.Context
import android.content.pm.LauncherApps
import android.content.res.Configuration
import android.content.res.Resources
import android.os.SystemClock
import android.os.UserHandle
import android.util.Log
import com.polovinkin.quicklaunch.clipboard.ClipboardLinkSource
import com.polovinkin.quicklaunch.index.AppIndex
import com.polovinkin.quicklaunch.launch.AppLauncher
import com.polovinkin.quicklaunch.overlay.OverlayController
import com.polovinkin.quicklaunch.suggest.Suggestions
import com.polovinkin.quicklaunch.ui.IconLoader

class QuickLaunchApp : Application() {

    lateinit var index: AppIndex
        private set
    lateinit var icons: IconLoader
        private set
    lateinit var launcher: AppLauncher
    lateinit var overlay: OverlayController
        private set
    /** App-scoped so its per-clip cache outlives the panel, which the overlay rebuilds on every show. */
    lateinit var clipboardLinks: ClipboardLinkSource
        private set
    lateinit var suggestions: Suggestions
        private set

    private var localeTags: String = ""

    override fun onCreate() {
        val t0 = SystemClock.elapsedRealtimeNanos()
        super.onCreate()
        localeTags = currentLocaleTags()
        index = AppIndex(this)
        icons = IconLoader(this, index)
        launcher = AppLauncher(this, index)
        overlay = OverlayController(this)
        clipboardLinks = ClipboardLinkSource(this)
        suggestions = Suggestions(this)

        // Cache load runs concurrently with LaunchActivity.onCreate; the activity waits a few ms at most.
        Bg.bg.post { index.loadCache() }

        getSystemService(LauncherApps::class.java).registerCallback(packageCallback, Bg.bg)

        if (Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "app.onCreate took ${(SystemClock.elapsedRealtimeNanos() - t0) / 1000} us")
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val next = currentLocaleTags()
        if (next != localeTags) {
            localeTags = next
            index.revalidate(force = true)
        }
    }

    private fun currentLocaleTags(): String =
        Resources.getSystem().configuration.locales.toLanguageTags()

    private val packageCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = changed(packageName)
        override fun onPackageAdded(packageName: String, user: UserHandle) = changed(packageName)
        override fun onPackageChanged(packageName: String, user: UserHandle) = changed(packageName)
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) =
            packageNames.forEach(::changed)
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) =
            packageNames.forEach(::changed)
        override fun onPackagesSuspended(packageNames: Array<out String>, user: UserHandle) =
            packageNames.forEach(::changed)
        override fun onPackagesUnsuspended(packageNames: Array<out String>, user: UserHandle) =
            packageNames.forEach(::changed)

        private fun changed(packageName: String) {
            icons.invalidatePackage(packageName)
            index.revalidate(force = true)
        }
    }

    companion object {
        const val TAG = "QL"
        fun get(context: Context): QuickLaunchApp = context.applicationContext as QuickLaunchApp
    }
}
