package app.busstops.fvg

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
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
                    val openStop = openCode?.let { c -> stops.firstOrNull { it.code == c } }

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
                                when (tab) {
                                    Tab.Favorites -> FavoritesScreen(vm, open)
                                    Tab.Nearby -> NearbyScreen(vm, open)
                                    Tab.Search -> SearchScreen(vm, open)
                                    Tab.Settings -> SettingsScreen(vm)
                                }
                                FloatingToolbar(
                                    selected = tab,
                                    onSelect = { tab = it },
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .navigationBarsPadding()
                                        .padding(bottom = 16.dp),
                                )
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
