package app.busstops.fvg

/** Banner da mostrare all'avvio. */
enum class Intro { None, Welcome, WhatsNew }

/**
 * Novità mostrate nel banner al primo avvio dopo un aggiornamento.
 * Da riscrivere a ogni versione insieme a CHANGELOG.md: un test controlla che entrambi corrispondano a versionName.
 */
object WhatsNew {
    const val version = "1.6"

    val news = listOf(
        "In Preferiti, Vicine e Cerca il pulsante della mappa mostra la fermata sulla mappa dell'app. Da lì parte il navigatore",
        "Gesto indietro con l'anteprima della schermata precedente, sulle versioni recenti di Android",
    )

    val fixes = listOf(
        "Tornando indietro dalla mappa, ricerca e preferiti restano al punto in cui li avevi lasciati",
    )

    /**
     * [seen] è l'ultima versione di cui si è chiuso il banner, 0 se mai registrata.
     * [freshInstall] distingue la prima installazione dall'arrivo dalla 1.0, che non registrava la versione.
     */
    fun intro(seen: Int, current: Int, freshInstall: Boolean): Intro = when {
        seen == 0 -> if (freshInstall) Intro.Welcome else Intro.WhatsNew
        seen < current -> Intro.WhatsNew
        else -> Intro.None
    }
}
