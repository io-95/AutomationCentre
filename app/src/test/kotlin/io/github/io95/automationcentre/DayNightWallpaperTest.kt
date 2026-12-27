package io.github.io95.automationcentre

import android.graphics.Color
import androidx.core.graphics.get
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DayNightWallpaperTest {
    private val context = RuntimeEnvironment.getApplication()

    @Test
    fun turnsDarkExactlyAtSwitchTime() {
        assertFalse(isDark(now = 999, switchAt = 1000))
        assertTrue(isDark(now = 1000, switchAt = 1000))
        assertFalse(isDark(now = System.currentTimeMillis(), switchAt = NO_SWITCH))
    }

    @Test
    fun switchTimeIsStored() {
        assertEquals(NO_SWITCH, readSwitchAt(context))
        writeSwitchAt(context, 1234)
        assertEquals(1234, readSwitchAt(context))
    }

    @Test
    fun imageFillsPortraitAndLandscape() {
        for ((width, height) in listOf(1080 to 2400, 2400 to 1080)) {
            val bitmap = context.getDrawable(R.drawable.test_wallpaper_dark)!!.toCroppedBitmap(width, height)

            for (x in listOf(0, width - 1)) for (y in listOf(0, height - 1)) {
                assertEquals("$x,$y of ${width}x$height", 255, Color.alpha(bitmap[x, y]))
            }
        }
    }
}
