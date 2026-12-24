package app.busstops.fvg

/** Banner da mostrare all'avvio. */
enum class Intro { None, Welcome, WhatsNew }

/**
 * Novità mostrate nel banner al primo avvio dopo un aggiornamento.
 * Da riscrivere a ogni versione insieme a CHANGELOG.md: un test controlla che entrambi corrispondano a versionName.
 */
object WhatsNew {
    const val version = "1.4"

    val news = listOf(
        "Filtro delle linee più ordinato: ogni gestore ha il suo sottomenu, e tram e battello hanno la loro icona",
        "In Vicine trascina l'elenco verso il basso per aggiornare la posizione",
        "Il contenuto sfuma dietro la barra in basso, ora effetto vetro",
        "L'app è software libero, con licenza GNU GPL 3.0",
    )

    val fixes = listOf(
        "Aggiornando la posizione, Vicine resta sulla fermata più vicina e avvisa se la posizione non arriva",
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
