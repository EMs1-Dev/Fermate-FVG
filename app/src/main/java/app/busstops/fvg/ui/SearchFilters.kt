package app.busstops.fvg.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import app.busstops.fvg.R
import app.busstops.fvg.data.Line
import app.busstops.fvg.data.Mode
import app.busstops.fvg.data.Operator
import app.busstops.fvg.data.StopFilter
import app.busstops.fvg.data.byOperator
import app.busstops.fvg.data.normalize

val StopFilterSaver = listSaver<StopFilter, String>(
    save = { listOf(it.line.orEmpty(), it.operator?.name.orEmpty(), it.urban?.toString().orEmpty(), it.mode?.name.orEmpty()) },
    restore = { (line, operator, urban, mode) ->
        StopFilter(
            line.ifEmpty { null },
            Operator.entries.find { it.name == operator },
            urban.toBooleanStrictOrNull(),
            Mode.entries.find { it.name == mode },
        )
    },
)

private fun Mode.label() = when (this) {
    Mode.Bus -> "Autobus"
    Mode.Tram -> "Tram"
    Mode.Boat -> "Battello"
}

private fun urbanLabel(urban: Boolean) = if (urban) "Urbane" else "Extraurbane"

/** Quante fermate corrispondono a ricerca e filtri. */
@Composable
fun StopCount(count: Int) {
    Text(
        when (count) {
            0 -> "Nessuna fermata trovata"
            1 -> "1 fermata"
            else -> "$count fermate"
        },
        Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Filtri per linea, gestore, tipo e mezzo. */
@Composable
fun FilterBar(filter: StopFilter, lines: List<Line>, onChange: (StopFilter) -> Unit) {
    var pickLine by rememberSaveable { mutableStateOf(false) }
    val line = lines.find { it.id == filter.line }

    // Cambiando un altro filtro la linea scelta resta solo se è ancora compatibile.
    fun change(next: StopFilter) =
        onChange(if (line != null && next.line == line.id && !next.matches(line)) next.copy(line = null) else next)

    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterChip(
            selected = line != null,
            onClick = { pickLine = true },
            label = { Text(line?.let { "Linea ${it.label}" } ?: "Linea") },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null) },
        )
        FilterMenu("Gestore", "Tutti i gestori", Operator.entries, filter.operator, { it.label }, { it.area }) {
            change(filter.copy(operator = it))
        }
        FilterMenu("Tipo", "Urbane ed extraurbane", listOf(true, false), filter.urban, ::urbanLabel) {
            change(filter.copy(urban = it))
        }
        FilterMenu("Mezzo", "Tutti i mezzi", Mode.entries, filter.mode, { it.label() }) {
            change(filter.copy(mode = it))
        }
        if (!filter.isEmpty) TextButton(onClick = { onChange(StopFilter()) }) { Text("Azzera") }
    }

    if (pickLine) {
        LinePicker(
            lines = remember(lines, filter) { lines.filter(filter.copy(line = null)::matches) },
            selected = line,
            onPick = {
                pickLine = false
                onChange(filter.copy(line = it?.id))
            },
            onClose = { pickLine = false },
        )
    }
}

@Composable
private fun <T> FilterMenu(
    title: String,
    all: String,
    options: List<T>,
    selected: T?,
    label: (T) -> String,
    detail: (T) -> String? = { null },
    onSelect: (T?) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = selected != null,
            onClick = { open = true },
            label = { Text(selected?.let(label) ?: title) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null) },
        )
        DropdownMenu(open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(all) }, onClick = { open = false; onSelect(null) })
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(label(option))
                            detail(option)?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    onClick = { open = false; onSelect(option) },
                )
            }
        }
    }
}

/** Scelta della linea: ricerca, "Tutte le linee" e un sottomenu per ogni gestore. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LinePicker(lines: List<Line>, selected: Line?, onPick: (Line?) -> Unit, onClose: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val searching = query.isNotBlank()
    val groups = remember(lines, query) {
        val q = normalize(query.trim())
        val (byLabel, others) = lines.partition { normalize(it.label).startsWith(q) }
        (byLabel + others.filter { normalize(it.name).contains(q) }).byOperator()
    }
    // Si parte con i sottomenu chiusi, tranne quello della linea già scelta o se il gestore è uno solo.
    var open by rememberSaveable {
        mutableStateOf(listOfNotNull(if (groups.size == 1) groups.keys.first().title() else selected?.operator?.title()))
    }

    // Con il telefono in orizzontale un titolo fisso coprirebbe le linee.
    val tall = LocalConfiguration.current.screenHeightDp >= 480

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Scegli una linea") },
        text = {
            // Altezza fissa: aprendo e chiudendo i sottomenu la finestra non cambia dimensione.
            Column(Modifier.heightIn(max = 500.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Numero o percorso") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                )
                LazyColumn(Modifier.weight(1f)) {
                    item(key = "all") {
                        FilledTonalButton(onClick = { onPick(null) }, Modifier.fillMaxWidth()) { Text("Tutte le linee") }
                    }
                    if (groups.isEmpty()) item(key = "none") { Text("Nessuna linea trovata") }
                    groups.forEach { (operator, groupLines) ->
                        val title = operator.title()
                        // Durante la ricerca i risultati sono sempre in vista.
                        val expanded = searching || title in open
                        val header = @Composable {
                            OperatorHeader(
                                title, operator?.logo, groupLines.size, expanded,
                                onToggle = { open = if (title in open) open - title else open + title }.takeIf { !searching },
                            )
                        }
                        if (tall) stickyHeader(key = title) { header() } else item(key = title) { header() }
                        if (expanded) items(groupLines, key = { it.id }) { line ->
                            LineItem(line, line.id == selected?.id, Modifier.animateItem()) { onPick(line) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Chiudi") } },
    )
}

private fun Operator?.title() = this?.label ?: "Altri gestori"

private val Operator.logo: Int
    get() = when (this) {
        Operator.Gorizia -> R.drawable.logo_gorizia
        Operator.Udine -> R.drawable.logo_udine
        Operator.Pordenone -> R.drawable.logo_pordenone
        Operator.Trieste -> R.drawable.logo_trieste
    }

/** Titolo di un sottomenu; resta in vista mentre si scorrono le sue linee. */
@Composable
private fun OperatorHeader(title: String, logo: Int?, count: Int, expanded: Boolean, onToggle: (() -> Unit)?) {
    val arrow by animateFloatAsState(if (expanded) 180f else 0f, label = "arrow")
    Box(Modifier.background(AlertDialogDefaults.containerColor).padding(vertical = 4.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .clickable(enabled = onToggle != null, role = Role.Button) { onToggle?.invoke() }
                .semantics { stateDescription = if (expanded) "Aperto" else "Chiuso" }
                .padding(start = if (logo != null) 10.dp else 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // I loghi hanno lo sfondo bianco anche nel tema scuro, dove il blu non si leggerebbe.
            if (logo != null) Image(painterResource(logo), null, Modifier.size(72.dp, 36.dp).clip(RoundedCornerShape(8.dp)))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(if (count == 1) "1 linea" else "$count linee", style = MaterialTheme.typography.bodySmall)
            }
            if (onToggle != null) Icon(Icons.Filled.ExpandMore, null, Modifier.rotate(arrow))
        }
    }
}

@Composable
private fun LineItem(line: Line, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .selectable(selected, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.widthIn(min = 40.dp), contentAlignment = Alignment.Center) { LineBadge(line.label) }
        Column(Modifier.weight(1f)) {
            Text(line.name, style = MaterialTheme.typography.bodyMedium)
            Text(if (line.urban) "Urbana" else "Extraurbana", style = MaterialTheme.typography.bodySmall)
        }
        // Il tram di Opicina e il battello per Muggia si riconoscono a colpo d'occhio.
        if (line.mode != Mode.Bus) StopIconBox(line.mode.icon, size = 36.dp, description = line.mode.label())
    }
}
