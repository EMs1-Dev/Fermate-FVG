package app.busstops.fvg.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.busstops.fvg.WhatsNew

@Composable
fun WhatsNewBanner(onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Banner("Novità della versione ${WhatsNew.version}", "Ho capito", onDismiss, modifier) {
        WhatsNew.news.forEach { Bullet(it) }
        if (WhatsNew.fixes.isNotEmpty()) {
            Text(
                "Problemi risolti",
                Modifier.padding(top = 6.dp).semantics { heading() },
                style = MaterialTheme.typography.titleSmall,
            )
            WhatsNew.fixes.forEach { Bullet(it) }
        }
    }
}

@Composable
fun WelcomeBanner(onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Banner("Benvenuto in Fermate FVG", "Inizia", onDismiss, modifier) {
        Text(
            "Gli orari in tempo reale delle fermate TPL FVG, a portata di mano.",
            Modifier.padding(bottom = 4.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
        Bullet("Tocca una fermata per vedere i prossimi passaggi")
        Bullet("Tocca il cuore per ritrovarla nei Preferiti")
        Bullet("Vicine mostra le fermate intorno a te")
        Bullet("Cerca trova una fermata per nome, codice, linea o con il QR del foglio degli orari")
        Bullet("Mappa mostra tutte le fermate della regione")
    }
}

/** Riquadro sopra la toolbar: titolo, testo scorrevole se non ci sta, pulsante per chiudere. */
@Composable
private fun Banner(
    title: String,
    button: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.widthIn(max = 560.dp).fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shadowElevation = 10.dp,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                title,
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                content = content,
            )
            Button(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text(button) }
        }
    }
}

@Composable
private fun Bullet(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("•", style = MaterialTheme.typography.bodyMedium)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}
