package io.github.io95.automationcentre.ui

import android.app.Application
import android.app.WallpaperManager
import android.content.ComponentName
import io.github.io95.automationcentre.DayNightWallpaperService
import org.robolectric.Shadows.shadowOf

/** Does what the user does in the preview. Only the system may call this on a device, so it is not in the public SDK. */
fun setLiveWallpaper(app: Application) {
    shadowOf(app).grantPermissions("android.permission.SET_WALLPAPER_COMPONENT")
    WallpaperManager::class.java.getMethod("setWallpaperComponent", ComponentName::class.java)
        .invoke(WallpaperManager.getInstance(app), ComponentName(app, DayNightWallpaperService::class.java))
}
