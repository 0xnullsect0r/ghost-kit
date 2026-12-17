# Ghost Kit ↔ Blindspot link (on the phone, no network)

Both apps are signed with the same key. Ghost Kit declares the signature permission
`dev.nullsect0r.ghostkit.permission.LINK`; Blindspot holds it with
`<uses-permission android:name="dev.nullsect0r.ghostkit.permission.LINK" />` and
`<queries><package android:name="dev.nullsect0r.ghostkit" /></queries>`. Any other app is refused (checked:
`adb shell content call` gets a SecurityException).

## 1. Pins (Ghost Kit → Blindspot)

Provider authority `dev.nullsect0r.ghostkit.pins`, read-only, guarded by the permission.

- `contentResolver.call(Uri.parse("content://dev.nullsect0r.ghostkit.pins"), "pins", null, null)` returns a Bundle
  with `geojson`: the pin feed (`pin-feed.md`).
- `query(content://dev.nullsect0r.ghostkit.pins/pins)` returns one row with the same `geojson` column.
- Register a ContentObserver on `content://dev.nullsect0r.ghostkit.pins/pins`: Ghost Kit notifies it whenever pins
  change.

Blindspot parses it with its own `CameraFeed.parse` (unknown fields ignored): `kind = fixed` pins merge with OSM
cameras by the merge rule; `kind = mobile` pins form a "sighting" layer and soft avoidance zones (penalty, not a
block) until `expires_at`.

## 2. Live alerts (Ghost Kit → Blindspot)

Broadcast `dev.nullsect0r.ghostkit.ALERT`, sent only to package `dev.nullsect0r.blindspot` and only to holders of
the permission. Extras: `category` (`tracker`, `police`, `drone`, ...), `vendor`, `device`, `confidence` (0-1
double), `reason` (text), `trend` (`closer`, `steady`, `farther`, `unknown`), `time` (epoch ms), and `lat`/`lon`
(doubles) when Ghost Kit had a fix. Blindspot registers a receiver at runtime (while navigating) with
`registerReceiver(r, IntentFilter("dev.nullsect0r.ghostkit.ALERT"), "dev.nullsect0r.ghostkit.permission.LINK", null, RECEIVER_EXPORTED)`
and shows a compact alert row on its navigation screen and in Android Auto.

## 3. Navigation (Blindspot → Ghost Kit)

Blindspot sends `dev.nullsect0r.blindspot.NAV_STARTED` when navigation or free drive starts and
`dev.nullsect0r.blindspot.NAV_STOPPED` when it ends, with `setPackage("dev.nullsect0r.ghostkit")`. Ghost Kit's
receiver requires the sender to hold the permission. Ghost Kit switches its running scanner to Drive, and back 5
minutes after the stop. (It never starts a location service from the background; if Ghost Kit isn't running it
offers a one-tap resume.)

## 4. Routing hand-off (Ghost Kit → Blindspot)

`Intent(ACTION_VIEW, geo:<lat>,<lon>?q=<lat>,<lon>(<label>))` with `setPackage("dev.nullsect0r.blindspot")` and
the boolean extra `dev.nullsect0r.ghostkit.AVOID_PINS = true` (route with Ghost Kit's mobile pins as soft zones).
Without Blindspot, Ghost Kit opens blindspot.aricummings.com.
