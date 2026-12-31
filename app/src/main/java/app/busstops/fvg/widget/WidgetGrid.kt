package app.busstops.fvg.widget

import kotlin.math.ceil

/** Disposizione delle fermate in un widget. Se non ci stanno tutte si vedono le prime [size]. */
data class WidgetGrid(val columns: Int, val rows: Int, val names: Boolean) {
    val size: Int get() = columns * rows

    companion object {
        /** Lato minimo di un riquadro, margini compresi: sotto diventa difficile da toccare. */
        private const val MIN_SIDE = 44f

        /** Spazio occupato dall'icona accanto al nome, e quello minimo perché del nome si legga qualcosa. */
        private const val ICON_SPACE = 48f
        private const val MIN_NAME = 72f
        private const val COLUMN_NAME = 92f

        /**
         * Griglia per [count] fermate in un widget di [width] x [height] dp. I nomi compaiono solo se c'è posto,
         * mai con [iconsOnly]; con il testo ingrandito, come da [fontScale], ne serve di più.
         */
        fun of(width: Float, height: Float, count: Int, iconsOnly: Boolean, fontScale: Float = 1f): WidgetGrid {
            val stops = count.coerceAtLeast(1)
            return if (!iconsOnly && width >= ICON_SPACE + MIN_NAME * fontScale) names(width, height, stops, fontScale)
            else icons(width, height, stops)
        }

        /** Una colonna finché le fermate ci stanno tutte, così i nomi hanno più spazio. */
        private fun names(width: Float, height: Float, count: Int, fontScale: Float): WidgetGrid {
            val maxRows = fit(height, MIN_SIDE)
            val maxColumns = fit(width, ICON_SPACE + COLUMN_NAME * fontScale)
            val columns = ceil(count / maxRows.toFloat()).toInt().coerceAtMost(maxColumns)
            return WidgetGrid(columns, rowsFor(count, columns).coerceAtMost(maxRows), names = true)
        }

        /** I riquadri più grandi possibile, quindi il più possibile vicini a un quadrato. */
        private fun icons(width: Float, height: Float, count: Int): WidgetGrid {
            val maxRows = fit(height, MIN_SIDE)
            val maxColumns = fit(width, MIN_SIDE)
            if (count >= maxRows * maxColumns) return WidgetGrid(maxColumns, maxRows, names = false)
            return (1..minOf(maxColumns, count))
                .map { WidgetGrid(it, rowsFor(count, it), names = false) }
                .filter { it.rows <= maxRows }
                .maxBy { minOf(width / it.columns, height / it.rows) }
        }

        private fun fit(space: Float, side: Float): Int = (space / side).toInt().coerceAtLeast(1)
        private fun rowsFor(count: Int, columns: Int): Int = ceil(count / columns.toFloat()).toInt()
    }
}
