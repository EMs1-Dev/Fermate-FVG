package app.busstops.fvg.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.busstops.fvg.AppViewModel
import app.busstops.fvg.Intro
import app.busstops.fvg.LaunchTarget
import app.busstops.fvg.data.Mode
import app.busstops.fvg.data.Stop
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

/**
 * Due pannelli affiancati quando ognuno ha spazio a sufficienza: tablet e pieghevoli aperti,
 * non i telefoni in orizzontale (troppo bassi). I pannelli sono due metà esatte, così sui
 * pieghevoli a libro il confine cade sulla cerniera.
 */
fun useTwoPanes(width: Dp, height: Dp): Boolean =
    height >= 480.dp && (width >= 840.dp || (width >= 720.dp && width > height))

/** Elenco con la toolbar e pagina della fermata: sopra l'elenco sui telefoni, accanto sugli schermi grandi. */
@Composable
fun AppLayout(vm: AppViewModel) {
    val startTab by vm.startTab.collectAsStateWithLifecycle()
    val tabOrder by vm.tabOrder.collectAsStateWithLifecycle()
    val intro by vm.intro.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val styles by vm.styles.collectAsStateWithLifecycle()
    val stops by vm.stops.collectAsStateWithLifecycle()
    val loaded by vm.loaded.collectAsStateWithLifecycle()

    // Se si arriva da una scorciatoia si parte già da lì, senza passare dalla schermata iniziale.
    val target by vm.target.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf((target as? LaunchTarget.OpenTab)?.tab ?: startTab ?: Tab.Favorites) }
    var openCode by rememberSaveable { mutableStateOf<String?>(null) }
    val openStop = openCode?.takeIf { loaded }?.let { remember(it, stops) { vm.stopToOpen(it) } }
    val focus = LocalFocusManager.current
    val open: (String) -> Unit = {
        focus.clearFocus()
        openCode = it
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
    ) {
        val twoPanes = useTwoPanes(maxWidth, maxHeight)
        val paneWidth = if (twoPanes) maxWidth / 2 else maxWidth
        val pane = Modifier.fillMaxHeight().width(paneWidth)

        LaunchedEffect(target) {
            when (val it = target) {
                is LaunchTarget.OpenTab -> {
                    focus.clearFocus()
                    tab = it.tab
                    if (!twoPanes) openCode = null
                }
                is LaunchTarget.OpenStop -> open(it.code)
                null -> return@LaunchedEffect
            }
            vm.targetOpened()
        }

        // L'elenco resta sempre composto: ricerca e scorrimento sopravvivono all'apertura di una
        // fermata, alla rotazione e all'apertura di un pieghevole.
        val covered = openStop != null && !twoPanes
        CompositionLocalProvider(LocalBackEnabled provides !covered) {
            ListPane(
                vm = vm,
                tab = tab,
                onTab = { tab = it },
                tabs = Tab.ordered(startTab ?: Tab.Favorites, tabOrder),
                intro = intro,
                onOpen = open,
                selectedCode = openCode.takeIf { twoPanes },
                modifier = pane.align(Alignment.CenterStart).hiddenBehindStop(covered),
            )
        }

        AnimatedContent(
            targetState = openStop,
            modifier = pane.align(Alignment.CenterEnd),
            transitionSpec = {
                when {
                    twoPanes -> fadeIn() togetherWith fadeOut()
                    targetState != null -> slideInHorizontally { it } togetherWith ExitTransition.None
                    else -> EnterTransition.None togetherWith slideOutHorizontally { it }
                }
            },
            contentKey = { it?.code },
            label = "stop",
        ) { stop ->
            when {
                stop != null -> Surface(Modifier.fillMaxSize(), color = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground) {
                    StopWebScreen(
                        stop = stop,
                        name = styles[stop.code]?.name ?: stop.name,
                        isFavorite = stop.code in favorites,
                        onToggleFavorite = { vm.toggleFavorite(stop.code) },
                        onBack = { openCode = null },
                        width = paneWidth,
                        besideList = twoPanes,
                    )
                }
                twoPanes -> EmptyState(
                    Mode.Bus.icon,
                    "Scegli una fermata",
                    "Toccala nell'elenco a sinistra: gli orari in tempo reale compaiono qui.",
                )
                else -> Box(Modifier.fillMaxSize())
            }
        }

        if (twoPanes) VerticalDivider(Modifier.align(Alignment.Center))
    }

    // Prima il banner di benvenuto o delle novità, poi la scelta.
    if (startTab == null && intro == Intro.None) {
        StartTabDialog(onChoose = {
            vm.setStartTab(it)
            tab = it
        })
    }
}

@Composable
private fun ListPane(
    vm: AppViewModel,
    tab: Tab,
    onTab: (Tab) -> Unit,
    tabs: List<Tab>,
    intro: Intro,
    onOpen: (String) -> Unit,
    selectedCode: String?,
    modifier: Modifier,
) {
    val pages = rememberSaveableStateHolder()
    val content = remember { HazeState() }
    val focus = LocalFocusManager.current

    // Scheda da cui si è aperta la mappa con il pulsante di una fermata: tornando indietro si torna lì.
    var mapOrigin by rememberSaveable { mutableStateOf<Tab?>(null) }
    var mapCode by rememberSaveable { mutableStateOf<String?>(null) }
    val showOnMap: (Stop) -> Unit = {
        focus.clearFocus() // chiude la tastiera della ricerca
        mapOrigin = tab
        mapCode = it.code
        onTab(Tab.Map)
    }
    fun closeMap() {
        mapOrigin = null
        mapCode = null
    }
    // La mappa si può lasciare anche con una scorciatoia: il ritorno alla scheda di partenza non vale più.
    LaunchedEffect(tab) { if (tab != Tab.Map) closeMap() }
    val back = rememberBackPreview(mapOrigin != null) {
        mapOrigin?.let(onTab)
        closeMap()
    }

    val leaving = Modifier.backPreview(back)

    Box(modifier) {
        Box(Modifier.fillMaxSize().hazeSource(content)) {
            // Durante il gesto indietro sotto la mappa si intravede la scheda di partenza.
            listOfNotNull(mapOrigin.takeIf { back.active }, tab).forEach { page ->
                key(page) {
                    // Nel ciclo niente chiamate @Composable condizionali: cambierebbero le chiavi dello stato salvato.
                    Box(Modifier.fillMaxSize().then(if (page == tab) leaving else Modifier)) {
                        pages.SaveableStateProvider(page.name) {
                            when (page) {
                                Tab.Favorites -> FavoritesScreen(vm, { onOpen(it.code) }, showOnMap, selectedCode)
                                Tab.Nearby -> NearbyScreen(vm, { onOpen(it.code) }, showOnMap, selectedCode)
                                Tab.Search -> SearchScreen(vm, { onOpen(it.code) }, onOpen, showOnMap, selectedCode)
                                Tab.Map -> MapScreen(vm, { onOpen(it.code) }, focus = mapCode, onFocused = { mapCode = null })
                                Tab.Settings -> SettingsScreen(vm)
                            }
                        }
                    }
                }
            }
        }
        BottomBlur(content, Modifier.align(Alignment.BottomCenter))
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Ricorda l'ultimo banner, così resta visibile mentre sparisce con l'animazione.
            var banner by remember { mutableStateOf(intro) }
            if (intro != Intro.None) banner = intro
            AnimatedVisibility(intro != Intro.None, Modifier.weight(1f, fill = false)) {
                val space = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                if (banner == Intro.Welcome) WelcomeBanner(vm::dismissIntro, space)
                else WhatsNewBanner(vm::dismissIntro, space)
            }
            FloatingToolbar(
                tabs,
                selected = tab,
                onSelect = {
                    if (it != tab) closeMap()
                    onTab(it)
                },
                behind = content,
            )
        }
    }
}

/** Mentre è coperto dalla fermata l'elenco non riceve il focus e non viene letto da TalkBack. */
@OptIn(ExperimentalComposeUiApi::class)
private fun Modifier.hiddenBehindStop(hidden: Boolean): Modifier =
    focusProperties { enter = { if (hidden) FocusRequester.Cancel else FocusRequester.Default } }
        .focusGroup()
        .then(if (hidden) Modifier.clearAndSetSemantics { } else Modifier)
