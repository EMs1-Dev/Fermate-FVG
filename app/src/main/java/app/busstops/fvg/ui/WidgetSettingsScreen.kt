package app.busstops.fvg.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.busstops.fvg.AppViewModel
import app.busstops.fvg.data.FavoriteStyle
import app.busstops.fvg.data.Stop
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/** Quali preferiti mostrare in un widget e in che ordine; [saved] sono i codici già scelti. */
@Composable
fun WidgetSettingsScreen(
    vm: AppViewModel,
    saved: List<String>,
    iconsOnly: Boolean,
    onSave: (List<Stop>) -> Unit,
    onClose: () -> Unit,
    onOpenApp: () -> Unit,
) {
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val styles by vm.styles.collectAsStateWithLifecycle()
    val loaded by vm.loaded.collectAsStateWithLifecycle()

    // In alto le fermate già nel widget, poi le altre nell'ordine dei preferiti.
    var order by rememberSaveable { mutableStateOf(saved + (favorites - saved.toSet())) }
    var chosen by rememberSaveable { mutableStateOf(saved.ifEmpty { favorites.takeIf { it.size == 1 }.orEmpty() }) }
    val stops = if (loaded) order.mapNotNull(vm::stopByCode) else emptyList()
    val picked = stops.filter { it.code in chosen }

    val list = rememberLazyListState()
    val reorder = rememberReorderableLazyListState(list) { from, to ->
        // La prima riga è la spiegazione.
        order = stops.map { it.code }.moved(from.index - 1, (to.index - 1).coerceAtLeast(0))
    }
    fun moveBy(i: Int, step: Int): Boolean {
        if (i + step !in stops.indices) return false
        order = stops.map { it.code }.moved(i, i + step)
        return true
    }

    Box(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxWidth().fillMaxHeight()) {
            ScreenHeader("Widget", if (iconsOnly) "Solo icone" else "Icona e nome") {
                Row(Modifier.padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Annulla") }
                    Button(onClick = { onSave(picked) }, enabled = picked.isNotEmpty()) { Text("Salva") }
                }
            }
            when {
                favorites.isEmpty() || (loaded && stops.isEmpty()) -> EmptyState(
                    Icons.Filled.FavoriteBorder,
                    "Nessuna fermata salvata",
                    "Il widget mostra le tue fermate preferite: salvane almeno una nell'app e poi sceglila qui.",
                ) {
                    Button(onClick = onOpenApp) { Text("Apri Fermate FVG") }
                }
                !loaded -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { BusLoading("Carico le fermate") }
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    state = list,
                    contentPadding = PaddingValues(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp),
                ) {
                    item(key = "hint") {
                        Text(
                            "Scegli le fermate e trascinale nell'ordine che preferisci. Se non ci stanno tutte compaiono le prime: " +
                                if (iconsOnly) "ingrandisci il widget per vederne di più."
                                else "ingrandisci il widget per vederne di più, o stringilo per avere solo le icone.",
                            Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(stops, key = { it.code }) { stop ->
                        ReorderableItem(reorder, key = stop.code) { dragging ->
                            val style = styles[stop.code] ?: FavoriteStyle()
                            val checked = stop.code in chosen
                            ListItem(
                                modifier = Modifier
                                    .toggleable(checked, role = Role.Checkbox) {
                                        chosen = if (checked) chosen - stop.code else chosen + stop.code
                                    }
                                    .semantics {
                                        val i = stops.indexOf(stop)
                                        customActions = listOf(
                                            CustomAccessibilityAction("Sposta su") { moveBy(i, -1) },
                                            CustomAccessibilityAction("Sposta giù") { moveBy(i, 1) },
                                        )
                                    },
                                colors = ListItemDefaults.colors(
                                    containerColor = if (dragging) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.background,
                                ),
                                leadingContent = { StopIconBox(style.iconFor(stop)) },
                                overlineContent = { Text(stop.code) },
                                headlineContent = { Text(style.name ?: stop.name, maxLines = 3, overflow = TextOverflow.Ellipsis) },
                                trailingContent = {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(checked, onCheckedChange = null)
                                        IconButton(onClick = {}, Modifier.draggableHandle()) {
                                            Icon(Icons.Filled.DragHandle, "Trascina per spostare")
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
