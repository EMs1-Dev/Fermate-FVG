package app.busstops.fvg.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.busstops.fvg.R
import app.busstops.fvg.data.FavoriteStyle
import app.busstops.fvg.data.Stop
import dev.chrisbanes.haze.HazeState

enum class Tab(val label: String, val icon: ImageVector) {
    Favorites("Preferiti", Icons.Filled.Favorite),
    Nearby("Vicine", Icons.Filled.LocationOn),
    Search("Cerca", Icons.Filled.Search),
    Map("Mappa", Icons.Filled.Map),
    Settings("Impostazioni", Icons.Filled.Settings),
    ;

    companion object {
        /** Schede che si possono scegliere come schermata iniziale. */
        val startChoices = listOf(Favorites, Nearby, Map)

        /** Ordine nella barra: la schermata iniziale, le altre come in [order] scelto dall'utente, le Impostazioni. */
        fun ordered(start: Tab, order: List<Tab> = emptyList()): List<Tab> =
            listOf(start) + (order + entries).distinct().filter { it != start && it != Settings } + Settings
    }
}

/** Barra di navigazione flottante a forma di pillola. Sugli schermi stretti le schede si avvicinano. */
@Composable
fun FloatingToolbar(tabs: List<Tab>, selected: Tab, onSelect: (Tab) -> Unit, behind: HazeState, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
        // Spazio che resta all'etichetta della scheda scelta, l'unica visibile.
        fun labelSpace(side: Dp, selectedSide: Dp, gap: Dp): Dp =
            maxWidth - BarPadding * 2 - (gap + IconSize + side * 2) * (tabs.size - 1) - (IconSize + LabelGap + selectedSide * 2)

        val longestLabel = with(LocalDensity.current) { 92.sp.toDp() } // "Impostazioni"
        val compact = labelSpace(14.dp, 18.dp, 4.dp) < longestLabel
        val side = if (compact) 10.dp else 14.dp
        val selectedSide = if (compact) 14.dp else 18.dp
        val gap = if (compact) 2.dp else 4.dp
        val labelWidth = labelSpace(side, selectedSide, gap).coerceAtLeast(0.dp)

        Surface(
            shape = CircleShape,
            color = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 10.dp,
        ) {
            Row(
                Modifier.frostedGlass(behind).padding(BarPadding),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val isSel = tab == selected
                    val bg by animateColorAsState(
                        if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent, label = "bg",
                    )
                    val fg by animateColorAsState(
                        if (isSel) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        label = "fg",
                    )
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(bg)
                            .selectable(selected = isSel, role = Role.Tab) { onSelect(tab) }
                            .animateContentSize()
                            .padding(horizontal = if (isSel) selectedSide else side, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(tab.icon, contentDescription = tab.label, tint = fg)
                        if (isSel) {
                            Spacer(Modifier.width(LabelGap))
                            Text(
                                tab.label,
                                Modifier.widthIn(max = labelWidth),
                                color = fg,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

private val BarPadding = 6.dp
private val IconSize = 24.dp
private val LabelGap = 8.dp

@Composable
fun ScreenHeader(title: String, subtitle: String? = null, action: @Composable (() -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        action?.invoke()
    }
}

/**
 * Una fermata: icona, codice con le linee, nome/luogo e pulsanti. Negli elenchi il primo la mostra sulla
 * mappa con [onShowOnMap]; se è null, come nel riquadro della mappa, apre il navigatore del telefono.
 */
@Composable
fun StopRow(
    stop: Stop,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    distanceMeters: Double? = null,
    style: FavoriteStyle = FavoriteStyle(),
    selected: Boolean = false,
    onShowOnMap: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    ListItem(
        modifier = Modifier.clickable(onClick = onClick).semantics { if (selected) this.selected = true },
        colors = ListItemDefaults.colors(
            containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
        ),
        leadingContent = {
            StopIconBox(style.iconFor(stop))
        },
        overlineContent = { CodeAndLines(stop) },
        headlineContent = { Text(style.name ?: stop.name, maxLines = 3, overflow = TextOverflow.Ellipsis) },
        // Se la fermata è stata rinominata resta visibile anche il nome originale.
        supportingContent = listOfNotNull(distanceMeters?.let(::formatDistance), style.name?.let { stop.name })
            .takeIf { it.isNotEmpty() }?.let { { Text(it.joinToString(" · "), maxLines = 2, overflow = TextOverflow.Ellipsis) } },
        trailingContent = {
            Row {
                if (onShowOnMap != null) {
                    IconButton(onClick = onShowOnMap) {
                        Icon(Icons.Filled.Map, "Mostra sulla mappa", tint = MaterialTheme.colorScheme.primary)
                    }
                } else {
                    IconButton(onClick = { openInMaps(context, stop) }) {
                        Icon(
                            painterResource(R.drawable.ic_directions),
                            contentDescription = "Raggiungi la fermata",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isFavorite) "Rimuovi dai preferiti" else "Aggiungi ai preferiti",
                        tint = if (isFavorite) MaterialTheme.colorScheme.tertiary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    )
}

fun FavoriteStyle.iconFor(stop: Stop): ImageVector = StopIcon.of(icon)?.icon ?: stop.mode.icon

@Composable
fun StopIconBox(icon: ImageVector, size: Dp = 44.dp, description: String? = null) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

private const val MAX_LINES = 12

/** Codice della fermata con accanto le linee, in ordine crescente. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CodeAndLines(stop: Stop) {
    FlowRow(
        Modifier.padding(bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            stop.code,
            Modifier.padding(end = 4.dp).align(Alignment.CenterVertically),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        // Le autostazioni superano le 50 linee: l'elenco completo è nella pagina della fermata.
        val lines = stop.lineLabels
        val shown = if (lines.size <= MAX_LINES) lines else lines.take(MAX_LINES - 1)
        shown.forEach { LineBadge(it) }
        val more = lines.size - shown.size
        if (more > 0) LineBadge("+$more", "e altre $more linee")
    }
}

/** Numero di una linea. */
@Composable
fun LineBadge(line: String, description: String = "linea $line") {
    Text(
        line,
        Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(horizontal = 5.dp, vertical = 1.dp)
            .semantics { contentDescription = description },
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

fun formatDistance(m: Double): String =
    if (m < 1000) "${m.toInt()} m" else String.format(java.util.Locale.ITALY, "%.1f km", m / 1000)

@Composable
fun EmptyState(icon: ImageVector, title: String, message: String, action: @Composable (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, Modifier.size(34.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        Spacer(Modifier.size(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.size(6.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Spacer(Modifier.size(16.dp))
            action()
        }
    }
}
