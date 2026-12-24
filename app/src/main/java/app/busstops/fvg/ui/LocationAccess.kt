package app.busstops.fvg.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

class LocationAccess(
    val granted: Boolean,
    /** Mostra la richiesta di sistema. */
    val ask: () -> Unit,
    /** Per i pulsanti: se il sistema non mostra più la richiesta apre le impostazioni dell'app. */
    val askOrOpenSettings: () -> Unit,
)

private val LOCATION_PERMISSIONS =
    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

/** Permesso di posizione. [onGranted] viene chiamata quando arriva, anche dalle impostazioni di sistema. */
@Composable
fun rememberLocationAccess(onGranted: () -> Unit = {}): LocationAccess {
    val context = LocalContext.current
    fun check() = LOCATION_PERMISSIONS.any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    var granted by remember { mutableStateOf(check()) }
    var askedAt by remember { mutableLongStateOf(0L) }
    fun update() {
        val now = check()
        if (now && !granted) onGranted()
        granted = now
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        update()
        // Dopo due rifiuti Android risponde subito "no" senza mostrare nulla.
        if (!granted && askedAt > 0 && SystemClock.elapsedRealtime() - askedAt < 300) openAppSettings(context)
        askedAt = 0
    }
    LifecycleResumeEffect(Unit) {
        update()
        onPauseOrDispose { }
    }
    return LocationAccess(
        granted,
        ask = { launcher.launch(LOCATION_PERMISSIONS) },
        askOrOpenSettings = {
            askedAt = SystemClock.elapsedRealtime()
            launcher.launch(LOCATION_PERMISSIONS)
        },
    )
}

fun openAppSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
    )
}
