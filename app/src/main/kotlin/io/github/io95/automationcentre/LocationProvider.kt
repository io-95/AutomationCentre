package io.github.io95.automationcentre

import android.Manifest
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.annotation.RequiresPermission
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

class LocationProvider(private val context: Context) {
    /** Asks for the approximate location once. Null if it is switched off or not found within 30 seconds. */
    @RequiresPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
    suspend fun current(): Location? {
        val manager = context.getSystemService(LocationManager::class.java)
        // "fused" exists since Android 12, older versions report it as not enabled
        val provider = listOf("fused", LocationManager.NETWORK_PROVIDER).firstOrNull(manager::isProviderEnabled)
            ?: return null
        return suspendCancellableCoroutine { continuation ->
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
}
