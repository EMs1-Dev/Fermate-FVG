package app.busstops.fvg

import android.content.Context
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import app.busstops.fvg.ui.Tab
import app.busstops.fvg.ui.toBitmap

/** Scorciatoie che compaiono tenendo premuta l'icona dell'app: le schede, tranne le Impostazioni, nell'ordine della barra. */
object Shortcuts {
    fun publish(context: Context, tabs: List<Tab>) {
        val manager = context.getSystemService(ShortcutManager::class.java) ?: return
        val side = (108 * context.resources.displayMetrics.density).toInt()
        val shortcuts = (tabs - Tab.Settings).take(manager.maxShortcutCountPerActivity).mapIndexed { i, tab ->
            ShortcutInfo.Builder(context, tab.name)
                .setShortLabel(tab.label)
                .setIcon(
                    Icon.createWithAdaptiveBitmap(
                        tab.icon.toBitmap(side, padding = side * 0.31f, background = context.getColor(R.color.ic_launcher_background)),
                    ),
                )
                .setIntent(LaunchTarget.OpenTab(tab).intent(context))
                .setRank(i)
                .build()
        }
        // Su alcuni telefoni o profili le scorciatoie non sono disponibili: l'app funziona anche senza.
        runCatching { manager.dynamicShortcuts = shortcuts }
    }
}
