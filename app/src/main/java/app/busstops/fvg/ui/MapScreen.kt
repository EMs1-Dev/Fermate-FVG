package app.busstops.fvg.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.busstops.fvg.AppViewModel
import app.busstops.fvg.data.Stop
import app.busstops.fvg.data.StopFilter

/**
 * Tutte le fermate sulla mappa, con i filtri. [focus] è il codice della fermata scelta con il pulsante
 * di un elenco: dopo averla mostrata viene chiamato [onFocused].
 */
@Composable
fun MapScreen(vm: AppViewModel, onOpen: (Stop) -> Unit, focus: String?, onFocused: () -> Unit) {
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val stops by vm.stops.collectAsStateWithLifecycle()
    val lines by vm.lines.collectAsStateWithLifecycle()
    val location by vm.location.collectAsStateWithLifecycle()
    var filter by rememberSaveable(stateSaver = StopFilterSaver) { mutableStateOf(StopFilter()) }

    val access = rememberLocationAccess(onGranted = vm::locate)
    LifecycleResumeEffect(access.granted) {
        if (access.granted) vm.refreshLocation()
        onPauseOrDispose { }
    }
    val position = location.position.takeIf { access.granted }
    val results = remember(filter, stops) { vm.search("", filter, null) }
    // Un filtro rimasto attivo non deve nascondere la fermata da mostrare.
    LaunchedEffect(focus, stops) {
        if (focus != null && stops.isNotEmpty() && results.none { it.code == focus }) filter = StopFilter()
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Mappa")
        FilterBar(filter, lines, onChange = { filter = it })
        if (!filter.isEmpty) StopCount(results.size)
        StopsMap(
            stops = results,
            // Cambiando filtro la mappa inquadra i risultati.
            frame = filter.takeUnless { it.isEmpty },
            position = position,
            focus = focus,
            onFocused = onFocused,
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
}
