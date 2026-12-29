package io.github.io95.automationcentre.ui

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import io.github.io95.automationcentre.DayNightWallpaperService
import io.github.io95.automationcentre.NO_SWITCH
import io.github.io95.automationcentre.R
import io.github.io95.automationcentre.readSwitchAt
import io.github.io95.automationcentre.writeSwitchAt
import java.util.Date

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    AppScaffold(
        title = stringResource(R.string.settings_title),
        navigationIcon = { AppIconButton(R.drawable.ic_back, stringResource(R.string.back), onBack) },
    ) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
            LocationSetting()
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.placeholder, 13))
                WallpaperPrototype()
            }
        }
    }
}

// shortcut: test controls from issue #4, removed with real sun times in issue #12
@Composable
private fun WallpaperPrototype() {
    val context = LocalContext.current
    var switchAt by remember { mutableLongStateOf(readSwitchAt(context)) }

    fun switchIn(minutes: Int) {
        switchAt = System.currentTimeMillis() + minutes * 60_000L
        writeSwitchAt(context, switchAt)
    }

    Button(onClick = { openWallpaperPreview(context) }) { Text(stringResource(R.string.prototype_set_wallpaper)) }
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

private fun openWallpaperPreview(context: Context) {
    context.startActivity(
        Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
            ComponentName(context, DayNightWallpaperService::class.java),
        ),
    )
}
