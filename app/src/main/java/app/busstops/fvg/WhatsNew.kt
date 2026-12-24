package app.busstops.fvg

/** Banner da mostrare all'avvio. */
enum class Intro { None, Welcome, WhatsNew }

/**
 * Novità mostrate nel banner al primo avvio dopo un aggiornamento.
 * Da riscrivere a ogni versione insieme a CHANGELOG.md: un test controlla che entrambi corrispondano a versionName.
 */
object WhatsNew {
    const val version = "1.2"

    val news = listOf(
        "Accanto al codice di ogni fermata trovi le linee che ci passano",
        "Scegli la schermata iniziale tra Preferiti e Vicine: sarà anche la prima nella barra in basso",
        "Su tablet e pieghevoli la fermata si apre a destra, mentre a sinistra continui a scorrere l'elenco",
    )

    val fixes = listOf(
        "Con il telefono in orizzontale i contenuti non finiscono più sotto la fotocamera o i tasti di sistema",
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
