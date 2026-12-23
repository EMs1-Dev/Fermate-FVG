package app.busstops.fvg.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import app.busstops.fvg.data.Stop

/** Link "geo:" standard: lo apre l'app di mappe predefinita, con un segnaposto sulla fermata. */
fun mapsUri(stop: Stop): String {
    // Le parentesi delimitano l'etichetta, quindi nel nome vanno tolte.
    val label = Uri.encode("${stop.name.replace('(', '-').replace(")", "")} [${stop.code}]")
    return "geo:${stop.lat},${stop.lon}?q=${stop.lat},${stop.lon}($label)"
}

fun openInMaps(context: Context, stop: Stop) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(mapsUri(stop))))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Nessuna app di mappe installata", Toast.LENGTH_LONG).show()
    }
}
