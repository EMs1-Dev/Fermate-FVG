package app.busstops.fvg.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Scelta della schermata iniziale: si chiude solo toccando una delle opzioni. */
@Composable
fun StartTabDialog(onChoose: (Tab) -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text("Con quale schermata vuoi iniziare?") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Choice(Tab.Favorites, "Le fermate che hai salvato", onChoose)
                Choice(Tab.Nearby, "Le fermate intorno a te, con il GPS", onChoose)
                Choice(Tab.Map, "Tutte le fermate della regione", onChoose)
                Text("Puoi cambiarla quando vuoi dalle Impostazioni.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {},
    )
}

@Composable
private fun Choice(tab: Tab, description: String, onChoose: (Tab) -> Unit) {
    Surface(
        onClick = { onChoose(tab) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Row(
            Modifier.padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(tab.icon, contentDescription = null)
            Column {
                Text(tab.label, style = MaterialTheme.typography.titleMedium)
                Text(description, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
