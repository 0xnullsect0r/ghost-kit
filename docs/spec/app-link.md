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

**Known gap (Blindspot 0.1.24):** sightings are drawn, but rarely change a route, because the planner never requests
one around them (`docs/status.md`, 2026-12-28).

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

## 5. Map packs (Blindspot → Ghost Kit)

Ghost Kit's map uses two files of each Blindspot region pack, `basemap.pmtiles` and `cameras.geojson.gz` (Blindspot
`docs/spec/packs.md`). When Blindspot already has a state, Ghost Kit takes the files from it over the link instead of
downloading them again; otherwise it downloads them from the pack server as before. The link saves the network
transfer, not the disk space: Ghost Kit keeps its own copy, because MapLibre needs a file path and Blindspot's files sit
in its private external-files directory.

**Provider.** Authority `dev.nullsect0r.blindspot.packs`, exported, read-only, in Blindspot. Its `readPermission`
and `writePermission` are `dev.nullsect0r.ghostkit.permission.LINK` (so Android refuses to hand the provider to any
other caller), and `call` and `openFile` check the permission again themselves and throw `SecurityException`
without it. Without Ghost Kit installed the permission is undefined and nobody gets in. Install order doesn't matter
for this direction: the caller is Ghost Kit, which defines and holds the permission.

- `call(Uri.parse("content://dev.nullsect0r.blindspot.packs"), "packs", null, null)` returns a Bundle whose string
  `packs` is:

  ```json
  { "schema": "blindspot-shared-packs/1",
    "packs": [ { "region": "oregon", "build": "2026-12-01",
                 "manifest": "<manifest.json, its exact bytes as UTF-8>",
                 "signature": "<manifest.json.sig, base64>",
                 "files": { "basemap.pmtiles": { "size": 1, "sha256": "…" },
                            "cameras.geojson.gz": { "size": 1, "sha256": "…" } } } ] }
  ```

  Only installed packs (Blindspot's `.installed` marker; a pack being updated drops out until it is done). `files`
  lists the manifest's files that are on disk with the right size and that Blindspot verified when it downloaded
  them (`<name>.ok` holds the manifest's sha256). `signature` is absent for packs Blindspot downloaded before it
  started keeping `manifest.json.sig`. No packs gives `"packs": []`. Any other method returns `null`.
- `openFile(content://dev.nullsect0r.blindspot.packs/<region>/<file>, "r")` returns a read-only
  `ParcelFileDescriptor` for a file in that region's `files`. Any other mode, region or name (anything with a `/` or
  `..`, `.part` files, files not listed) throws `FileNotFoundException` or `SecurityException`. `query`, `insert`,
  `update` and `delete` do nothing.

**Ghost Kit doesn't trust Blindspot.** The link is a cache, not a trust root.

1. It uses the provider only if it belongs to package `dev.nullsect0r.blindspot` (`resolveContentProvider`), so an
   app that claims the authority while Blindspot is absent is ignored. (Ghost Kit's existing
   `<queries><package android:name="dev.nullsect0r.blindspot" /></queries>` makes the provider visible to it.)
2. It checks `signature` against `manifest`'s exact bytes with **its own** pinned Ed25519 key (`pack-key.pub`, the
   same key Blindspot pins) and requires `region` to match. If that passes and Blindspot has every wanted file with
   the manifest's size and sha256, that manifest is used and no network is needed (the download can then run
   offline). Otherwise Ghost Kit fetches and checks the signed manifest from the pack server as before, and still
   takes from Blindspot any file whose size and sha256 match that manifest.
3. Every file is copied (copy-on-read) into Ghost Kit's own `packs/<region>/<file>.part` while hashing it, and is
   kept only if its size and sha256 equal the trusted manifest's; then it is renamed into place exactly like a
   download. A file that doesn't match is deleted and downloaded from the server instead.

**Changes on Blindspot's side while Ghost Kit reads.** Blindspot replaces pack files by renaming a finished `.part`
over them and deletes packs with `deleteRecursively`; an open descriptor keeps reading the old file, so Ghost Kit sees
either the whole old file or (if it opened after the swap) the whole new one. A new build's file has a different hash,
fails step 3 and is downloaded instead. If Blindspot is uninstalled or killed mid-copy, the read fails or the provider
vanishes; Ghost Kit drops the `.part` and downloads. Because Ghost Kit owns its copies, nothing it has installed
changes when Blindspot later updates, deletes or uninstalls.

**Fallback.** Blindspot not installed, too old to have the provider (`call` returns `null` or throws), the
permission refused (different signing keys), a malformed answer: all mean "no shared packs", silently, and Ghost Kit
downloads as it always did.
