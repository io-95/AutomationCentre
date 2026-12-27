package io.github.io95.automationcentre

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.core.graphics.createBitmap
import kotlin.math.max
import kotlin.math.roundToInt

class DayNightWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = DayNightEngine()

    private inner class DayNightEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private val drawRunnable = Runnable { draw() }

        // Both stay decoded, so a switch only has to copy pixels
        private var light: Bitmap? = null
        private var dark: Bitmap? = null

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            light = getDrawable(R.drawable.test_wallpaper_light)!!.toCroppedBitmap(width, height)
            dark = getDrawable(R.drawable.test_wallpaper_dark)!!.toCroppedBitmap(width, height)
            draw()
        }

        override fun onSurfaceRedrawNeeded(holder: SurfaceHolder) = draw()

        override fun onVisibilityChanged(visible: Boolean) {
            if (visible) draw() else handler.removeCallbacks(drawRunnable)
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            handler.removeCallbacks(drawRunnable)
            light = null
            dark = null
        }

        private fun draw() {
            val now = System.currentTimeMillis()
            val switchAt = readSwitchAt(this@DayNightWallpaperService)
            val bitmap = (if (isDark(now, switchAt)) dark else light) ?: return

            val canvas = surfaceHolder.lockHardwareCanvas() ?: return
            try {
                canvas.drawBitmap(bitmap, 0f, 0f, null)
            } finally {
                surfaceHolder.unlockCanvasAndPost(canvas)
            }

            // Covers a switch while the home screen stays open
            handler.removeCallbacks(drawRunnable)
            if (isVisible && switchAt != NO_SWITCH && switchAt > now) {
                handler.postDelayed(drawRunnable, switchAt - now)
            }
        }
    }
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
