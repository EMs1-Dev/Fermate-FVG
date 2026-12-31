package app.busstops.fvg.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.busstops.fvg.AppViewModel
import app.busstops.fvg.BuildConfig
import app.busstops.fvg.R
import app.busstops.fvg.UpdateState
import app.busstops.fvg.data.FavoriteStyle
import app.busstops.fvg.data.LatLon
import app.busstops.fvg.data.Stop
import app.busstops.fvg.widget.StopWidgets
import java.text.DateFormat
import java.util.Date
import sh.calvin.reorderable.ReorderableColumn

/** Spazio in fondo alle liste per non finire sotto la toolbar flottante. */
@Composable
fun listBottomPadding(): PaddingValues {
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return PaddingValues(bottom = nav + 96.dp)
}

/** Elenco di fermate, con la distanza se si conosce la posizione [from]. */
@Composable
fun StopList(
    stops: List<Stop>,
    favorites: List<String>,
    vm: AppViewModel,
    onOpen: (Stop) -> Unit,
    onShowOnMap: (Stop) -> Unit,
    selectedCode: String?,
    from: LatLon? = null,
    styles: Map<String, FavoriteStyle> = emptyMap(),
    state: LazyListState = rememberLazyListState(),
) {
    LazyColumn(Modifier.fillMaxSize(), state = state, contentPadding = listBottomPadding()) {
        items(stops, key = { it.code }) { s ->
            StopRow(
                stop = s,
                isFavorite = s.code in favorites,
                onClick = { onOpen(s) },
                onToggleFavorite = { vm.toggleFavorite(s.code) },
                distanceMeters = from?.let(s::distanceFrom),
                style = styles[s.code] ?: FavoriteStyle(),
                selected = s.code == selectedCode,
                onShowOnMap = { onShowOnMap(s) },
            )
        }
    }
}

// ---------------- Vicine ----------------

@Composable
fun NearbyScreen(vm: AppViewModel, onOpen: (Stop) -> Unit, onShowOnMap: (Stop) -> Unit, selectedCode: String? = null) {
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val loaded by vm.loaded.collectAsStateWithLifecycle()
    val stops by vm.stops.collectAsStateWithLifecycle()
    val location by vm.location.collectAsStateWithLifecycle()
    var askedOnce by rememberSaveable { mutableStateOf(false) }
    val access = rememberLocationAccess(onGranted = vm::locate)

    LaunchedEffect(Unit) {
        if (access.granted) vm.locate()
        else if (!askedOnce) {
            askedOnce = true
            access.ask()
        }
    }

    val position = location.position.takeIf { access.granted }
    // Con il pulsante si vede la stessa animazione del trascinamento; la lettura all'apertura della scheda resta discreta.
    var asked by remember { mutableStateOf(false) }
    LaunchedEffect(location.locating) { if (!location.locating) asked = false }

    val nearby = remember(position, stops) { position?.let(vm::nearby).orEmpty() }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            "Vicine",
            when {
                nearby.isEmpty() -> null
                location.failed -> "Posizione non aggiornata: riprova"
                else -> "Le fermate più vicine a te"
            },
        ) {
            if (access.granted) {
                IconButton(onClick = { asked = true; vm.locate() }, enabled = !location.locating) {
                    Icon(Icons.Filled.Refresh, "Aggiorna posizione")
                }
            }
        }
        when {
            !access.granted -> EmptyState(
                Icons.Filled.LocationOn,
                "Serve la posizione",
                "Consenti l'accesso alla posizione per vedere le fermate più vicine.",
            ) {
                Button(onClick = access.askOrOpenSettings) { Text("Consenti") }
            }
            (location.locating && nearby.isEmpty()) || !loaded -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    BusLoading("Carico le fermate vicine")
                    Text("Cerco la tua posizione…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            nearby.isEmpty() -> EmptyState(
                Icons.Filled.LocationOn,
                "Posizione non disponibile",
                "Attiva il GPS / la localizzazione e riprova.",
            ) {
                FilledTonalButton(onClick = vm::locate) { Text("Riprova") }
            }
            else -> {
                val list = rememberLazyListState()
                // Se si è in cima, dopo un aggiornamento si resta sulla fermata più vicina.
                DisposableEffect(nearby) {
                    if (list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset == 0) list.requestScrollToItem(0)
                    onDispose { }
                }
                PullToRefresh(
                    remember(list) { PullSource.ListTop(list) },
                    busy = location.locating,
                    label = "Aggiorno le fermate vicine",
                    onRefresh = vm::locate,
                    show = asked && location.locating,
                ) {
                    StopList(nearby, favorites, vm, onOpen, onShowOnMap, selectedCode, from = position, state = list)
                }
            }
        }
    }
}

// ---------------- Impostazioni ----------------

@OptIn(ExperimentalLayoutApi::class)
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
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tab.startChoices.forEach { tab ->
                        FilterChip(
                            selected = tab == (start ?: Tab.startChoices.first()),
                            onClick = { vm.setStartTab(tab) },
                            label = { Text(tab.label) },
                        )
                    }
                }
                Text(
                    "Si apre all'avvio dell'app ed è la prima nella barra in basso.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SettingsCard("Ordine della barra") {
                val start by vm.startTab.collectAsStateWithLifecycle()
                val order by vm.tabOrder.collectAsStateWithLifecycle()
                TabOrder(Tab.ordered(start ?: Tab.startChoices.first(), order), onChange = vm::setTabOrder)
            }

            SettingsCard("Preferiti") {
                val access = rememberLocationAccess()
                SwitchLine(
                    "Mostra la distanza",
                    "Quanto dista da te ogni fermata salvata, come in Vicine.",
                    s.favoriteDistance, vm::setFavoriteDistance,
                )
                if (s.favoriteDistance && !access.granted) {
                    TextButton(onClick = access.askOrOpenSettings) { Text("Consenti la posizione") }
                }
            }

            WidgetsCard(styles = vm.styles.collectAsStateWithLifecycle().value)

            SettingsCard("Dati delle fermate") {
                InfoLine("Fermate caricate", "${stops.size}")
                InfoLine("Ultimo controllo", when_(s.lastCheckMillis))
                InfoLine("Ultimo aggiornamento", when_(s.lastUpdateMillis))
                Spacer(Modifier.size(4.dp))
                // Se accanto al pulsante non c'è posto, come con il testo ingrandito, l'esito va sotto.
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilledTonalButton(
                        onClick = { vm.checkForUpdates() },
                        enabled = update != UpdateState.Checking,
                    ) { Text("Controlla ora") }
                    val beside = Modifier.align(Alignment.CenterVertically)
                    when (val u = update) {
                        UpdateState.Checking -> BusLoading("Controllo le fermate", beside.width(120.dp).height(40.dp))
                        is UpdateState.Done -> Text(u.message, beside, style = MaterialTheme.typography.bodySmall)
                        is UpdateState.Failed -> Text(
                            "Errore: ${u.message}",
                            beside,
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
                        "Fermate e linee: BusOne (https://busone.app) e fonti originali TPL FVG, NAP/CCISS, © OpenStreetMap contributors (ODbL 1.0). Mappa: © OpenStreetMap contributors.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Software libero con licenza GNU GPL 3.0, senza alcuna garanzia. I loghi dei gestori sono marchi dei rispettivi titolari.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow {
                    TextButton(onClick = vm::openWhatsNew) { Text("Novità") }
                    TextButton(onClick = { uri.openUri(REPOSITORY) }) { Text("Codice e licenza") }
                    TextButton(onClick = { uri.openUri("$REPOSITORY/issues") }) { Text("Segnala un bug") }
                    TextButton(onClick = { uri.openUri("https://tplfvg.it") }) { Text("tplfvg.it") }
                    TextButton(onClick = { uri.openUri("https://proxy.busone.app/#data-terms") }) { Text("Termini dati") }
                }
            }
        }
    }
}

private const val REPOSITORY = "https://github.com/EMs1-Dev/Fermate-FVG"

/** I widget sulla schermata Home, da modificare anche dove tenendoli premuti non compaiono le impostazioni. */
@Composable
private fun WidgetsCard(styles: Map<String, FavoriteStyle>) {
    val context = LocalContext.current
    var ids by remember { mutableStateOf(emptyList<Int>()) }
    LifecycleResumeEffect(Unit) {
        // Quelli senza fermate possono essere rimasti a metà: alcune schermate Home non li eliminano.
        ids = StopWidgets.ids(context).filter { StopWidgets.stops(context, it).isNotEmpty() }
        onPauseOrDispose { }
    }
    if (ids.isEmpty()) return
    SettingsCard("Widget") {
        Text(
            "Tocca un widget per cambiarne le fermate. Puoi farlo anche dalla schermata Home, tenendolo premuto.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ids.forEach { id ->
            val stops = StopWidgets.stops(context, id).joinToString(", ") { styles[it.code]?.name ?: it.name }
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClickLabel = "Modifica") { context.startActivity(StopWidgets.settingsIntent(context, id)) }
                    .padding(vertical = 8.dp),
            ) {
                Text(stops, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    if (StopWidgets.isIconsOnly(context, id)) "Solo icone" else "Icona e nome",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Le schede nell'ordine della barra: si spostano tutte tranne la prima e l'ultima. */
@Composable
private fun TabOrder(tabs: List<Tab>, onChange: (List<Tab>) -> Unit) {
    val movable = tabs.subList(1, tabs.lastIndex)
    fun move(from: Int, to: Int): Boolean {
        if (to !in movable.indices) return false
        onChange(tabs.take(1) + movable.moved(from, to))
        return true
    }

    Text(
        "Trascina per spostare. La schermata iniziale resta la prima, le Impostazioni l'ultima.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Column {
        TabOrderRow(tabs.first()) { FixedTabIcon() }
        ReorderableColumn(movable, onSettle = { from, to -> move(from, to) }) { i, tab, dragging ->
            key(tab) {
                TabOrderRow(
                    tab,
                    Modifier.semantics {
                        customActions = listOf(
                            CustomAccessibilityAction("Sposta su") { move(i, i - 1) },
                            CustomAccessibilityAction("Sposta giù") { move(i, i + 1) },
                        )
                    },
                    dragging,
                ) {
                    IconButton(onClick = {}, Modifier.draggableHandle()) {
                        Icon(Icons.Filled.DragHandle, "Trascina per spostare ${tab.label}")
                    }
                }
            }
        }
        TabOrderRow(tabs.last()) { FixedTabIcon() }
    }
}

@Composable
private fun FixedTabIcon() {
    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
        Icon(Icons.Filled.Lock, "Posizione fissa", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.outline)
    }
}

@Composable
private fun TabOrderRow(tab: Tab, modifier: Modifier = Modifier, dragging: Boolean = false, trailing: @Composable () -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (dragging) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer)
            .padding(start = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(tab.icon, null, tint = MaterialTheme.colorScheme.primary)
        Text(tab.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        trailing()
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
