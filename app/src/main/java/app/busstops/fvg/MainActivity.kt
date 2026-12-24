package app.busstops.fvg

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import app.busstops.fvg.ui.AppLayout
import app.busstops.fvg.ui.BusStopsTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            BusStopsTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppLayout(vm)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Prima apertura del giorno → controlla se i dati delle fermate sono cambiati.
        vm.maybeAutoUpdate()
    }
}
