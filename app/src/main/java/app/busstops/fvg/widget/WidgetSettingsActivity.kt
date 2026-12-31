package app.busstops.fvg.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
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
import app.busstops.fvg.AppViewModel
import app.busstops.fvg.MainActivity
import app.busstops.fvg.data.Stop
import app.busstops.fvg.data.WidgetStop
import app.busstops.fvg.data.WidgetStore
import app.busstops.fvg.ui.BusStopsTheme
import app.busstops.fvg.ui.WidgetSettingsScreen

/** Scelta delle fermate di un widget. La apre la schermata Home quando lo si aggiunge e poi dalle sue impostazioni. */
class WidgetSettingsActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        setResult(Activity.RESULT_CANCELED, result) // uscendo senza salvare un widget nuovo non viene aggiunto
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return finish()

        setContent {
            BusStopsTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    WidgetSettingsScreen(
                        vm = vm,
                        saved = StopWidgets.stops(this, id).map { it.code },
                        iconsOnly = StopWidgets.isIconsOnly(this, id),
                        onSave = {
                            save(id, it)
                            setResult(Activity.RESULT_OK, result)
                            finish()
                        },
                        onClose = ::finish,
                        onOpenApp = {
                            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            finish()
                        },
                    )
                }
            }
        }
    }

    private fun save(id: Int, stops: List<Stop>) {
        WidgetStore(this).setStops(id, stops.map(::WidgetStop))
        // Alla prima configurazione la schermata Home non chiede di disegnarlo: tocca a noi.
        StopWidgets.update(this, id)
    }
}
