package app.busstops.fvg

/** Banner da mostrare all'avvio. */
enum class Intro { None, Welcome, WhatsNew }

/**
 * Novità mostrate nel banner al primo avvio dopo un aggiornamento.
 * Da riscrivere a ogni versione insieme a CHANGELOG.md: un test controlla che entrambi corrispondano a versionName.
 */
object WhatsNew {
    const val version = "1.3"

    val news = listOf(
        "Mappa delle fermate: apri Cerca e tocca Mappa",
        "Filtri nella ricerca per linea, gestore, urbane o extraurbane, autobus, tram o battello",
        "Personalizza i preferiti con la matita in alto a destra: ordine, nome e icona",
        "Distanza anche nei preferiti e nella ricerca. Nei preferiti si toglie dalle Impostazioni",
        "Icona del tram per le fermate della tramvia di Opicina, e del battello per Trieste–Muggia",
    )

    val fixes = emptyList<String>()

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
