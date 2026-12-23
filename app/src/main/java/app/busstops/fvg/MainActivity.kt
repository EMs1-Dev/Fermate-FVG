package app.busstops.fvg

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.busstops.fvg.ui.BusStopsTheme
import app.busstops.fvg.ui.FavoritesScreen
import app.busstops.fvg.ui.FloatingToolbar
import app.busstops.fvg.ui.NearbyScreen
import app.busstops.fvg.ui.SearchScreen
import app.busstops.fvg.ui.SettingsScreen
import app.busstops.fvg.ui.StopWebScreen
import app.busstops.fvg.ui.Tab
import app.busstops.fvg.ui.WhatsNewBanner

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            BusStopsTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    var tab by rememberSaveable { mutableStateOf(Tab.Favorites) }
                    var openCode by rememberSaveable { mutableStateOf<String?>(null) }
                    val favorites by vm.favorites.collectAsStateWithLifecycle()
                    val stops by vm.stops.collectAsStateWithLifecycle()
                    val loaded by vm.loaded.collectAsStateWithLifecycle()
                    val showWhatsNew by vm.showWhatsNew.collectAsStateWithLifecycle()
                    // Conserva ricerca e scorrimento mentre è aperta una fermata o un'altra scheda.
                    val pages = rememberSaveableStateHolder()
                    val openStop = openCode?.takeIf { loaded }?.let { remember(it, stops) { vm.stopToOpen(it) } }

                    AnimatedContent(
                        targetState = openStop,
                        transitionSpec = {
                            if (targetState != null) slideInHorizontally { it } togetherWith fadeOut()
                            else fadeIn() togetherWith slideOutHorizontally { it }
                        },
                        contentKey = { it?.code },
                        label = "page",
                    ) { stop ->
                        if (stop != null) {
                            StopWebScreen(
                                stop = stop,
                                isFavorite = stop.code in favorites,
                                onToggleFavorite = { vm.toggleFavorite(stop.code) },
                                onBack = { openCode = null },
                            )
                        } else {
                            Box(Modifier.fillMaxSize()) {
                                val open: (app.busstops.fvg.data.Stop) -> Unit = { openCode = it.code }
                                pages.SaveableStateProvider(tab.name) {
                                    when (tab) {
                                        Tab.Favorites -> FavoritesScreen(vm, open)
                                        Tab.Nearby -> NearbyScreen(vm, open)
                                        Tab.Search -> SearchScreen(vm, open, onOpenCode = { openCode = it })
                                        Tab.Settings -> SettingsScreen(vm)
                                    }
                                }
                                Column(
                                    Modifier
                                        .align(Alignment.BottomCenter)
                                        .statusBarsPadding()
                                        .navigationBarsPadding()
                                        .padding(vertical = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    AnimatedVisibility(showWhatsNew, Modifier.weight(1f, fill = false)) {
                                        WhatsNewBanner(vm::dismissWhatsNew, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
                                    }
                                    FloatingToolbar(selected = tab, onSelect = { tab = it })
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Prima apertura del giorno → controlla se stops.txt è cambiato.
        vm.maybeAutoUpdate()
    }
}
