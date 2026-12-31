package app.busstops.fvg

import android.content.Intent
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
        // Dopo una rotazione o un ripristino la richiesta è già stata eseguita.
        if (savedInstanceState == null) vm.open(LaunchTarget.of(intent))
        setContent {
            BusStopsTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppLayout(vm)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        vm.open(LaunchTarget.of(intent))
    }

    override fun onResume() {
        super.onResume()
        // Prima apertura del giorno → controlla se i dati delle fermate sono cambiati.
        vm.maybeAutoUpdate()
    }
}
