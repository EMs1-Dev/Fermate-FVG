package app.busstops.fvg.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.busstops.fvg.AppViewModel
import app.busstops.fvg.BuildConfig
import app.busstops.fvg.R
import app.busstops.fvg.ScanActivity
import app.busstops.fvg.UpdateState
import app.busstops.fvg.data.NearbyStop
import app.busstops.fvg.data.Stop
import app.busstops.fvg.data.StopLink
import app.busstops.fvg.data.currentLocation
import com.google.zxing.client.android.Intents
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/** Spazio in fondo alle liste per non finire sotto la toolbar flottante. */
@Composable
fun listBottomPadding(): PaddingValues {
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return PaddingValues(bottom = nav + 96.dp)
}

@Composable
private fun StopList(
    stops: List<Stop>,
    favorites: List<String>,
    vm: AppViewModel,
    onOpen: (Stop) -> Unit,
    selectedCode: String?,
    distances: Map<String, Double> = emptyMap(),
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = listBottomPadding()) {
        items(stops, key = { it.code }) { s ->
            StopRow(
                stop = s,
                isFavorite = s.code in favorites,
                onClick = { onOpen(s) },
                onToggleFavorite = { vm.toggleFavorite(s.code) },
                distanceMeters = distances[s.code],
                selected = s.code == selectedCode,
            )
        }
    }
}

// ---------------- Preferiti ----------------

@Composable
fun FavoritesScreen(vm: AppViewModel, onOpen: (Stop) -> Unit, selectedCode: String? = null) {
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val stops by vm.stops.collectAsStateWithLifecycle()
    val loaded by vm.loaded.collectAsStateWithLifecycle()
    val favStops = remember(favorites, stops) { favorites.mapNotNull { vm.stopByCode(it) } }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            "Preferiti",
            when (favStops.size) {
                0 -> null
                1 -> "1 fermata salvata"
                else -> "${favStops.size} fermate salvate"
            },
        )
        if (favStops.isEmpty()) {
            // Se ci sono preferiti ma l'elenco è ancora in lettura non mostrare "Nessuna fermata".
            if (loaded || favorites.isEmpty()) EmptyState(
                Icons.Filled.FavoriteBorder,
                "Nessuna fermata salvata",
                "Tocca il cuore accanto a una fermata in Vicine o Cerca per trovarla qui.",
            )
        } else {
            StopList(favStops, favorites, vm, onOpen, selectedCode)
        }
    }
}

// ---------------- Vicine ----------------

@Composable
fun NearbyScreen(vm: AppViewModel, onOpen: (Stop) -> Unit, selectedCode: String? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val loaded by vm.loaded.collectAsStateWithLifecycle()
    val stops by vm.stops.collectAsStateWithLifecycle()

    fun hasPermission() = listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        .any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

    var granted by remember { mutableStateOf(hasPermission()) }
    var locating by remember { mutableStateOf(false) }
    var noLocation by remember { mutableStateOf(false) }
    var position by rememberSaveable { mutableStateOf<Pair<Double, Double>?>(null) }
    var askedOnce by rememberSaveable { mutableStateOf(false) }

    fun locate() {
        if (locating) return
        locating = true
        noLocation = false
        scope.launch {
            val loc = currentLocation(context)
            if (loc != null) position = loc.latitude to loc.longitude else noLocation = true
            locating = false
        }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = hasPermission()
        if (granted) locate()
    }

    LaunchedEffect(Unit) {
        if (granted) locate()
        else if (!askedOnce) {
            askedOnce = true
            launcher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            )
        }
    }

    // Il permesso può arrivare dalle impostazioni di sistema mentre l'app è in background.
    LifecycleResumeEffect(Unit) {
        if (!granted && hasPermission()) {
            granted = true
            locate()
        }
        onPauseOrDispose { }
    }

    val nearby: List<NearbyStop> = remember(position, stops) {
        position?.let { (la, lo) -> vm.nearby(la, lo) } ?: emptyList()
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Vicine", if (nearby.isNotEmpty()) "Le fermate più vicine a te" else null) {
            if (granted) {
                IconButton(onClick = { locate() }, enabled = !locating) {
                    Icon(Icons.Filled.Refresh, "Aggiorna posizione")
                }
            }
        }
        when {
            !granted -> EmptyState(
                Icons.Filled.LocationOn,
                "Serve la posizione",
                "Consenti l'accesso alla posizione per vedere le fermate più vicine.",
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        launcher.launch(
                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                        )
                    }) { Text("Consenti") }
                    TextButton(onClick = { openAppSettings(context) }) { Text("Impostazioni") }
                }
            }
            (locating && nearby.isEmpty()) || !loaded -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.size(12.dp))
                    Text("Cerco la tua posizione…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            nearby.isEmpty() -> EmptyState(
                Icons.Filled.LocationOn,
                if (noLocation) "Posizione non disponibile" else "Nessuna posizione",
                "Attiva il GPS / la localizzazione e riprova.",
            ) {
                FilledTonalButton(onClick = { locate() }) { Text("Riprova") }
            }
            else -> StopList(
                nearby.map { it.stop }, favorites, vm, onOpen, selectedCode,
                distances = nearby.associate { it.stop.code to it.distanceMeters },
            )
        }
    }
}

// ---------------- Cerca ----------------

@Composable
fun SearchScreen(vm: AppViewModel, onOpen: (Stop) -> Unit, onOpenCode: (String) -> Unit, selectedCode: String? = null) {
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val stops by vm.stops.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val results = remember(query, stops) { vm.search(query) }
    var scanError by rememberSaveable { mutableStateOf<ScanError?>(null) }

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
        ScreenHeader("Cerca")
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
        when {
            query.isBlank() -> EmptyState(
                Icons.Filled.Search,
                "Cerca una fermata",
                "Scrivi il nome (es. \"piazza Oberdan\") o il codice (es. 01001), oppure scansiona il QR sul foglio degli orari. ${stops.size} fermate disponibili.",
            )
            results.isEmpty() -> EmptyState(Icons.Filled.Search, "Nessun risultato", "Prova con un altro nome o codice.")
            // Una ricerca nuova riparte dall'inizio della lista.
            else -> key(query) { StopList(results, favorites, vm, onOpen, selectedCode) }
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

private fun openAppSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
    )
}

// ---------------- Impostazioni ----------------

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val update by vm.update.collectAsStateWithLifecycle()
    val stops by vm.stops.collectAsStateWithLifecycle()
    val uri = LocalUriHandler.current
    val fmt = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
    fun when_(ms: Long) = if (ms == 0L) "mai" else fmt.format(Date(ms))

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Impostazioni")
        Column(
            Modifier
                .fillMaxHeight()
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(listBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsCard("Schermata iniziale") {
                val start by vm.startTab.collectAsStateWithLifecycle()
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    Tab.startChoices.forEachIndexed { i, tab ->
                        SegmentedButton(
                            selected = tab == (start ?: Tab.startChoices.first()),
                            onClick = { vm.setStartTab(tab) },
                            shape = SegmentedButtonDefaults.itemShape(i, Tab.startChoices.size),
                        ) { Text(tab.label) }
                    }
                }
                Text(
                    "Si apre all'avvio dell'app ed è la prima nella barra in basso.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SettingsCard("Dati delle fermate") {
                InfoLine("Fermate caricate", "${stops.size}")
                InfoLine("Ultimo controllo", when_(s.lastCheckMillis))
                InfoLine("Ultimo aggiornamento", when_(s.lastUpdateMillis))
                Spacer(Modifier.size(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(
                        onClick = { vm.checkForUpdates() },
                        enabled = update != UpdateState.Checking,
                    ) { Text("Controlla ora") }
                    Spacer(Modifier.size(12.dp))
                    when (val u = update) {
                        UpdateState.Checking -> CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        is UpdateState.Done -> Text(u.message, style = MaterialTheme.typography.bodySmall)
                        is UpdateState.Failed -> Text(
                            "Errore: ${u.message}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        UpdateState.Idle -> Unit
                    }
                }
            }

            SettingsCard("Aggiornamento automatico") {
                SwitchLine(
                    "Controlla una volta al giorno",
                    "Alla prima apertura del giorno verifica se fermate e linee sono cambiate (ETag) e scarica solo se ci sono novità.",
                    s.autoUpdate, vm::setAutoUpdate,
                )
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                SwitchLine(
                    "Solo con Wi-Fi",
                    "Quando cambia, il pacchetto GTFS pesa circa 35 MB.",
                    s.wifiOnly, vm::setWifiOnly,
                )
            }

            SettingsCard("Contatto (facoltativo)") {
                Text(
                    "Il server BusOne chiede ai client di identificarsi. Se vuoi, aggiungi un tuo contatto all'header X-BusOne-Client.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                var contact by rememberSaveable { mutableStateOf(s.contact) }
                OutlinedTextField(
                    value = contact,
                    onValueChange = { contact = it; vm.setContact(it) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("es. nome@email.it") },
                    singleLine = true,
                )
            }

            SettingsCard("Informazioni") {
                Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painterResource(R.drawable.app_icon),
                        contentDescription = null,
                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)),
                    )
                    Spacer(Modifier.size(16.dp))
                    Column {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Versione ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    "App non ufficiale per uso personale. Orari in tempo reale da realtime.tplfvg.it. " +
                        "Fermate e linee: BusOne (https://busone.app) e fonti originali TPL FVG, NAP/CCISS, © OpenStreetMap contributors (ODbL 1.0).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row {
                    TextButton(onClick = vm::openWhatsNew) { Text("Novità") }
                    TextButton(onClick = { uri.openUri("https://tplfvg.it") }) { Text("tplfvg.it") }
                    TextButton(onClick = { uri.openUri("https://proxy.busone.app/#data-terms") }) { Text("Termini dati") }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value)
    }
}

@Composable
private fun SwitchLine(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
