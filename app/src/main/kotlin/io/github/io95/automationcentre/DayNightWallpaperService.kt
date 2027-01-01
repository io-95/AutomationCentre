package io.github.io95.automationcentre

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DayNightWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = DayNightEngine()

    private data class Target(val holder: SurfaceHolder, val width: Int, val height: Int)

    /** Both images stay decoded, so a switch only has to copy pixels. */
    private class Images(val holder: SurfaceHolder, val paths: Pair<String?, String?>, val light: Bitmap, val dark: Bitmap)

    /** Setting it takes a moment, so only the [image] of another pair or time of day counts as new. */
    private class LockScreen(val paths: Pair<String?, String?>, val light: Boolean, val image: Bitmap) {
        override fun equals(other: Any?) = other is LockScreen && paths == other.paths && light == other.light
        override fun hashCode() = 31 * paths.hashCode() + light.hashCode()
    }

    private inner class DayNightEngine : Engine() {
        private val scope = MainScope()
        private val target = MutableStateFlow<Target?>(null)
        private var images: Images? = null
        private var location: AppLocation? = null
        private var nextSwitch: Job? = null
        private val lockScreen = MutableStateFlow<LockScreen?>(null)

        /** The wait for the next switch is a duration. It is wrong once the clock was changed and stands still in sleep. */
        private val systemEvents = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = draw()
        }

        @OptIn(ExperimentalCoroutinesApi::class)
        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            val app = application as AutomationCentreApp
            val changes = IntentFilter(Intent.ACTION_TIME_CHANGED).apply { addAction(Intent.ACTION_TIMEZONE_CHANGED) }
            if (lockScreenNeedsImage()) {
                // The wallpaper itself only becomes visible after unlocking, too late for the lock screen
                changes.addAction(Intent.ACTION_SCREEN_ON)
                scope.launch(Dispatchers.IO) { lockScreen.filterNotNull().collect { setLockScreenImage(app, it.image) } }
            }
            ContextCompat.registerReceiver(app, systemEvents, changes, ContextCompat.RECEIVER_NOT_EXPORTED)
            // Only the paths, so that a new title does not load the images again
            val paths = app.pairManager.activePair
                .map { pair -> pair?.let { it.lightImagePath to it.darkImagePath } }
                .distinctUntilChanged()
            val loaded = combine(paths, target, ::Pair).mapLatest { (paths, target) ->
                target?.let { load(it, paths?.first, paths?.second) }
            }
            scope.launch {
                // Waits for both, otherwise the light image could flash at night
                combine(loaded, app.settings.location, ::Pair).collect { (newImages, newLocation) ->
                    images = newImages
                    location = newLocation
                    draw()
                }
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            target.value = Target(holder, width, height)
        }

        override fun onSurfaceRedrawNeeded(holder: SurfaceHolder) = draw()

        override fun onVisibilityChanged(visible: Boolean) {
            if (visible) draw()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            target.value = null
            images = null
        }

        override fun onDestroy() {
            application.unregisterReceiver(systemEvents)
            scope.cancel()
        }

        private fun draw() {
            val images = images ?: return
            val now = Instant.now()
            val event = location?.let {
                SunTimeCalculator.nextEvent(now, ZoneId.systemDefault(), it.latitude, it.longitude)
            }

            val light = isLight(now, location, event)
            val image = if (light) images.light else images.dark
            // Without a pair it stays as it is, the example is of no use there
            if (images.paths.first != null) lockScreen.value = LockScreen(images.paths, light, image)

            val canvas = images.holder.lockHardwareCanvas() ?: return
            try {
                canvas.drawBitmap(image, 0f, 0f, null)
            } finally {
                images.holder.unlockCanvasAndPost(canvas)
            }

            // Also runs behind other apps, so the right image is already there when they close. Never wakes the device.
            nextSwitch?.cancel()
            nextSwitch = event?.let {
                scope.launch {
                    delay(Duration.between(now, it.time).toMillis() + 1)
                    draw()
                }
            }
        }
    }

    private suspend fun load(target: Target, lightPath: String?, darkPath: String?) = withContext(Dispatchers.IO) {
        fun image(path: String?, @DrawableRes default: Int): Bitmap {
            val stored = path?.let { decodeImage(it, target.width, target.height) }?.toDrawable(resources)
            return (stored ?: getDrawable(default)!!).toCroppedBitmap(target.width, target.height)
        }
        Images(
            target.holder,
            paths = lightPath to darkPath,
            light = image(lightPath, R.drawable.default_wallpaper_light),
            dark = image(darkPath, R.drawable.default_wallpaper_dark),
        )
    }
}

/**
 * Follows [event], the next sunrise or sunset, so that image and announced switch time always agree.
 * Without a location the light image stays.
 */
private fun isLight(now: Instant, location: AppLocation?, event: SunEvent?): Boolean = when {
    location == null -> true
    event == null -> SunTimeCalculator.isDay(now, location.latitude, location.longitude)
    else -> !event.isSunrise
}

/** Fills the whole area and cuts off what sticks out, like a normal wallpaper. */
fun Drawable.toCroppedBitmap(width: Int, height: Int): Bitmap {
    val scale = max(width.toFloat() / intrinsicWidth, height.toFloat() / intrinsicHeight)
    val scaledWidth = (intrinsicWidth * scale).roundToInt()
    val scaledHeight = (intrinsicHeight * scale).roundToInt()
    val left = (width - scaledWidth) / 2
    val top = (height - scaledHeight) / 2
    val bitmap = createBitmap(width, height)
    setBounds(left, top, left + scaledWidth, top + scaledHeight)
    draw(Canvas(bitmap))
    return bitmap
}
