package app.busstops.fvg.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Point
import android.view.MotionEvent
import android.graphics.Canvas as AndroidCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.VectorPainter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.busstops.fvg.BuildConfig
import app.busstops.fvg.data.LatLon
import app.busstops.fvg.data.Mode
import app.busstops.fvg.data.Stop
import kotlinx.coroutines.delay
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.Projection
import org.osmdroid.views.overlay.Overlay
import java.io.File
import kotlin.math.hypot

/** Punto della mappa inquadrato, conservato quando si lascia la schermata. */
private class MapCamera(var lat: Double, var lon: Double, var zoom: Double, /** Già spostata dall'utente o dall'app. */ var chosen: Boolean) {
    companion object {
        /** Tutto il Friuli Venezia Giulia. */
        fun region() = MapCamera(46.05, 13.2, 8.6, chosen = false)

        val Saver = listSaver<MapCamera, Any>(
            save = { listOf(it.lat, it.lon, it.zoom, it.chosen) },
            restore = { MapCamera(it[0] as Double, it[1] as Double, it[2] as Double, it[3] as Boolean) },
        )
    }
}

/**
 * Mappa OpenStreetMap con le fermate [stops]. Toccandone una compare un riquadro con [stopCard].
 * Quando [frame] cambia, e non è null, la mappa inquadra tutte le fermate.
 * Se [focus] è il codice di una fermata la mostra da vicino, con il riquadro aperto, e chiama [onFocused].
 */
@Composable
fun StopsMap(
    stops: List<Stop>,
    frame: Any?,
    position: LatLon?,
    focus: String?,
    onFocused: () -> Unit,
    onLocate: () -> Unit,
    stopCard: @Composable (Stop) -> Unit,
) {
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    val dark = isSystemInDarkTheme()
    val camera = rememberSaveable(saver = MapCamera.Saver) { MapCamera.region() }
    var framed by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedCode by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = remember(selectedCode, stops) { stops.find { it.code == selectedCode } }
    var goToPosition by remember { mutableStateOf(false) }

    val overlay = rememberStopsOverlay(LocalDensity.current, MaterialTheme.colorScheme)
    val map = remember { createMap(context, camera) }
    remember(overlay) { map.overlays.removeAll { it is StopsOverlay }; map.overlays.add(overlay) }
    overlay.onTouch = { camera.chosen = true }
    overlay.onTap = { cluster ->
        when {
            cluster == null -> selectedCode = null
            cluster.stops.size == 1 -> {
                selectedCode = cluster.stops[0].code
                map.keepAboveCard(cluster)
            }
            else -> map.show(cluster.stops, animated = true)
        }
    }

    LaunchedEffect(stops, position, selected, overlay) {
        overlay.stops = stops
        overlay.position = position
        overlay.selected = selected
        map.invalidate()
    }
    LaunchedEffect(dark) {
        map.overlayManager.tilesOverlay.setColorFilter(if (dark) DARK_MAP else null)
    }
    LaunchedEffect(focus, stops) {
        val stop = stops.find { it.code == focus && it.hasPosition } ?: return@LaunchedEffect
        selectedCode = stop.code
        camera.chosen = true
        map.whenReady { showStop(stop) }
        onFocused()
    }
    // Alla prima apertura parte dalla posizione, se è nota; poi solo toccando il pulsante.
    LaunchedEffect(position, goToPosition) {
        if (position != null && (goToPosition || (!camera.chosen && frame == null && focus == null))) {
            map.whenReady { controller.animateTo(GeoPoint(position.lat, position.lon), 16.0, 600L) }
            goToPosition = false
            camera.chosen = true
        }
    }
    LaunchedEffect(frame, stops.isEmpty()) {
        if (frame != null && focus == null && frame.toString() != framed && stops.isNotEmpty()) {
            delay(400) // mentre si scrive aspetta la fine della parola
            map.show(stops, animated = false)
            camera.chosen = true
        }
        framed = frame?.toString()
    }
    LifecycleResumeEffect(map) {
        map.onResume()
        onPauseOrDispose { map.onPause() }
    }

    Box(Modifier.fillMaxSize().padding(top = 4.dp).clipToBounds()) {
        AndroidView(factory = { map }, modifier = Modifier.fillMaxSize(), onRelease = { it.onDetach() })
        Text(
            "© OpenStreetMap contributors",
            Modifier
                .align(Alignment.TopStart)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f), RoundedCornerShape(bottomEnd = 8.dp))
                .clickable { uri.openUri("https://www.openstreetmap.org/copyright") }
                .padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
        )
        SmallFloatingActionButton(
            onClick = { goToPosition = true; onLocate() },
            modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
        ) { Icon(Icons.Filled.MyLocation, "Vai alla mia posizione") }
        if (selected != null) {
            Surface(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(listBottomPadding())
                    .padding(horizontal = 12.dp)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                shadowElevation = 8.dp,
            ) { stopCard(selected) }
        }
    }
}

private fun createMap(context: Context, camera: MapCamera): MapView {
    Configuration.getInstance().apply {
        userAgentValue = "FermateFVG/${BuildConfig.VERSION_NAME}"
        osmdroidBasePath = File(context.cacheDir, "osmdroid")
        osmdroidTileCache = File(osmdroidBasePath, "tiles")
        tileFileSystemCacheMaxBytes = 60L * 1024 * 1024
        tileFileSystemCacheTrimBytes = 40L * 1024 * 1024
    }
    return MapView(context).apply {
        setTileSource(TileSourceFactory.MAPNIK)
        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
        setMultiTouchControls(true)
        isTilesScaledToDpi = true
        minZoomLevel = 7.0
        maxZoomLevel = 19.0
        controller.setZoom(camera.zoom)
        controller.setCenter(GeoPoint(camera.lat, camera.lon))
        addMapListener(object : MapListener {
            override fun onScroll(event: ScrollEvent?) = remember()
            override fun onZoom(event: ZoomEvent?) = remember()
            private fun remember(): Boolean {
                camera.lat = mapCenter.latitude
                camera.lon = mapCenter.longitude
                camera.zoom = zoomLevelDouble
                return false
            }
        })
    }
}

private fun MapView.whenReady(action: MapView.() -> Unit) {
    if (isLayoutOccurred) action() else addOnFirstLayoutListener { _, _, _, _, _ -> action() }
}

private const val TOOLBAR_DP = 72

/** Inquadra le fermate, con un po' di margine. */
private fun MapView.show(stops: List<Stop>, animated: Boolean) {
    val points = stops.filter { it.hasPosition }.map { GeoPoint(it.lat, it.lon) }
    if (points.isEmpty()) return
    whenReady {
        val dp = resources.displayMetrics.density
        val border = 48 * dp
        // Più spazio in basso, dove c'è la toolbar: si allarga il riquadro verso sud.
        val box = BoundingBox.fromGeoPointsSafe(points).apply {
            val visible = (height - 2 * border - TOOLBAR_DP * dp).coerceAtLeast(border)
            latSouth -= latitudeSpan * TOOLBAR_DP * dp / visible
        }
        zoomToBoundingBox(box, animated, border.toInt(), 17.0, 600L)
    }
}

/** Una fermata da vicino, nella parte alta della mappa per lasciare spazio al riquadro. */
private fun MapView.showStop(stop: Stop) {
    controller.stopAnimation(false)
    controller.setZoom(17.0)
    controller.setCenter(GeoPoint(stop.lat, stop.lon))
    controller.setCenter(projection.fromPixels(width / 2, height / 2 + (height * 0.15).toInt()))
}

/** Se la fermata è in basso sposta la mappa, così il riquadro non la copre. */
private fun MapView.keepAboveCard(cluster: StopCluster) {
    val y = projection.toPixels(GeoPoint(cluster.lat, cluster.lon), null).y
    val shift = y - (height * 0.35).toInt()
    if (y > height * 0.45) controller.animateTo(projection.fromPixels(width / 2, height / 2 + shift))
}

/** Mappa scura: chiari e scuri invertiti mantenendo le tinte, così il mare resta blu. */
private val DARK_MAP = ColorMatrixColorFilter(
    floatArrayOf(
        0.574f, -1.43f, -0.144f, 0f, 255f,
        -0.426f, -0.43f, -0.144f, 0f, 255f,
        -0.426f, -1.43f, 0.856f, 0f, 255f,
        0f, 0f, 0f, 1f, 0f,
    ),
)

// ---------------- Disegno delle fermate ----------------

/** Colori e simboli seguono il tema dell'app: si ricrea solo se il tema cambia. */
@Composable
private fun rememberStopsOverlay(density: Density, colors: ColorScheme): StopsOverlay {
    val painters = Mode.entries.associateWith { rememberVectorPainter(it.icon) }
    return remember(density, colors) {
        val icons = painters.mapValues { (_, p) -> p.toBitmap(density, 18f, colors.onPrimary) }
        StopsOverlay(density.density, icons, colors)
    }
}

private fun VectorPainter.toBitmap(density: Density, sizeDp: Float, tint: Color): Bitmap {
    val px = (sizeDp * density.density).toInt()
    val image = ImageBitmap(px, px)
    val size = Size(px.toFloat(), px.toFloat())
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(image), size) {
        draw(size, colorFilter = ColorFilter.tint(tint))
    }
    return image.asAndroidBitmap()
}

private class StopsOverlay(
    private val dp: Float,
    private val icons: Map<Mode, Bitmap>,
    colors: ColorScheme,
) : Overlay() {
    var stops: List<Stop> = emptyList()
        set(value) {
            if (field !== value) clusters = null
            field = value
        }
    var selected: Stop? = null
    var position: LatLon? = null
    var onTap: (StopCluster?) -> Unit = {}
    var onTouch: () -> Unit = {}

    private var clusters: List<StopCluster>? = null
    private var clusterZoom = 0

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.onPrimaryContainer.toArgb()
        textSize = 13 * dp
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val border = Color.White.toArgb()
    private val stopColor = colors.primary.toArgb()
    private val clusterColor = colors.primaryContainer.toArgb()
    private val selectedColor = colors.tertiary.toArgb()
    private val positionColor = colors.secondary.toArgb()
    private val point = Point()
    private val geo = GeoPoint(0.0, 0.0)

    private fun clustersAt(zoom: Int): List<StopCluster> {
        clusters?.takeIf { clusterZoom == zoom }?.let { return it }
        clusterZoom = zoom
        return clusterStops(stops, zoom).also { clusters = it }
    }

    private fun Projection.place(lat: Double, lon: Double): Point {
        geo.setCoords(lat, lon)
        return toPixels(geo, point)
    }

    override fun draw(canvas: AndroidCanvas, projection: Projection) {
        val zoom = projection.zoomLevel
        val margin = (30 * dp).toInt()
        val screen = android.graphics.Rect(projection.intrinsicScreenRect).apply { inset(-margin, -margin) }
        for (c in clustersAt(zoom.toInt())) {
            val p = projection.place(c.lat, c.lon)
            if (!screen.contains(p.x, p.y)) continue
            val x = p.x.toFloat()
            val y = p.y.toFloat()
            when {
                c.stops.size > 1 -> {
                    circle(canvas, x, y, radius(c, zoom), clusterColor)
                    canvas.drawText("${c.stops.size}", x, y - (text.ascent() + text.descent()) / 2, text)
                }
                c.stops[0].code != selected?.code -> stop(canvas, x, y, c.stops[0], zoom, stopColor)
            }
        }
        // La fermata scelta e la posizione stanno sopra le altre.
        selected?.takeIf { it.hasPosition }?.let {
            val p = projection.place(it.lat, it.lon)
            stop(canvas, p.x.toFloat(), p.y.toFloat(), it, 19.0, selectedColor)
        }
        position?.let {
            val p = projection.place(it.lat, it.lon)
            circle(canvas, p.x.toFloat(), p.y.toFloat(), 8 * dp, positionColor)
        }
    }

    /** Da lontano una fermata è un punto, da vicino ha l'icona del mezzo. */
    private fun radius(c: StopCluster, zoom: Double) = when {
        c.stops.size >= 100 -> 22 * dp
        c.stops.size > 1 -> 17 * dp
        zoom >= 14 -> 14 * dp
        else -> 6 * dp
    }

    private fun stop(canvas: AndroidCanvas, x: Float, y: Float, stop: Stop, zoom: Double, color: Int) {
        if (zoom < 14) return circle(canvas, x, y, 6 * dp, color)
        circle(canvas, x, y, 14 * dp, color)
        icons.getValue(stop.mode).let { canvas.drawBitmap(it, x - it.width / 2f, y - it.height / 2f, null) }
    }

    private fun circle(canvas: AndroidCanvas, x: Float, y: Float, radius: Float, color: Int) {
        fill.color = border
        canvas.drawCircle(x, y, radius + 1.5f * dp, fill)
        fill.color = color
        canvas.drawCircle(x, y, radius, fill)
    }

    override fun onTouchEvent(e: MotionEvent, map: MapView): Boolean {
        onTouch()
        return false
    }

    override fun onSingleTapConfirmed(e: MotionEvent, map: MapView): Boolean {
        val projection = map.projection
        val hit = clustersAt(projection.zoomLevel.toInt())
            .map {
                val p = projection.place(it.lat, it.lon)
                it to hypot(p.x - e.x, p.y - e.y)
            }
            .filter { (_, distance) -> distance <= 24 * dp }
            .minByOrNull { (_, distance) -> distance }
        onTap(hit?.first)
        return true
    }
}
