package app.busstops.fvg

import android.app.Application
import android.net.ConnectivityManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.busstops.fvg.data.NearbyStop
import app.busstops.fvg.data.Prefs
import app.busstops.fvg.data.Stop
import app.busstops.fvg.data.StopsRepository
import app.busstops.fvg.data.StopsUpdater
import app.busstops.fvg.data.haversine
import app.busstops.fvg.data.normalize
import app.busstops.fvg.ui.Tab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class SettingsState(
    val autoUpdate: Boolean,
    val wifiOnly: Boolean,
    val contact: String,
    val lastCheckMillis: Long,
    val lastUpdateMillis: Long,
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class Done(val message: String) : UpdateState
    data class Failed(val message: String) : UpdateState
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = Prefs(app)
    private val repo = StopsRepository(app)

    private val _stops = MutableStateFlow<List<Stop>>(emptyList())
    val stops: StateFlow<List<Stop>> = _stops.asStateFlow()
    private var byCode: Map<String, Stop> = emptyMap()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private val _favorites = MutableStateFlow(prefs.favorites)
    val favorites: StateFlow<List<String>> = _favorites.asStateFlow()

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<SettingsState> = _settings.asStateFlow()

    private val _update = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val update: StateFlow<UpdateState> = _update.asStateFlow()

    private val _intro = MutableStateFlow(introAtLaunch())
    val intro: StateFlow<Intro> = _intro.asStateFlow()

    /** Schermata iniziale scelta dall'utente, null se non l'ha ancora scelta. */
    private val _startTab = MutableStateFlow(Tab.startChoices.find { it.name == prefs.startTab })
    val startTab: StateFlow<Tab?> = _startTab.asStateFlow()

    init {
        viewModelScope.launch { reload() }
    }

    private suspend fun reload() {
        val list = withContext(Dispatchers.IO) { repo.load() }
        byCode = list.associateBy { it.code }
        _stops.value = list
        _loaded.value = true
    }

    fun stopByCode(code: String): Stop? = byCode[code]

    /** Fermata da aprire; se un QR ha un codice non in elenco la pagina si apre comunque, senza coordinate. */
    fun stopToOpen(code: String): Stop = byCode[code] ?: Stop(code, code, "Fermata", Double.NaN, Double.NaN)

    // ---------- Benvenuto e novità ----------

    private fun introAtLaunch(): Intro {
        val app = getApplication<Application>()
        val info = app.packageManager.getPackageInfo(app.packageName, 0)
        // L'app salva dati già al primo avvio: se si chiude prima di toccare il benvenuto, va riproposto quello.
        val fresh = prefs.welcomePending || (info.lastUpdateTime <= info.firstInstallTime && !prefs.hasData)
        val intro = WhatsNew.intro(prefs.lastSeenVersion, BuildConfig.VERSION_CODE, fresh)
        if (intro == Intro.Welcome) prefs.welcomePending = true
        return intro
    }

    fun openWhatsNew() { _intro.value = Intro.WhatsNew }

    fun dismissIntro() {
        prefs.lastSeenVersion = BuildConfig.VERSION_CODE
        prefs.welcomePending = false
        _intro.value = Intro.None
    }

    // ---------- Schermata iniziale ----------

    fun setStartTab(tab: Tab) {
        prefs.startTab = tab.name
        _startTab.value = tab
    }

    // ---------- Preferiti ----------

    fun toggleFavorite(code: String) {
        val cur = _favorites.value
        val next = if (code in cur) cur - code else cur + code
        prefs.favorites = next
        _favorites.value = next
    }

    // ---------- Ricerca ----------

    fun search(query: String, limit: Int = 150): List<Stop> {
        val q = normalize(query.trim())
        if (q.isEmpty()) return emptyList()
        val all = _stops.value
        val tokens = q.split(Regex("\\s+"))
        val byCodePrefix = all.filter { it.code.startsWith(q, ignoreCase = true) }
        val byName = all.filter { s -> tokens.all { s.searchKey.contains(it) } }
            .sortedBy { s -> if (s.searchKey.startsWith(q)) 0 else 1 }
        return (byCodePrefix + byName).distinctBy { it.code }.take(limit)
    }

    // ---------- Vicine ----------

    fun nearby(lat: Double, lon: Double, limit: Int = 40): List<NearbyStop> =
        _stops.value.asSequence()
            .map { NearbyStop(it, haversine(lat, lon, it.lat, it.lon)) }
            .sortedBy { it.distanceMeters }
            .take(limit)
            .toList()

    // ---------- Impostazioni / aggiornamento ----------

    private fun readSettings() = SettingsState(
        autoUpdate = prefs.autoUpdate,
        wifiOnly = prefs.wifiOnly,
        contact = prefs.contact,
        lastCheckMillis = prefs.lastCheckMillis,
        lastUpdateMillis = prefs.lastUpdateMillis,
    )

    fun setAutoUpdate(v: Boolean) { prefs.autoUpdate = v; _settings.value = readSettings() }
    fun setWifiOnly(v: Boolean) { prefs.wifiOnly = v; _settings.value = readSettings() }
    fun setContact(v: String) { prefs.contact = v; _settings.value = readSettings() }

    /** Chiamata ad ogni apertura dell'app: controlla al massimo una volta al giorno. */
    fun maybeAutoUpdate() {
        if (!prefs.autoUpdate) return
        if (prefs.lastCheckDay == LocalDate.now().toString()) return
        if (prefs.wifiOnly && isMetered()) return // riproverà alla prossima apertura
        checkForUpdates()
    }

    fun checkForUpdates() {
        if (_update.value == UpdateState.Checking) return
        _update.value = UpdateState.Checking
        viewModelScope.launch {
            val app = getApplication<Application>()
            val result = withContext(Dispatchers.IO) {
                StopsUpdater.check(repo, prefs, app.cacheDir)
            }
            val now = System.currentTimeMillis()
            if (result !is StopsUpdater.Result.Error) {
                prefs.lastCheckDay = LocalDate.now().toString()
                prefs.lastCheckMillis = now
            }
            _update.value = when (result) {
                StopsUpdater.Result.NotModified -> UpdateState.Done("Fermate già aggiornate")
                StopsUpdater.Result.SameContent -> UpdateState.Done("Nessuna modifica alle fermate")
                is StopsUpdater.Result.Updated -> {
                    prefs.lastUpdateMillis = now
                    reload()
                    UpdateState.Done("Fermate aggiornate (${result.count})")
                }
                is StopsUpdater.Result.Error -> UpdateState.Failed(result.message)
            }
            _settings.update { readSettings() }
        }
    }

    private fun isMetered(): Boolean {
        val cm = getApplication<Application>().getSystemService(ConnectivityManager::class.java)
        return cm?.isActiveNetworkMetered ?: true
    }
}
