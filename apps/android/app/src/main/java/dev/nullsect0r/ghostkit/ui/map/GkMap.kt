package dev.nullsect0r.ghostkit.ui.map

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.nullsect0r.blindspot.core.geo.Geo
import dev.nullsect0r.blindspot.core.geo.LatLon
import dev.nullsect0r.blindspot.core.model.Camera
import dev.nullsect0r.ghostkit.core.Category
import dev.nullsect0r.ghostkit.core.memory.LearnedSpot
import dev.nullsect0r.ghostkit.core.memory.Pin
import dev.nullsect0r.ghostkit.core.memory.PinKind
import dev.nullsect0r.ghostkit.core.memory.SpotState
import dev.nullsect0r.ghostkit.core.memory.TripLine
import dev.nullsect0r.ghostkit.ui.theme.Tokens
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression.*
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory.*
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon
import java.io.File

/** What the map shows (PLAN §5.2): the basemap packs, ALPR cameras, Ghost Kit pins, learned spots, your trips, you. */
data class MapLayers(
    val pmtiles: List<File> = emptyList(),
    val cameras: List<Camera> = emptyList(),
    val pins: List<Pin> = emptyList(),
    val spots: List<LearnedSpot> = emptyList(),
    val me: LatLon? = null,
    val showCameras: Boolean = true,
    val showPins: Boolean = true,
    val showSpots: Boolean = true,
    val trips: List<TripLine> = emptyList(),
    val showTrips: Boolean = false,
)

data class MapMoveTo(val p: LatLon, val zoom: Double, val id: Long = System.nanoTime())

private const val SRC_CAM = "cams"
private const val SRC_PINS = "pins"
private const val SRC_SPOTS = "spots"
private const val SRC_ME = "me"
private const val SRC_TRIPS = "trips"

@Composable
fun GkMap(
    layers: MapLayers,
    move: MapMoveTo?,
    nowMs: Long,
    modifier: Modifier = Modifier,
    onPin: (Pin) -> Unit = {},
    onCamera: (Camera) -> Unit = {},
    onSpot: (LearnedSpot) -> Unit = {},
) {
    val ctx = LocalContext.current
    val density = LocalDensity.current.density
    val owner = LocalLifecycleOwner.current
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    val pinTap by rememberUpdatedState(onPin)
    val camTap by rememberUpdatedState(onCamera)
    val spotTap by rememberUpdatedState(onSpot)
    val byId = remember { HashMap<String, Any>() }

    val view = remember {
        MapLibre.getInstance(ctx.applicationContext)
        MapView(ctx, MapLibreMapOptions.createFromAttributes(ctx).attributionEnabled(false).logoEnabled(false).compassEnabled(false)).apply {
            onCreate(null)
            getMapAsync { m ->
                m.uiSettings.isTiltGesturesEnabled = false
                m.addOnMapClickListener { ll ->
                    val pt = m.projection.toScreenLocation(ll)
                    val box = android.graphics.RectF(pt.x - 20 * density, pt.y - 20 * density, pt.x + 20 * density, pt.y + 20 * density)
                    if (m.queryRenderedFeatures(box, "cam-cluster").isNotEmpty()) {
                        m.animateCamera(CameraUpdateFactory.newLatLngZoom(ll, m.cameraPosition.zoom + 2), 300); return@addOnMapClickListener true
                    }
                    for (layer in listOf("pin-icon", "cam-icon")) {
                        m.queryRenderedFeatures(box, layer).firstOrNull()?.getStringProperty("id")?.let { id ->
                            when (val o = byId[id]) { is Pin -> pinTap(o); is Camera -> camTap(o) }
                            return@addOnMapClickListener true
                        }
                    }
                    val p = LatLon(ll.latitude, ll.longitude)
                    (byId.values.filterIsInstance<LearnedSpot>().firstOrNull { Geo.distance(it.pos, p) <= it.radiusM })?.let { spotTap(it); return@addOnMapClickListener true }
                    false
                }
                m.cameraPosition = CameraPosition.Builder().target(LatLng(39.5, -98.35)).zoom(3.5).build()
                map = m
            }
        }
    }
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_START -> view.onStart()
                Lifecycle.Event.ON_RESUME -> view.onResume()
                Lifecycle.Event.ON_PAUSE -> view.onPause()
                Lifecycle.Event.ON_STOP -> view.onStop()
                else -> {}
            }
        }
        owner.lifecycle.addObserver(obs)
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) view.onStart()
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) view.onResume()
        onDispose { owner.lifecycle.removeObserver(obs); view.onPause(); view.onStop(); view.onDestroy() }
    }

    LaunchedEffect(map, layers.pmtiles.map { it.path }) {
        val m = map ?: return@LaunchedEffect
        style = null
        val json = if (layers.pmtiles.isEmpty()) MapStyles.empty() else MapStyles.build(layers.pmtiles)
        m.setStyle(Style.Builder().fromJson(json)) { s -> addOverlays(s, density); style = s }
    }

    LaunchedEffect(style, layers.cameras, layers.showCameras) {
        val s = style ?: return@LaunchedEffect
        byId.values.removeAll { it is Camera }
        val feats = if (!layers.showCameras) emptyList() else layers.cameras.map { c ->
            byId[c.id] = c
            Feature.fromGeometry(Point.fromLngLat(c.lon, c.lat)).apply { addStringProperty("id", c.id) }
        }
        s.getSourceAs<GeoJsonSource>(SRC_CAM)?.setGeoJson(FeatureCollection.fromFeatures(feats))
    }

    LaunchedEffect(style, layers.pins, layers.showPins, nowMs / 60_000) {
        val s = style ?: return@LaunchedEffect
        byId.values.removeAll { it is Pin }
        val feats = if (!layers.showPins) emptyList() else layers.pins.map { p ->
            byId[p.id] = p
            val icon = "pin-${p.category.name}-${p.kind == PinKind.FIXED && p.confirmed}"
            if (s.getImage(icon) == null) s.addImage(icon, MapIcons.pin(density, p.category, p.kind == PinKind.FIXED && p.confirmed).at(density))
            // Fades as it nears expiry: full for the first 5 days, down to 45% at the end.
            val left = p.expiresAt?.let { (it - nowMs).coerceAtLeast(0) / 86_400_000.0 } ?: 7.0
            Feature.fromGeometry(Point.fromLngLat(p.lon, p.lat)).apply {
                addStringProperty("id", p.id); addStringProperty("icon", icon)
                addNumberProperty("o", (0.45 + 0.55 * (left / 2.0).coerceAtMost(1.0)))
            }
        }
        s.getSourceAs<GeoJsonSource>(SRC_PINS)?.setGeoJson(FeatureCollection.fromFeatures(feats))
    }

    LaunchedEffect(style, layers.spots, layers.showSpots) {
        val s = style ?: return@LaunchedEffect
        byId.values.removeAll { it is LearnedSpot }
        val shown = if (!layers.showSpots) emptyList() else layers.spots.filter { it.state == SpotState.MUTED || it.state == SpotState.CONFIRMED }
        val feats = shown.map { sp ->
            byId[sp.id] = sp
            Feature.fromGeometry(Polygon.fromLngLats(listOf(circle(sp.pos, sp.radiusM)))).apply { addBooleanProperty("muted", sp.state == SpotState.MUTED) }
        }
        s.getSourceAs<GeoJsonSource>(SRC_SPOTS)?.setGeoJson(FeatureCollection.fromFeatures(feats))
    }

    LaunchedEffect(style, layers.trips, layers.showTrips) {
        val s = style ?: return@LaunchedEffect
        val feats = if (!layers.showTrips) emptyList() else layers.trips.map { t ->
            Feature.fromGeometry(LineString.fromLngLats(t.points.map { Point.fromLngLat(it.lon, it.lat) }))
        }
        s.getSourceAs<GeoJsonSource>(SRC_TRIPS)?.setGeoJson(FeatureCollection.fromFeatures(feats))
    }

    LaunchedEffect(style, layers.me) {
        val s = style ?: return@LaunchedEffect
        val me = layers.me
        s.getSourceAs<GeoJsonSource>(SRC_ME)?.setGeoJson(FeatureCollection.fromFeatures(listOfNotNull(me?.let { Feature.fromGeometry(Point.fromLngLat(it.lon, it.lat)) })))
    }

    var applied by remember { mutableStateOf<MapMoveTo?>(null) }
    LaunchedEffect(map, move, style != null) {
        val m = map ?: return@LaunchedEffect
        if (style == null || move == null || move === applied) return@LaunchedEffect
        applied = move
        m.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(move.p.lat, move.p.lon), move.zoom), 300)
    }

    AndroidView({ view }, modifier)
}

private fun circle(c: LatLon, r: Double): List<Point> = (0..48).map { i -> Geo.destination(c, i * 7.5, r).let { Point.fromLngLat(it.lon, it.lat) } }

private fun c(color: androidx.compose.ui.graphics.Color) = color.toArgb()
private fun Bitmap.at(d: Float): Bitmap = apply { density = (d * android.util.DisplayMetrics.DENSITY_DEFAULT).toInt() }

private fun addOverlays(s: Style, d: Float) {
    val t = Tokens
    s.addImage("cam", MapIcons.camera(d).at(d))
    s.addImage("me", MapIcons.me(d).at(d))

    // Your trips: a thin, quiet line under everything else.
    s.addSource(GeoJsonSource(SRC_TRIPS))
    s.addLayer(LineLayer("trip-line", SRC_TRIPS).withProperties(lineColor(c(t.paper)), lineOpacity(0.45f), lineWidth(1.5f),
        lineJoin(org.maplibre.android.style.layers.Property.LINE_JOIN_ROUND), lineCap(org.maplibre.android.style.layers.Property.LINE_CAP_ROUND)))

    // Learned spots: muted = a dashed grey ring, confirmed = an accent ring.
    s.addSource(GeoJsonSource(SRC_SPOTS))
    s.addLayer(FillLayer("spot-fill", SRC_SPOTS).withProperties(fillColor(switchCase(get("muted"), color(c(t.lineStrong)), color(c(t.accent)))), fillOpacity(0.12f)))
    s.addLayer(LineLayer("spot-line", SRC_SPOTS).withProperties(lineColor(switchCase(get("muted"), color(c(t.paper)), color(c(t.accentBright)))), lineWidth(1.5f), lineDasharray(arrayOf(3f, 2f))))

    s.addSource(GeoJsonSource(SRC_CAM, GeoJsonOptions().withCluster(true).withClusterMaxZoom(11).withClusterRadius(48)))
    s.addLayer(CircleLayer("cam-cluster", SRC_CAM).withFilter(has("point_count")).withProperties(
        circleColor(c(t.ink2)), circleStrokeColor(c(t.danger)),
        circleStrokeWidth(step(get("point_count"), literal(1.5f), stop(5, 2f), stop(20, 3f), stop(50, 4f))),
        circleRadius(step(get("point_count"), literal(13f), stop(5, 16f), stop(20, 20f), stop(50, 25f)))))
    s.addLayer(SymbolLayer("cam-count", SRC_CAM).withFilter(has("point_count")).withProperties(
        textField(toString(get("point_count_abbreviated"))), textFont(arrayOf("Noto Sans Medium")), textSize(12f), textColor(c(t.bone)), textAllowOverlap(true)))
    s.addLayer(SymbolLayer("cam-icon", SRC_CAM).withFilter(not(has("point_count"))).withProperties(iconImage("cam"), iconAllowOverlap(true), iconIgnorePlacement(true)))

    s.addSource(GeoJsonSource(SRC_PINS))
    s.addLayer(SymbolLayer("pin-icon", SRC_PINS).withProperties(iconImage(get("icon")), iconOpacity(get("o")), iconAllowOverlap(true), iconIgnorePlacement(true)))

    s.addSource(GeoJsonSource(SRC_ME))
    s.addLayer(SymbolLayer("me", SRC_ME).withProperties(iconImage("me"), iconAllowOverlap(true), iconIgnorePlacement(true)))
}
