package app.busstops.fvg.data

import android.content.Context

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

    /** Codici delle fermate preferite, nell'ordine in cui sono state salvate. */
    var favorites: List<String>
        get() = (sp.getString("favorites", "") ?: "").split(',').filter { it.isNotBlank() }
        set(v) = sp.edit().putString("favorites", v.joinToString(",")).apply()
}
