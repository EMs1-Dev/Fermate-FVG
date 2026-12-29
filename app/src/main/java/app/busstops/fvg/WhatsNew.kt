package app.busstops.fvg

/** Banner da mostrare all'avvio. */
enum class Intro { None, Welcome, WhatsNew }

/**
 * Novità mostrate nel banner al primo avvio dopo un aggiornamento.
 * Da riscrivere a ogni versione insieme a CHANGELOG.md: un test controlla che entrambi corrispondano a versionName.
 */
object WhatsNew {
    const val version = "1.8"

    val news = listOf(
        "Trascina verso il basso la pagina di una fermata per aggiornare gli orari",
        "Condividi una fermata dalla sua pagina, o quelle che vuoi dai Preferiti, anche con chi non ha l'app",
        "Nelle Impostazioni scegli l'ordine delle schede nella barra e, se vuoi, parti dalla Mappa",
        "Hai trovato un problema? In Informazioni c'è \"Segnala un bug\"",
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
