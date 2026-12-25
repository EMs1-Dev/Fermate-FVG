package app.busstops.fvg.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.busstops.fvg.AppViewModel
import app.busstops.fvg.data.FavoriteStyle
import app.busstops.fvg.data.Stop
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun FavoritesScreen(vm: AppViewModel, onOpen: (Stop) -> Unit, onShowOnMap: (Stop) -> Unit, selectedCode: String? = null) {
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val styles by vm.styles.collectAsStateWithLifecycle()
    val stops by vm.stops.collectAsStateWithLifecycle()
    val loaded by vm.loaded.collectAsStateWithLifecycle()
    val favStops = remember(favorites, stops) { favorites.mapNotNull { vm.stopByCode(it) } }
    var editing by rememberSaveable { mutableStateOf(false) }

    val showDistance = vm.settings.collectAsStateWithLifecycle().value.favoriteDistance
    val location by vm.location.collectAsStateWithLifecycle()
    val access = rememberLocationAccess()
    val measure = showDistance && access.granted && favStops.isNotEmpty()
    LifecycleResumeEffect(measure) {
        if (measure) vm.refreshLocation()
        onPauseOrDispose { }
    }

    val customizing = editing && favStops.isNotEmpty()
    val back = rememberBackPreview(customizing) { editing = false }
    val list = rememberLazyListState()

    Box(Modifier.fillMaxSize()) {
        // Durante il gesto indietro l'elenco si intravede sotto la personalizzazione.
        if (!customizing || back.active) Column(Modifier.fillMaxSize()) {
            ScreenHeader(
                "Preferiti",
                when (favStops.size) {
                    0 -> null
                    1 -> "1 fermata salvata"
                    else -> "${favStops.size} fermate salvate"
                },
            ) {
                if (favStops.isNotEmpty()) {
                    IconButton(onClick = { editing = true }) { Icon(Icons.Filled.Edit, "Personalizza i preferiti") }
                }
            }
            if (favStops.isEmpty()) {
                // Se ci sono preferiti ma l'elenco è ancora in lettura non mostrare "Nessuna fermata".
                if (loaded || favorites.isEmpty()) EmptyState(
                    Icons.Filled.FavoriteBorder,
                    "Nessuna fermata salvata",
                    "Tocca il cuore accanto a una fermata in Vicine o Cerca per trovarla qui.",
                )
            } else {
                if (showDistance && !access.granted) {
                    DistanceHint(onAllow = access.askOrOpenSettings, onHide = { vm.setFavoriteDistance(false) })
                }
                StopList(
                    favStops, favorites, vm, onOpen, onShowOnMap, selectedCode,
                    from = location.position.takeIf { measure },
                    styles = styles,
                    state = list,
                )
            }
        }
        if (customizing) {
            Box(Modifier.backPreview(back)) { EditFavorites(vm, favStops, styles, onDone = { editing = false }) }
        }
    }
}

@Composable
private fun DistanceHint(onAllow: () -> Unit, onHide: () -> Unit) {
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp)) {
            Text("Consenti la posizione per vedere quanto distano le tue fermate.", style = MaterialTheme.typography.bodyMedium)
            Row(Modifier.align(Alignment.End)) {
                TextButton(onClick = onHide) { Text("Non mi serve") }
                TextButton(onClick = onAllow) { Text("Consenti") }
            }
        }
    }
}

// ---------------- Personalizzazione ----------------

@Composable
private fun EditFavorites(vm: AppViewModel, saved: List<Stop>, styles: Map<String, FavoriteStyle>, onDone: () -> Unit) {
    // Copia locale per il trascinamento: l'ordine si salva quando si lascia la fermata.
    var stops by remember(saved) { mutableStateOf(saved) }
    var editCode by rememberSaveable { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val reorder = rememberReorderableLazyListState(listState) { from, to -> stops = stops.moved(from.index, to.index) }

    // I preferiti non più presenti nell'elenco delle fermate restano salvati, in fondo.
    fun save() {
        val codes = stops.map { it.code }
        vm.setFavorites(codes + vm.favorites.value.filter { it !in codes })
    }
    fun moveBy(stop: Stop, step: Int): Boolean {
        val i = stops.indexOf(stop)
        if (i + step !in stops.indices) return false
        stops = stops.moved(i, i + step)
        save()
        return true
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Personalizza", "Tocca per cambiare nome e icona, trascina per spostare") {
            Button(onClick = onDone, Modifier.padding(end = 8.dp)) { Text("Fine") }
        }
        LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = listBottomPadding()) {
            items(stops, key = { it.code }) { stop ->
                ReorderableItem(reorder, key = stop.code) { dragging ->
                    val style = styles[stop.code] ?: FavoriteStyle()
                    ListItem(
                        modifier = Modifier
                            .clickable(onClickLabel = "Personalizza") { editCode = stop.code }
                            .semantics {
                                customActions = listOf(
                                    CustomAccessibilityAction("Sposta su") { moveBy(stop, -1) },
                                    CustomAccessibilityAction("Sposta giù") { moveBy(stop, 1) },
                                )
                            },
                        colors = ListItemDefaults.colors(
                            containerColor = if (dragging) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.background,
                        ),
                        leadingContent = { StopIconBox(style.iconFor(stop)) },
                        overlineContent = { CodeAndLines(stop) },
                        headlineContent = { Text(style.name ?: stop.name, maxLines = 3, overflow = TextOverflow.Ellipsis) },
                        trailingContent = {
                            IconButton(onClick = {}, Modifier.draggableHandle(onDragStopped = { save() })) {
                                Icon(Icons.Filled.DragHandle, "Trascina per spostare")
                            }
                        },
                    )
                }
            }
        }
    }

    stops.find { it.code == editCode }?.let { stop ->
        EditStopDialog(
            stop,
            styles[stop.code] ?: FavoriteStyle(),
            onSave = {
                vm.setFavoriteStyle(stop.code, it)
                editCode = null
            },
            onClose = { editCode = null },
        )
    }
}

private fun <T> List<T>.moved(from: Int, to: Int): List<T> = toMutableList().apply { add(to, removeAt(from)) }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditStopDialog(stop: Stop, style: FavoriteStyle, onSave: (FavoriteStyle) -> Unit, onClose: () -> Unit) {
    var name by rememberSaveable(stop.code) { mutableStateOf(style.name ?: stop.name) }
    var icon by rememberSaveable(stop.code) { mutableStateOf(style.icon) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Fermata ${stop.code}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Nome") },
                    supportingText = { Text("Originale: ${stop.name}") },
                    singleLine = true,
                )
                FlowRow(
                    Modifier.align(Alignment.CenterHorizontally),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val current = StopIcon.of(icon)?.icon ?: stop.mode.icon
                    StopIcon.entries.forEach { choice ->
                        val selected = choice.icon == current
                        Box(
                            Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.primaryContainer,
                                )
                                .selectable(selected, role = Role.RadioButton) { icon = choice.name },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                choice.icon,
                                choice.label,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
                TextButton(onClick = { name = stop.name; icon = null }) { Text("Ripristina nome e icona originali") }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(FavoriteStyle(name.trim().takeIf { it.isNotEmpty() && it != stop.name }, icon))
            }) { Text("Salva") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Annulla") } },
    )
}
