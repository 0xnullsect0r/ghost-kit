package dev.nullsect0r.ghostkit.car

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.text.SpannableString
import android.text.Spanned
import androidx.car.app.CarAppService
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarLocation
import androidx.car.app.model.Distance
import androidx.car.app.model.DistanceSpan
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Metadata
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Place
import androidx.car.app.model.PlaceListMapTemplate
import androidx.car.app.model.PlaceMarker
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.validation.HostValidator
import androidx.lifecycle.lifecycleScope
import dev.nullsect0r.blindspot.core.geo.Geo
import dev.nullsect0r.ghostkit.R
import dev.nullsect0r.ghostkit.core.memory.Pin
import dev.nullsect0r.ghostkit.core.memory.PinKind
import dev.nullsect0r.ghostkit.graph
import dev.nullsect0r.ghostkit.service.Notifier
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

/**
 * Ghost Kit's small Android Auto app (PLAN §5.5, play flavour): a POI list and map of recent pins, nearest first, with
 * one action, "Navigate" (the car's navigation app; Blindspot when it is the default). Read-only; no driving input.
 */
class GhostKitCarAppService : CarAppService() {
    override fun createHostValidator(): HostValidator =
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
        else HostValidator.Builder(this).addAllowedHosts(androidx.car.app.R.array.hosts_allowlist_sample).build()

    override fun onCreateSession(): Session = object : Session() {
        override fun onCreateScreen(intent: Intent): Screen = PinsScreen(carContext)
    }
}

class PinsScreen(car: CarContext) : Screen(car) {
    init {
        @OptIn(kotlinx.coroutines.FlowPreview::class)
        lifecycleScope.launch { combine(car.graph.memory.pins, car.graph.scanner.state) { a, _ -> a }.debounce(2000).collect { invalidate() } }
    }

    override fun onGetTemplate(): Template {
        val g = carContext.graph
        val here = g.scanner.location.here
        val pins = g.memory.pins.value.values
            .sortedWith(compareBy<Pin> { p -> here?.let { Geo.distance(it, p.pos) } ?: 0.0 }.thenByDescending { it.lastSeen })
            .take(6)
        val list = ItemList.Builder().setNoItemsMessage(carContext.getString(R.string.car_no_pins))
        pins.forEach { p -> list.addItem(row(p, here)) }
        val strip = ActionStrip.Builder().addAction(Action.Builder().setTitle(carContext.getString(R.string.car_refresh)).setOnClickListener { invalidate() }.build()).build()
        // The map template insists on a distance for every place row; with no location fix there is none, so the
        // pins are a plain list until one arrives (building the map template then would crash the car screen).
        if (here == null && pins.isNotEmpty()) return ListTemplate.Builder()
            .setTitle(carContext.getString(R.string.app_name))
            .setHeaderAction(Action.APP_ICON)
            .setSingleList(list.build())
            .setActionStrip(strip)
            .build()
        return PlaceListMapTemplate.Builder()
            .setTitle(carContext.getString(R.string.app_name))
            .setHeaderAction(Action.APP_ICON)
            .setItemList(list.build())
            .setCurrentLocationEnabled(here != null)
            .setActionStrip(strip)
            .build()
    }

    private fun row(p: Pin, here: dev.nullsect0r.blindspot.core.geo.LatLon?): Row {
        val title = SpannableString("  " + p.vendor.ifEmpty { carContext.getString(Notifier.categoryName(p.category)) })
        if (here != null) {
            val m = Geo.distance(here, p.pos)
            title.setSpan(DistanceSpan.create(Distance.create(if (m >= 1000) m / 1000 else m, if (m >= 1000) Distance.UNIT_KILOMETERS else Distance.UNIT_METERS)), 0, 1, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
        }
        val ago = ((System.currentTimeMillis() - p.lastSeen) / 60_000).toInt()
        val row = Row.Builder()
            .setTitle(title)
            .addText(carContext.getString(if (p.kind == PinKind.FIXED) R.string.car_fixed else R.string.car_sighting, carContext.getString(Notifier.categoryName(p.category)), ago))
            .setOnClickListener { screenManager.push(PinDetail(carContext, p)) }
        if (here != null) row.setMetadata(Metadata.Builder().setPlace(Place.Builder(CarLocation.create(p.lat, p.lon)).setMarker(PlaceMarker.Builder().build()).build()).build())
        return row.build()
    }
}

class PinDetail(car: CarContext, private val p: Pin) : Screen(car) {
    override fun onGetTemplate(): Template {
        val pane = Pane.Builder()
            .addRow(Row.Builder().setTitle(carContext.getString(Notifier.categoryName(p.category))).addText(carContext.resources.getQuantityString(R.plurals.car_seen, p.detectionCount, p.detectionCount)).build())
            .addAction(Action.Builder().setTitle(carContext.getString(R.string.car_navigate)).setFlags(Action.FLAG_PRIMARY).setOnClickListener {
                // The car's navigation app; a geo: URI with the place. (Blindspot, when it is the default, avoids pins.)
                runCatching { carContext.startCarApp(Intent(CarContext.ACTION_NAVIGATE, Uri.parse("geo:${p.lat},${p.lon}"))) }
            }.build())
            .build()
        return PaneTemplate.Builder(pane).setTitle(p.vendor.ifEmpty { carContext.getString(R.string.app_name) }).setHeaderAction(Action.BACK).build()
    }

}
