package app.busstops.fvg

import android.content.Context
import android.content.Intent
import android.net.Uri
import app.busstops.fvg.data.StopLink
import app.busstops.fvg.ui.Tab

/** Cosa aprire quando si arriva da una scorciatoia dell'icona o da un widget. */
sealed interface LaunchTarget {
    data class OpenTab(val tab: Tab) : LaunchTarget
    data class OpenStop(val code: String) : LaunchTarget

    fun intent(context: Context): Intent {
        val (kind, value) = when (this) {
            is OpenTab -> TAB to tab.name
            is OpenStop -> STOP to code
        }
        // L'indirizzo distingue i PendingIntent dei widget, che altrimenti si sostituirebbero a vicenda.
        return Intent(ACTION, Uri.Builder().scheme(SCHEME).authority(kind).appendPath(value).build(), context, MainActivity::class.java)
            // Se l'app è già aperta si usa quella, senza aprirne un'altra sopra.
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }

    companion object {
        private const val ACTION = "app.busstops.fvg.OPEN"
        private const val SCHEME = "fermatefvg"
        private const val TAB = "tab"
        private const val STOP = "stop"

        fun of(intent: Intent?): LaunchTarget? {
            if (intent?.action != ACTION) return null
            // Riaprendo l'app dalle recenti Android ripete l'ultimo intent: non è una nuova richiesta.
            if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
            val value = intent.data?.lastPathSegment ?: return null
            return when (intent.data?.authority) {
                TAB -> Tab.entries.find { it.name == value }?.let(::OpenTab)
                STOP -> value.takeIf(StopLink::isCode)?.let(::OpenStop)
                else -> null
            }
        }
    }
}
