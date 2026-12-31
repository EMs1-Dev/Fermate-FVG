package app.busstops.fvg

import android.app.Application
import android.net.ConnectivityManager
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.busstops.fvg.data.FavoriteStyle
import app.busstops.fvg.data.LatLon
import app.busstops.fvg.data.Line
import app.busstops.fvg.data.Prefs
import app.busstops.fvg.data.Stop
import app.busstops.fvg.data.StopFilter
import app.busstops.fvg.data.StopsRepository
import app.busstops.fvg.data.StopsUpdater
import app.busstops.fvg.data.currentLocation
import app.busstops.fvg.data.normalize
import app.busstops.fvg.ui.Tab
import app.busstops.fvg.widget.StopWidgets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class LocationState(val position: LatLon? = null, val locating: Boolean = false, val failed: Boolean = false)

data class SettingsState(
    val favoriteDistance: Boolean,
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

    private val _lines = MutableStateFlow<List<Line>>(emptyList())
    val lines: StateFlow<List<Line>> = _lines.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private val _favorites = MutableStateFlow(prefs.favorites)
    val favorites: StateFlow<List<String>> = _favorites.asStateFlow()

    private val _styles = MutableStateFlow(prefs.favorites.associateWith(prefs::favoriteStyle))
    val styles: StateFlow<Map<String, FavoriteStyle>> = _styles.asStateFlow()

    private val _location = MutableStateFlow(LocationState())
    val location: StateFlow<LocationState> = _location.asStateFlow()

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<SettingsState> = _settings.asStateFlow()

    private val _update = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val update: StateFlow<UpdateState> = _update.asStateFlow()

    private val _intro = MutableStateFlow(introAtLaunch())
    val intro: StateFlow<Intro> = _intro.asStateFlow()

    /** Schermata iniziale scelta dall'utente, null se non l'ha ancora scelta. */
    private val _startTab = MutableStateFlow(Tab.startChoices.find { it.name == prefs.startTab })
    val startTab: StateFlow<Tab?> = _startTab.asStateFlow()

    /** Ordine scelto per le schede della barra, vuoto se è quello originale. */
    private val _tabOrder = MutableStateFlow(prefs.tabOrder.mapNotNull { name -> Tab.entries.find { it.name == name } })
    val tabOrder: StateFlow<List<Tab>> = _tabOrder.asStateFlow()

    /** Scheda o fermata chiesta da una scorciatoia o da un widget e non ancora aperta. */
    private val _target = MutableStateFlow<LaunchTarget?>(null)
    val target: StateFlow<LaunchTarget?> = _target.asStateFlow()

    init {
        viewModelScope.launch { reload() }
        viewModelScope.launch(Dispatchers.Default) {
            // Uno alla volta: in parallelo potrebbe restare pubblicato un ordine superato.
            combine(startTab, tabOrder) { start, order -> Tab.ordered(start ?: Tab.startChoices.first(), order) }
                .distinctUntilChanged()
                .collect { Shortcuts.publish(getApplication(), it) }
        }
    }

    private suspend fun reload() {
        val data = withContext(Dispatchers.IO) { repo.load() }
        byCode = data.stops.associateBy { it.code }
        _lines.value = data.lines
        _stops.value = data.stops
        _loaded.value = true
        StopWidgets.refresh(getApplication(), byCode)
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

    // ---------- Scorciatoie e widget ----------

    fun open(target: LaunchTarget?) {
        if (target != null) _target.value = target
    }

    fun targetOpened() { _target.value = null }

    // ---------- Schermata iniziale e barra ----------

    fun setStartTab(tab: Tab) {
        prefs.startTab = tab.name
        _startTab.value = tab
    }

    fun setTabOrder(tabs: List<Tab>) {
        prefs.tabOrder = tabs.map { it.name }
        _tabOrder.value = tabs
    }

    // ---------- Preferiti ----------

    fun toggleFavorite(code: String) {
        val cur = _favorites.value
        val next = if (code in cur) cur - code else cur + code
        setFavorites(next)
    }

    /** Salva l'elenco dei preferiti, anche dopo averne cambiato l'ordine. */
    fun setFavorites(codes: List<String>) {
        prefs.favorites = codes
        _styles.value = codes.associateWith(prefs::favoriteStyle)
        _favorites.value = codes
        StopWidgets.refresh(getApplication(), byCode)
    }

    fun setFavoriteStyle(code: String, style: FavoriteStyle) {
        prefs.setFavoriteStyle(code, style)
        _styles.update { it + (code to style) }
        StopWidgets.refresh(getApplication(), byCode)
    }

    // ---------- Posizione ----------

    /** Legge la posizione; richiede il permesso già concesso. */
    fun locate() {
        if (_location.value.locating) return
        _location.update { it.copy(locating = true, failed = false) }
        viewModelScope.launch {
            val loc = currentLocation(getApplication())
            if (loc != null) lastFix = SystemClock.elapsedRealtime()
            _location.update {
                LocationState(loc?.let { l -> LatLon(l.latitude, l.longitude) } ?: it.position, failed = loc == null)
            }
        }
    }

    /** Come [locate], ma non riaccende il GPS se la posizione è recente. */
    fun refreshLocation() {
        if (_location.value.position == null || SystemClock.elapsedRealtime() - lastFix > 60_000) locate()
    }

    private var lastFix = 0L

    // ---------- Ricerca ----------

    /** Fermate che rispettano testo e filtri; senza testo sono ordinate per distanza da [from], o per nome. */
    fun search(query: String, filter: StopFilter = StopFilter(), from: LatLon? = null): List<Stop> {
        val q = normalize(query.trim())
        val all = _stops.value.filter(filter::matches)
        if (q.isEmpty()) return if (from != null) sortByDistance(all, from) else all.sortedBy { it.searchKey }
        val tokens = q.split(Regex("\\s+"))
        val byCodePrefix = all.filter { it.code.startsWith(q, ignoreCase = true) }
        val byName = all.filter { s -> tokens.all { s.searchKey.contains(it) } }
            .sortedBy { s -> if (s.searchKey.startsWith(q)) 0 else 1 }
        return (byCodePrefix + byName).distinctBy { it.code }
    }

    // ---------- Vicine ----------

    fun nearby(from: LatLon): List<Stop> = sortByDistance(_stops.value, from).take(40)

    private fun sortByDistance(stops: List<Stop>, from: LatLon): List<Stop> =
        stops.map { it to (it.distanceFrom(from) ?: Double.MAX_VALUE) }.sortedBy { it.second }.map { it.first }

    // ---------- Impostazioni / aggiornamento ----------

    private fun readSettings() = SettingsState(
        favoriteDistance = prefs.favoriteDistance,
        autoUpdate = prefs.autoUpdate,
        wifiOnly = prefs.wifiOnly,
        contact = prefs.contact,
        lastCheckMillis = prefs.lastCheckMillis,
        lastUpdateMillis = prefs.lastUpdateMillis,
    )

    fun setFavoriteDistance(v: Boolean) { prefs.favoriteDistance = v; _settings.value = readSettings() }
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
