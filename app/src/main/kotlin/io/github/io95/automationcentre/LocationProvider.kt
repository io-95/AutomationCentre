package io.github.io95.automationcentre

import android.Manifest
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.annotation.RequiresPermission
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import java.time.Duration
import kotlin.coroutines.resume
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.suspendCancellableCoroutine

class LocationProvider(private val context: Context) {
    private val manager = context.getSystemService(LocationManager::class.java)

    /** The switch for the whole device, it turns off Wi-Fi, cell and satellite location alike. */
    val isEnabled get() = LocationManagerCompat.isLocationEnabled(manager)

    /**
     * Asks for the approximate location once, for at most about 30 seconds. Wi-Fi and cell towers need a data
     * connection, satellites need a view of the sky, so all are asked and the first answer counts.
     * Null if location is switched off or nothing is found.
     */
    @RequiresPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
    suspend fun current(): Location? {
        val providers = listOfNotNull(
            "fused", // since Android 12, older versions report it as not enabled
            LocationManager.NETWORK_PROVIDER,
            // Older versions refuse satellites to apps with the approximate permission only
            LocationManager.GPS_PROVIDER.takeIf { Build.VERSION.SDK_INT >= Build.VERSION_CODES.S },
        ).filter(manager::isProviderEnabled)
        return providers.map { flow { emit(request(it)) } }.merge().filterNotNull().firstOrNull()
            ?: providers.mapNotNull(manager::getLastKnownLocation).maxByOrNull { it.time }?.takeIf(::isRecent)
    }

    private fun isRecent(location: Location) =
        System.currentTimeMillis() - location.time < Duration.ofDays(1).toMillis()

    @RequiresPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
    private suspend fun request(provider: String): Location? = suspendCancellableCoroutine { continuation ->
        val signal = CancellationSignal()
        continuation.invokeOnCancellation { signal.cancel() }
        LocationManagerCompat.getCurrentLocation(
            manager,
            provider,
            signal,
            ContextCompat.getMainExecutor(context),
        ) { continuation.resume(it) }
    }
}
