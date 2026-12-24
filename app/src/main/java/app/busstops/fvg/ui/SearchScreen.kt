package app.busstops.fvg.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.busstops.fvg.AppViewModel
import app.busstops.fvg.R
import app.busstops.fvg.ScanActivity
import app.busstops.fvg.data.Stop
import app.busstops.fvg.data.StopFilter
import app.busstops.fvg.data.StopLink
import com.google.zxing.client.android.Intents
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

@Composable
fun SearchScreen(vm: AppViewModel, onOpen: (Stop) -> Unit, onOpenCode: (String) -> Unit, selectedCode: String? = null) {
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val stops by vm.stops.collectAsStateWithLifecycle()
    val lines by vm.lines.collectAsStateWithLifecycle()
    val location by vm.location.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable(stateSaver = StopFilterSaver) { mutableStateOf(StopFilter()) }
    var showMap by rememberSaveable { mutableStateOf(false) }
    val views = rememberSaveableStateHolder() // conserva l'inquadratura della mappa mentre si guarda l'elenco
    var scanError by rememberSaveable { mutableStateOf<ScanError?>(null) }

    val access = rememberLocationAccess(onGranted = vm::locate)
    LifecycleResumeEffect(access.granted) {
        if (access.granted) vm.refreshLocation()
        onPauseOrDispose { }
    }
    val position = location.position.takeIf { access.granted }
    val searching = query.isNotBlank() || !filter.isEmpty
    val results = remember(query, filter, stops, position) { vm.search(query, filter, position) }

    val scanner = rememberLauncherForActivityResult(ScanContract()) { result ->
        val text = result.contents
        if (text != null) {
            val code = StopLink.parse(text)
            if (code != null) onOpenCode(code) else scanError = ScanError.InvalidCode
        } else if (result.originalIntent?.hasExtra(Intents.Scan.MISSING_CAMERA_PERMISSION) == true) {
            scanError = ScanError.NoCamera
        }
    }
    fun scan() {
        scanError = null
        scanner.launch(
            ScanOptions()
                .setCaptureActivity(ScanActivity::class.java)
                .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                .setPrompt("Inquadra il QR sul foglio degli orari")
                .setBeepEnabled(false)
                .setOrientationLocked(false), // l'orientamento è fissato nel manifest
        )
    }
    scanError?.let { ScanErrorDialog(it, onRetry = ::scan, onClose = { scanError = null }) }

    Column(Modifier.fillMaxSize().imePadding()) {
        ScreenHeader("Cerca") {
            FilledTonalButton(onClick = { showMap = !showMap }, Modifier.padding(end = 8.dp)) {
                Icon(if (showMap) Icons.AutoMirrored.Filled.List else Icons.Filled.Map, null, Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(if (showMap) "Elenco" else "Mappa")
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            placeholder = { Text("Nome della fermata o codice") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            trailingIcon = {
                Row {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Clear, "Cancella") }
                    }
                    IconButton(onClick = ::scan) {
                        Icon(painterResource(R.drawable.ic_qr_scan), "Scansiona il QR della fermata")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        )
        FilterBar(filter, lines, onChange = { filter = it })
        if (searching) {
            Text(
                when (results.size) {
                    0 -> "Nessuna fermata trovata"
                    1 -> "1 fermata"
                    else -> "${results.size} fermate"
                },
                Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        when {
            showMap -> views.SaveableStateProvider("map") {
                StopsMap(
                    stops = results,
                    // Cambiando ricerca la mappa inquadra i risultati.
                    frame = if (searching) query.trim() to filter else null,
                    position = position,
                    onLocate = if (access.granted) vm::locate else access.askOrOpenSettings,
                ) { stop ->
                    StopRow(
                        stop = stop,
                        isFavorite = stop.code in favorites,
                        onClick = { onOpen(stop) },
                        onToggleFavorite = { vm.toggleFavorite(stop.code) },
                        distanceMeters = position?.let(stop::distanceFrom),
                    )
                }
            }
            !searching -> EmptyState(
                Icons.Filled.Search,
                "Cerca una fermata",
                "Scrivi il nome (es. \"piazza Oberdan\") o il codice (es. 01001), scegli un filtro, apri la mappa oppure " +
                    "scansiona il QR sul foglio degli orari. ${stops.size} fermate disponibili.",
            )
            results.isEmpty() -> EmptyState(Icons.Filled.Search, "Nessun risultato", "Prova con un altro nome, codice o filtro.")
            // Una ricerca nuova riparte dall'inizio della lista.
            else -> key(query, filter) { StopList(results, favorites, vm, onOpen, selectedCode, from = position) }
        }
    }
}

private enum class ScanError(val title: String, val message: String) {
    InvalidCode(
        "Codice QR non valido",
        "Questo codice non corrisponde a una fermata TPL FVG. Inquadra il QR stampato sul foglio degli orari.",
    ),
    NoCamera(
        "Fotocamera non disponibile",
        "Per scansionare il QR consenti l'uso della fotocamera a Fermate FVG.",
    ),
}

@Composable
private fun ScanErrorDialog(error: ScanError, onRetry: () -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(error.title) },
        text = { Text(error.message) },
        confirmButton = {
            if (error == ScanError.NoCamera) {
                TextButton(onClick = { onClose(); openAppSettings(context) }) { Text("Impostazioni") }
            } else {
                TextButton(onClick = onRetry) { Text("Riprova") }
            }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Chiudi") } },
    )
}
