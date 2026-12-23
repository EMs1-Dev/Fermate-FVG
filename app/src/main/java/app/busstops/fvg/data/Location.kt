package app.busstops.fvg.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** Restituisce la posizione attuale (o l'ultima nota se il GPS non risponde). */
@SuppressLint("MissingPermission")
suspend fun currentLocation(context: Context): Location? {
    val lm = context.getSystemService(LocationManager::class.java) ?: return null
    if (!LocationManagerCompat.isLocationEnabled(lm)) return null

    val enabled = lm.getProviders(true)
    val provider = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && LocationManager.FUSED_PROVIDER in enabled ->
            LocationManager.FUSED_PROVIDER
        LocationManager.GPS_PROVIDER in enabled -> LocationManager.GPS_PROVIDER
        LocationManager.NETWORK_PROVIDER in enabled -> LocationManager.NETWORK_PROVIDER
        else -> enabled.firstOrNull() ?: return null
    }

    val lastKnown = enabled.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
        .maxByOrNull { it.time }

    val fresh = withTimeoutOrNull(20_000) {
        suspendCancellableCoroutine<Location?> { cont ->
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            LocationManagerCompat.getCurrentLocation(
                lm, provider, signal, ContextCompat.getMainExecutor(context),
            ) { loc -> if (cont.isActive) cont.resume(loc) }
        }
    }
    return fresh ?: lastKnown
}
