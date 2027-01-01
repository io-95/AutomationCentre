package io.github.io95.automationcentre.ui

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.io95.automationcentre.R
import io.github.io95.automationcentre.SettingsRepository
import io.github.io95.automationcentre.ZoneChangeNotification
import java.time.ZoneId
import kotlinx.coroutines.launch

/** Appears on every screen once the time zone differs from the one the location was set in. */
@Composable
fun ZoneChangeQuestion(settings: SettingsRepository, viewModel: LocationViewModel = locationViewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val zone = rememberZone()
    val asking by remember(zone) { settings.asksForLocation(zone) }.collectAsStateWithLifecycle(initialValue = false)
    val requestLocation = rememberLocationRequest(viewModel)
    val requestNotifications = rememberNotificationRequest()

    var wasAsking by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(asking) {
        if (asking || wasAsking) ZoneChangeNotification.cancel(context)
        // Only now it is clear what the notification is good for. Comes last, Android shows one request at a time.
        if (wasAsking && !asking) requestNotifications()
        wasAsking = asking
    }

    // Stays until there is a new location, because locating can fail. The city dialog takes its place meanwhile.
    if (asking && viewModel.cityDialogText == null) {
        val keep: () -> Unit = { scope.launch { settings.keepLocationIn(zone) } }
        AlertDialog(
            onDismissRequest = keep,
            icon = { Icon(painterResource(R.drawable.ic_globe), contentDescription = null) },
            title = { Text(stringResource(R.string.zone_changed_title)) },
            text = { Text(stringResource(R.string.zone_changed_text)) },
            confirmButton = {
                val locating = viewModel.locating
                TextButton(requestLocation, enabled = !locating) {
                    Text(stringResource(if (locating) R.string.location_locating else R.string.update))
                }
            },
            dismissButton = { TextButton(keep) { Text(stringResource(R.string.later)) } },
        )
    }
}

/** Returns what to call for asking for notifications. Android itself decides whether to show the question again. */
@Composable
fun rememberNotificationRequest(): () -> Unit {
    val permission = rememberLauncherForActivityResult(RequestPermission()) {}
    return {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

/** The time zone of the device, also after a change while the app is open. */
@Composable
private fun rememberZone(): ZoneId {
    val context = LocalContext.current
    var zone by remember { mutableStateOf(ZoneId.systemDefault()) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                zone = ZoneId.systemDefault()
            }
        }
        val changes = IntentFilter(Intent.ACTION_TIMEZONE_CHANGED)
        ContextCompat.registerReceiver(context, receiver, changes, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(receiver) }
    }
    return zone
}
