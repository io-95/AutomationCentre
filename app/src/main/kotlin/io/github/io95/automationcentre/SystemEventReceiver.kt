package io.github.io95.automationcentre

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Asks for a new location after a change of the time zone.
 * The wallpaper needs no event after a restart, Android starts it again and it then calculates the sun times anew.
 */
class SystemEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_TIMEZONE_CHANGED) return
        val app = context.applicationContext as AutomationCentreApp
        val result = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                if (app.settings.asksForLocation(ZoneId.systemDefault()).first()) {
                    ZoneChangeNotification.show(app)
                } else {
                    ZoneChangeNotification.cancel(app)
                }
            } finally {
                result.finish()
            }
        }
    }
}

object ZoneChangeNotification {
    private const val CHANNEL = "zoneChange"
    private const val ID = 1

    @SuppressLint("MissingPermission") // Without it nothing appears, and the app asks when it is opened
    fun show(context: Context) {
        val manager = NotificationManagerCompat.from(context)
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(context.getString(R.string.zone_channel))
                .build(),
        )
        // Same as a tap on the app icon, the question appears on whichever screen is open
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName)
        manager.notify(
            ID,
            NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_globe)
                .setContentTitle(context.getString(R.string.zone_notification_title))
                .setContentText(context.getString(R.string.zone_notification_text))
                .setStyle(NotificationCompat.BigTextStyle())
                .setContentIntent(PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_IMMUTABLE))
                .setAutoCancel(true)
                .build(),
        )
    }

    fun cancel(context: Context) = NotificationManagerCompat.from(context).cancel(ID)
}
