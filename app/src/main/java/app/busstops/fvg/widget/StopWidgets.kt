package app.busstops.fvg.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import app.busstops.fvg.LaunchTarget
import app.busstops.fvg.R
import app.busstops.fvg.data.Prefs
import app.busstops.fvg.data.Stop
import app.busstops.fvg.data.WidgetStop
import app.busstops.fvg.data.WidgetStore
import app.busstops.fvg.ui.StopIcon
import app.busstops.fvg.ui.icon
import app.busstops.fvg.ui.toBitmap

/**
 * Widget con icona e nome delle fermate; se è stretto restano solo le icone.
 * I widget già sulla schermata Home sono legati al nome di questa classe e di [IconsWidget]: non rinominarle.
 */
open class StopsWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        ids.forEach { StopWidgets.update(context, it) }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) =
        StopWidgets.update(context, id)

    override fun onDeleted(context: Context, ids: IntArray) = WidgetStore(context).remove(ids)

    override fun onRestored(context: Context, oldIds: IntArray, newIds: IntArray) =
        WidgetStore(context).renumber(oldIds, newIds)
}

/** Widget con le sole icone. */
class IconsWidget : StopsWidget()

object StopWidgets {
    /** Una fermata come appare nel widget, con il nome e l'icona scelti nei preferiti. */
    class Tile(val name: String, val icon: Bitmap, val click: PendingIntent)

    /** I widget presenti sulla schermata Home. */
    fun ids(context: Context): List<Int> {
        val manager = AppWidgetManager.getInstance(context) ?: return emptyList() // dispositivo senza widget
        return listOf(StopsWidget::class.java, IconsWidget::class.java)
            .flatMap { manager.getAppWidgetIds(ComponentName(context, it)).asList() }
    }

    fun isIconsOnly(context: Context, id: Int): Boolean =
        AppWidgetManager.getInstance(context)?.getAppWidgetInfo(id)?.provider?.className == IconsWidget::class.java.name

    /** Le fermate da mostrare: chi toglie il cuore a una fermata la toglie anche dai widget, rimettendolo la ritrova. */
    fun stops(context: Context, id: Int): List<WidgetStop> {
        val favorites = Prefs(context).favorites.toSet()
        return WidgetStore(context).stops(id).filter { it.code in favorites }
    }

    fun settingsIntent(context: Context, id: Int): Intent =
        Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE, Uri.parse("fermatefvg://widget/$id"), context, WidgetSettingsActivity::class.java)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)

    /** Riporta nei widget le modifiche ai preferiti o all'elenco delle fermate. */
    fun refresh(context: Context, stops: Map<String, Stop>) {
        val store = WidgetStore(context)
        ids(context).forEach { id ->
            val saved = store.stops(id)
            val current = saved.map { stops[it.code]?.let(::WidgetStop) ?: it }
            if (current != saved) store.setStops(id, current)
            update(context, id)
        }
    }

    fun update(context: Context, id: Int) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val tiles = tiles(context, id)
        val iconsOnly = isIconsOnly(context, id)
        fun views(size: SizeF) = render(context, tiles, size, iconsOnly)

        val options = manager.getAppWidgetOptions(id)
        val sizes = if (Build.VERSION.SDK_INT >= 31) options.sizes() else emptyList()
        val views = if (sizes.isNotEmpty() && Build.VERSION.SDK_INT >= 31) RemoteViews(sizes.associateWith(::views)) else {
            val portrait = options.size(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
            val landscape = options.size(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
            RemoteViews(views(landscape), views(portrait))
        }
        manager.updateAppWidget(id, views)
    }

    @Suppress("DEPRECATION")
    private fun Bundle.sizes(): List<SizeF> =
        getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES).orEmpty().distinct().take(16) // il massimo accettato

    /** Alcune schermate Home non dicono la dimensione: si parte da quella iniziale. */
    private fun Bundle.size(width: String, height: String) = SizeF(
        getInt(width).takeIf { it > 0 }?.toFloat() ?: 130f,
        getInt(height).takeIf { it > 0 }?.toFloat() ?: 60f,
    )

    private fun tiles(context: Context, id: Int): List<Tile> {
        val prefs = Prefs(context)
        val side = (48 * context.resources.displayMetrics.density).toInt()
        return stops(context, id).map { stop ->
            val style = prefs.favoriteStyle(stop.code)
            Tile(
                name = style.name ?: stop.name,
                icon = (StopIcon.of(style.icon)?.icon ?: stop.mode.icon).toBitmap(side),
                click = open(context, LaunchTarget.OpenStop(stop.code).intent(context)),
            )
        }.ifEmpty {
            listOf(Tile(context.getString(R.string.widget_choose), Icons.Filled.Favorite.toBitmap(side), open(context, settingsIntent(context, id))))
        }
    }

    private fun open(context: Context, intent: Intent): PendingIntent =
        PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    fun render(context: Context, tiles: List<Tile>, size: SizeF, iconsOnly: Boolean): RemoteViews {
        val metrics = context.resources.displayMetrics
        val fontScale = context.resources.configuration.fontScale
        val grid = WidgetGrid.of(size.width, size.height, tiles.size, iconsOnly, fontScale)
        val cellWidth = size.width / grid.columns
        val cellHeight = size.height / grid.rows
        val large = cellHeight >= 72 && cellWidth >= 200 * fontScale
        val layout = when {
            !grid.names -> R.layout.widget_icon
            large -> R.layout.widget_stop_large
            else -> R.layout.widget_stop
        }
        val lineHeight = (if (large) 20 else 17) * fontScale

        val root = RemoteViews(context.packageName, R.layout.widget)
        root.removeAllViews(R.id.widget)
        repeat(grid.rows) { r ->
            val row = RemoteViews(context.packageName, R.layout.widget_row)
            row.removeAllViews(R.id.widget_row)
            repeat(grid.columns) { c ->
                val cell = RemoteViews(context.packageName, layout)
                val tile = tiles.getOrNull(r * grid.columns + c)
                if (tile == null) {
                    cell.setViewVisibility(R.id.widget_tile, View.INVISIBLE) // tiene allineate le colonne
                } else {
                    cell.setImageViewBitmap(R.id.widget_tile_icon, tile.icon)
                    cell.setOnClickPendingIntent(R.id.widget_tile, tile.click)
                    if (grid.names) {
                        cell.setTextViewText(R.id.widget_tile_name, tile.name)
                        val lines = ((cellHeight - 2 * TILE_MARGIN - 4) / lineHeight).toInt().coerceIn(1, 6)
                        cell.setInt(R.id.widget_tile_name, "setMaxLines", lines)
                    } else {
                        cell.setContentDescription(R.id.widget_tile, tile.name)
                        // L'icona cresce con il riquadro, che la centra.
                        val width = cellWidth - 2 * TILE_MARGIN
                        val height = cellHeight - 2 * TILE_MARGIN
                        val icon = (minOf(width, height) * 0.5f).coerceIn(24f, 64f)
                        val x = ((width - icon) / 2 * metrics.density).toInt().coerceAtLeast(0)
                        val y = ((height - icon) / 2 * metrics.density).toInt().coerceAtLeast(0)
                        cell.setViewPadding(R.id.widget_tile_icon, x, y, x, y)
                    }
                }
                row.addView(R.id.widget_row, cell)
            }
            root.addView(R.id.widget, row)
        }
        return root
    }

    /** Margine dei riquadri in dp, come nei layout. */
    private const val TILE_MARGIN = 3
}
