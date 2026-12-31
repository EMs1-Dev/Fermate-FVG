package app.busstops.fvg.data

import android.content.Context

/** Quello che serve a un widget per mostrare una fermata senza leggere l'elenco completo. */
data class WidgetStop(val code: String, val name: String, val mode: Mode) {
    constructor(stop: Stop) : this(stop.code, stop.name, stop.mode)

    fun encode(): String = "$code\t${mode.name}\t${name.replace(Regex("\\s+"), " ")}"

    companion object {
        fun decode(line: String): WidgetStop? {
            val (code, mode, name) = line.split('\t', limit = 3).takeIf { it.size == 3 } ?: return null
            return WidgetStop(code, name, Mode.entries.find { it.name == mode } ?: Mode.Bus)
        }
    }
}

/** Fermate scelte per ogni widget, nel loro ordine. */
class WidgetStore(context: Context) {
    private val sp = context.getSharedPreferences("widgets", Context.MODE_PRIVATE)

    fun stops(id: Int): List<WidgetStop> = sp.getString(key(id), "").orEmpty().lines().mapNotNull(WidgetStop::decode)

    fun setStops(id: Int, stops: List<WidgetStop>) = sp.edit().putString(key(id), stops.joinToString("\n") { it.encode() }).apply()

    fun remove(ids: IntArray) = sp.edit().apply { ids.forEach { remove(key(it)) } }.apply()

    /** Dopo il ripristino di un backup i widget hanno un numero diverso. */
    fun renumber(oldIds: IntArray, newIds: IntArray) {
        val saved = oldIds.map { sp.getString(key(it), null) }
        remove(oldIds)
        sp.edit().apply { newIds.zip(saved).forEach { (id, stops) -> putString(key(id), stops) } }.apply()
    }

    private fun key(id: Int) = "stops_$id"
}
