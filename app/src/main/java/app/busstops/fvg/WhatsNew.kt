package app.busstops.fvg

/** Banner da mostrare all'avvio. */
enum class Intro { None, Welcome, WhatsNew }

/**
 * Novità mostrate nel banner al primo avvio dopo un aggiornamento.
 * Da riscrivere a ogni versione insieme a CHANGELOG.md: un test controlla che entrambi corrispondano a versionName.
 */
object WhatsNew {
    const val version = "1.5"

    val news = listOf(
        "I loghi dei gestori nel filtro delle linee",
    )

    val fixes = listOf(
        "In Vicine il trascinamento verso il basso ora aggiorna davvero la posizione",
        "La finestra per scegliere la linea non cambia più dimensione aprendo e chiudendo i sottomenu",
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
