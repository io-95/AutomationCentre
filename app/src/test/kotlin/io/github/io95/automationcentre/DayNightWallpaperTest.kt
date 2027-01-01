package io.github.io95.automationcentre

import android.app.WallpaperManager
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.os.Looper
import android.view.SurfaceHolder
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import io.github.io95.automationcentre.ui.setLiveWallpaper
import java.lang.reflect.Proxy
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowBuild

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DayNightWallpaperTest {
    private val app = RuntimeEnvironment.getApplication() as AutomationCentreApp
    private val screen = createBitmap(108, 240)

    /** Every color the screen has shown, in order. */
    private val shown = mutableListOf<Int>()

    private val holder = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(SurfaceHolder::class.java)) { _, method, _ ->
        when (method.name) {
            "lockHardwareCanvas" -> Canvas(screen)
            "unlockCanvasAndPost" -> shown.add(screen[54, 120]).let { null }
            else -> null
        }
    } as SurfaceHolder

    @Test
    fun followsActivePairAndSun() {
        val first = createPair(Color.RED, Color.BLUE)
        val second = createPair(Color.GREEN, Color.BLACK)
        runBlocking { app.pairManager.activate(first) }
        setSun(hoursFromNoon = 12)

        val engine = Robolectric.buildService(DayNightWallpaperService::class.java).create().get().onCreateEngine()
        engine.onCreate(holder)
        engine.onSurfaceChanged(holder, 0, screen.width, screen.height)
        waitForColor(Color.BLUE)
        assertEquals("No light image at night, not even for a moment", 1, shown.distinctBy(::nearest).size)

        runBlocking { app.pairManager.activate(second) }
        waitForColor(Color.BLACK)
        setSun(hoursFromNoon = 0)
        waitForColor(Color.GREEN)

        // Switches at once when the screen turns on, without loading anything
        shown.clear()
        engine.onVisibilityChanged(true)
        assertEquals(listOf(Color.GREEN), shown.map(::nearest))

        // A new clock time moves the next switch
        app.sendBroadcast(Intent(Intent.ACTION_TIME_CHANGED))
        waitUntil { shown.size == 2 }

        // Without an active pair the built-in images appear
        val before = shown.last()
        runBlocking { app.pairManager.deactivate(second) }
        waitUntil { shown.last() != before }

        engine.onSurfaceDestroyed(holder)
        shown.clear()
        engine.onVisibilityChanged(true)
        assertEquals(emptyList<Int>(), shown)
        engine.onDestroy()
    }

    @Test
    fun lockScreenGetsTheImageOnlyWhereItShowsNoLiveWallpaper() {
        val manager = WallpaperManager.getInstance(app)
        fun lockScreen() = shadowOf(manager).getBitmap(WallpaperManager.FLAG_LOCK)?.let { nearest(it[54, 120]) }
        setLiveWallpaper(app)
        runBlocking { app.pairManager.activate(createPair(Color.RED, Color.BLUE)) }
        setSun(hoursFromNoon = 12)
        fun startEngine() = Robolectric.buildService(DayNightWallpaperService::class.java).create().get().onCreateEngine().apply {
            onCreate(holder)
            onSurfaceChanged(holder, 0, screen.width, screen.height)
        }

        ShadowBuild.setManufacturer("Google")
        val unaffected = startEngine()
        waitForColor(Color.BLUE)
        repeat(20) { idle() }
        assertEquals(null, lockScreen())
        unaffected.onDestroy()

        ShadowBuild.setManufacturer("HUAWEI")
        val affected = startEngine()
        waitUntil { lockScreen() == Color.BLUE }
        // Unlike a device, Robolectric forgets the live wallpaper when the lock screen gets an image
        setLiveWallpaper(app)
        setSun(hoursFromNoon = 0)
        waitUntil { lockScreen() == Color.RED }

        // Nothing is written again while the image stays the same
        manager.setBitmap(createBitmap(108, 240).apply { eraseColor(Color.GREEN) }, null, false, WallpaperManager.FLAG_LOCK)
        app.sendBroadcast(Intent(Intent.ACTION_SCREEN_ON))
        repeat(20) { idle() }
        assertEquals(Color.GREEN, lockScreen())
        affected.onDestroy()
    }

    @Test
    fun imageFillsPortraitAndLandscape() {
        for ((width, height) in listOf(1080 to 2400, 2400 to 1080)) {
            val bitmap = app.getDrawable(R.drawable.default_wallpaper_dark)!!.toCroppedBitmap(width, height)

            for (x in listOf(0, width - 1)) for (y in listOf(0, height - 1)) {
                assertEquals("$x,$y of ${width}x$height", 255, Color.alpha(bitmap[x, y]))
            }
        }
    }

    private fun createPair(light: Int, dark: Int): Long =
        runBlocking { app.pairManager.create("Paar", "", testImage(light).path, testImage(dark).path) }

    /** A place on the equator where it is noon right now, or that many hours later. */
    private fun setSun(hoursFromNoon: Int) = runBlocking {
        val utcHours = Instant.now().epochSecond % 86_400 / 3600.0
        val longitude = (12 + hoursFromNoon - utcHours) * 15
        val location = AppLocation("Äquator", 0.0, (longitude + 540) % 360 - 180, Instant.now())
        app.settings.setLocation(location)
    }

    private fun waitForColor(color: Int) = waitUntil { shown.lastOrNull()?.let(::nearest) == color }

    private fun waitUntil(condition: () -> Boolean) {
        val end = System.nanoTime() + 10_000_000_000
        while (!condition()) {
            check(System.nanoTime() < end) { "Not reached, shown: ${shown.map(Integer::toHexString)}" }
            idle()
        }
    }

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(10)
    }

    /** JPEG shifts colors slightly. */
    private fun nearest(color: Int): Int = listOf(Color.RED, Color.GREEN, Color.BLUE, Color.BLACK).minBy {
        listOf<(Int) -> Int>(Color::red, Color::green, Color::blue).sumOf { part -> kotlin.math.abs(part(it) - part(color)) }
    }
}
