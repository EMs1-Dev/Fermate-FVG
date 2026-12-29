package app.busstops.fvg.data

import android.content.Context

/** Personalizzazione di una fermata preferita; null = valore originale. */
data class FavoriteStyle(val name: String? = null, val icon: String? = null)

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var autoUpdate: Boolean
        get() = sp.getBoolean("auto_update", true)
        set(v) = sp.edit().putBoolean("auto_update", v).apply()

    var wifiOnly: Boolean
        get() = sp.getBoolean("wifi_only", true)
        set(v) = sp.edit().putBoolean("wifi_only", v).apply()

    /** Contatto facoltativo da inviare nell'header X-BusOne-Client. */
    var contact: String
        get() = sp.getString("contact", "") ?: ""
        set(v) = sp.edit().putString("contact", v).apply()

    var etag: String?
        get() = sp.getString("etag", null)
        set(v) = sp.edit().putString("etag", v).apply()

    /** Giorno (yyyy-MM-dd) dell'ultimo controllo riuscito. */
    var lastCheckDay: String?
        get() = sp.getString("last_check_day", null)
        set(v) = sp.edit().putString("last_check_day", v).apply()

    var lastCheckMillis: Long
        get() = sp.getLong("last_check_ms", 0L)
        set(v) = sp.edit().putLong("last_check_ms", v).apply()

    var lastUpdateMillis: Long
        get() = sp.getLong("last_update_ms", 0L)
        set(v) = sp.edit().putLong("last_update_ms", v).apply()

    /** Nome della scheda iniziale, null finché non è stata scelta. */
    var startTab: String?
        get() = sp.getString("start_tab", null)
        set(v) = sp.edit().putString("start_tab", v).apply()

    /** Nomi delle schede nell'ordine scelto per la barra, vuoto se non è mai stato cambiato. */
    var tabOrder: List<String>
        get() = (sp.getString("tab_order", "") ?: "").split(',').filter { it.isNotBlank() }
        set(v) = sp.edit().putString("tab_order", v.joinToString(",")).apply()

    /** Vero dalla prima apertura dopo l'installazione finché non si chiude il benvenuto. */
    var welcomePending: Boolean
        get() = sp.getBoolean("welcome_pending", false)
        set(v) = sp.edit().putBoolean("welcome_pending", v).apply()

    /** Ultimo versionCode di cui sono state viste le novità, 0 se mai registrato. */
    var lastSeenVersion: Int
        get() = sp.getInt("last_seen_version", 0)
        set(v) = sp.edit().putInt("last_seen_version", v).apply()

    /** Vero se l'app ha già salvato qualcosa in passato (anche ripristinato da un backup). */
    val hasData: Boolean get() = sp.all.isNotEmpty()

    /** Mostra la distanza anche nei preferiti. */
    var favoriteDistance: Boolean
        get() = sp.getBoolean("favorite_distance", true)
        set(v) = sp.edit().putBoolean("favorite_distance", v).apply()

    /** Nome e icona scelti per una fermata preferita. Restano anche se si toglie il cuore, così rimettendolo si ritrovano. */
    fun favoriteStyle(code: String) = FavoriteStyle(
        name = sp.getString("fav_name_$code", null),
        icon = sp.getString("fav_icon_$code", null),
    )

    fun setFavoriteStyle(code: String, style: FavoriteStyle) =
        sp.edit().putString("fav_name_$code", style.name).putString("fav_icon_$code", style.icon).apply()

    /** Codici delle fermate preferite, nell'ordine scelto dall'utente. */
    var favorites: List<String>
        get() = (sp.getString("favorites", "") ?: "").split(',').filter { it.isNotBlank() }
        set(v) = sp.edit().putString("favorites", v.joinToString(",")).apply()
}
