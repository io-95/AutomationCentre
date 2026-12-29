package io.github.io95.automationcentre

import android.app.Application

class AutomationCentreApp : Application() {
    /** Shared by app and wallpaper service, otherwise the service would miss changes. */
    val pairManager by lazy { WallpaperPairManager(WallpaperDatabase.open(this).wallpaperRepository(), ImageStorage(this)) }
    val settings by lazy { SettingsRepository(this) }
}
