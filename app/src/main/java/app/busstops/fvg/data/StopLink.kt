package app.busstops.fvg.data

import java.net.URI
import java.net.URLEncoder

/** Pagina degli orari in tempo reale: https://realtime.tplfvg.it/?stopcode=<codice>. */
object StopLink {
    private const val HOST = "realtime.tplfvg.it"
    private const val PARAM = "stopcode"
    private val CODE = Regex("[A-Za-z0-9]{1,12}")

    fun url(code: String): String = "https://$HOST/?$PARAM=" + URLEncoder.encode(code, "UTF-8")

    /** Elenco da condividere, una fermata per riga: nome - link. */
    fun shareText(stops: List<Stop>): String = stops.joinToString("\n") { stop ->
        // Di una fermata aperta da un QR e non in elenco si conosce solo il codice.
        val name = if (stop.hasPosition) stop.name else "${stop.name} ${stop.code}"
        "$name - ${url(stop.code)}"
    }

    fun isCode(text: String): Boolean = CODE.matches(text)

    /** Codice della fermata contenuto nel link di un QR, oppure null se il link non è di una fermata. */
    fun parse(text: String): String? {
        val uri = runCatching { URI(text.trim()) }.getOrNull() ?: return null
        if (uri.scheme?.lowercase() !in setOf("http", "https")) return null
        if (!uri.host.equals(HOST, ignoreCase = true)) return null
        return uri.rawQuery.orEmpty().split('&')
            .firstOrNull { it.substringBefore('=').equals(PARAM, ignoreCase = true) }
            ?.substringAfter('=', "")
            ?.takeIf(::isCode)
            ?.uppercase()
    }
}
