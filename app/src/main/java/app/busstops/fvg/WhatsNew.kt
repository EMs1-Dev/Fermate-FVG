package app.busstops.fvg

/** Banner da mostrare all'avvio. */
enum class Intro { None, Welcome, WhatsNew }

/**
 * Novità mostrate nel banner al primo avvio dopo un aggiornamento.
 * Da riscrivere a ogni versione insieme a CHANGELOG.md: un test controlla che entrambi corrispondano a versionName.
 */
object WhatsNew {
    const val version = "1.9"

    val news = listOf(
        "Metti le tue fermate preferite sulla schermata Home: due widget, con il nome o solo con le icone",
        "Per cambiare le fermate di un widget tienilo premuto e apri le sue impostazioni",
        "Tieni premuta l'icona dell'app per aprire subito Preferiti, Vicine, Cerca o Mappa",
        "L'autobus che fa la spola ora accompagna tutti i caricamenti",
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
