package app.busstops.fvg.ui

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import app.busstops.fvg.R
import app.busstops.fvg.data.Stop
import app.busstops.fvg.data.StopLink

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StopWebScreen(
    stop: Stop,
    name: String,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit,
    /** Larghezza del pannello. */
    width: Dp,
    /** Vero se accanto è visibile l'elenco: il pulsante chiude il pannello invece di tornare indietro. */
    besideList: Boolean = false,
) {
    val context = LocalContext.current
    var webView by remember { mutableStateOf<WebView?>(null) }
    var loading by remember { mutableStateOf(true) }

    var shown by remember { mutableStateOf(false) } // la pagina è comparsa, anche se non ancora completa
    var loadedOnce by remember { mutableStateOf(false) }
    val pullSource = remember { PullSource.PageTop { webView } }
    fun reload() {
        val page = webView ?: return
        loading = true
        page.reload()
    }

    var canGoBack by remember { mutableStateOf(false) }

    // Prima si torna indietro tra le pagine visitate, poi si chiude la fermata con l'anteprima dell'elenco.
    val back = rememberBackPreview(enabled = !canGoBack, animateExit = false, onBack = onBack)
    BackHandler(canGoBack && LocalBackEnabled.current) { webView?.goBack() }
    DisposableEffect(Unit) { onDispose { webView?.destroy() } }

    Column(Modifier.fillMaxSize().backPreview(back).background(MaterialTheme.colorScheme.background)) {
        // Accanto ai pulsanti il titolo può non starci, con il testo ingrandito: allora va sotto.
        val besideButtons = width - 48.dp * 5
        val titleBelow = besideButtons < with(LocalDensity.current) { 100.sp.toDp() }
        TopAppBar(
            // Il nome può andare su due righe: con il testo ingrandito serve più spazio.
            expandedHeight = maxOf(TopAppBarDefaults.TopAppBarExpandedHeight, with(LocalDensity.current) { 60.sp.toDp() }),
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    if (besideList) Icon(Icons.Filled.Close, "Chiudi")
                    else Icon(Icons.AutoMirrored.Filled.ArrowBack, "Indietro")
                }
            },
            title = {
                if (!titleBelow) StopTitle(name, stop.code, maxLines = 2)
            },
            actions = {
                IconButton(onClick = ::reload) { Icon(Icons.Filled.Refresh, "Aggiorna") }
                IconButton(onClick = { shareStops(context, listOf(stop)) }) { Icon(Icons.Filled.Share, "Condividi la fermata") }
                if (stop.hasPosition) {
                    IconButton(onClick = { openInMaps(context, stop) }) {
                        Icon(painterResource(R.drawable.ic_directions), "Raggiungi la fermata")
                    }
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        if (isFavorite) "Rimuovi dai preferiti" else "Aggiungi ai preferiti",
                        tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
        if (titleBelow) {
            Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).padding(start = 16.dp, end = 16.dp, bottom = 10.dp)) {
                StopTitle(name, stop.code, maxLines = 3)
            }
        }
        val lines = stop.lineLabels
        if (lines.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (lines.size == 1) "Linea" else "Linee",
                    Modifier.padding(end = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                lines.forEach { LineBadge(it) }
            }
        }
        Box(Modifier.fillMaxSize().navigationBarsPadding()) {
            PullToRefresh(
                pullSource,
                busy = loading,
                label = "Aggiorno gli orari",
                onRefresh = ::reload,
                show = loading && loadedOnce,
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) { loading = true }
                                override fun onPageCommitVisible(view: WebView?, url: String?) { shown = true }
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    loading = false
                                    shown = true
                                    loadedOnce = true
                                }
                                override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                                    canGoBack = view.canGoBack()
                                }
                            }
                            loadUrl(StopLink.url(stop.code))
                            webView = this
                        }
                    },
                )
            }
            if (!shown) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
                    BusLoading("Carico gli orari")
                }
            }
        }
    }
}

@Composable
private fun StopTitle(name: String, code: String, maxLines: Int) {
    Column {
        Text(name, maxLines = maxLines, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
        Text(
            "Fermata $code",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
        )
    }
}
