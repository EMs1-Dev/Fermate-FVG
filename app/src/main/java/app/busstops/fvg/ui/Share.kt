package app.busstops.fvg.ui

import android.content.Context
import android.content.Intent
import app.busstops.fvg.data.Stop
import app.busstops.fvg.data.StopLink

/** Apre la condivisione di Android con un testo leggibile anche da chi non ha l'app. */
fun shareStops(context: Context, stops: List<Stop>) {
    if (stops.isEmpty()) return
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, StopLink.shareText(stops))
    context.startActivity(Intent.createChooser(send, if (stops.size == 1) "Condividi la fermata" else "Condividi le fermate"))
}
