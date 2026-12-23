package app.busstops.fvg

/**
 * Novità mostrate nel banner al primo avvio dopo un aggiornamento.
 * Da riscrivere a ogni versione: un test controlla che [version] corrisponda a versionName.
 */
object WhatsNew {
    const val version = "1.1"

    val news = listOf(
        "L'app ora si chiama Fermate FVG",
        "Scansiona il QR sul foglio degli orari: tocca l'icona nella barra di ricerca",
        "Nuovo pulsante accanto al cuore per raggiungere la fermata con la tua app di mappe",
    )

    val fixes = listOf(
        "La ricerca trova anche i codici con lettere, come 30I02",
        "Tornando da una fermata, la ricerca e la posizione nella lista restano come le avevi lasciate",
        "Vicine si aggiorna da sola dopo aver dato il permesso dalle impostazioni di sistema",
        "All'avvio non compare più per un attimo \"Nessuna fermata salvata\"",
    )

    /** [seen] è l'ultima versione di cui si sono viste le novità, 0 se mai registrata (versione 1.0 o prima installazione). */
    fun shouldShow(seen: Int, current: Int, usedBefore: Boolean): Boolean =
        if (seen == 0) usedBefore else seen < current
}
