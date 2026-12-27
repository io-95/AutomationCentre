package io.github.io95.automationcentre

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.util.Date

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    PrototypeScreen(onSetWallpaper = ::openWallpaperPreview)
                }
            }
        }
    }

    private fun openWallpaperPreview() {
        startActivity(
            Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(this, DayNightWallpaperService::class.java),
            ),
        )
    }
}

@Composable
private fun PrototypeScreen(onSetWallpaper: () -> Unit) {
    val context = LocalContext.current
    var switchAt by remember { mutableLongStateOf(readSwitchAt(context)) }

    fun switchIn(minutes: Int) {
        switchAt = System.currentTimeMillis() + minutes * 60_000L
        writeSwitchAt(context, switchAt)
    }

    Column(
        modifier = Modifier.safeDrawingPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Button(onClick = onSetWallpaper) { Text(stringResource(R.string.prototype_set_wallpaper)) }
        Button(onClick = { switchIn(1) }) { Text(stringResource(R.string.prototype_switch_in_1_minute)) }
        Button(onClick = { switchIn(5) }) { Text(stringResource(R.string.prototype_switch_in_5_minutes)) }
        Text(
            if (switchAt == NO_SWITCH) {
                stringResource(R.string.prototype_light)
            } else {
                stringResource(R.string.prototype_switch_at, DateFormat.getTimeFormat(context).format(Date(switchAt)))
            },
        )
    }
}
