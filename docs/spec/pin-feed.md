# Pin feed (Ghost Kit → Blindspot, friends)

Ghost Kit's active pins as GeoJSON in Blindspot's camera-feed schema (Blindspot `docs/spec/camera-feed.md`), extended
with sighting fields. Blindspot's parser ignores unknown properties, so the extension is backward-compatible; a
contract test in Ghost Kit (`data/MemoryDbTest.pinFeedIsReadByBlindspotsParser`) parses the output with Blindspot's
own engine.

```json
{ "type": "FeatureCollection", "schema": "ghostkit-pins/1", "generated_at": 1765996800000,
  "features": [ { "type": "Feature",
    "geometry": { "type": "Point", "coordinates": [-77.0365, 38.8977] },
    "properties": {
      "id": "gk:2c0f…", "source": "ghostkit", "verified": false, "confidence": 0.8, "brand": "Axon",
      "kind": "mobile", "category": "police", "first_seen": 1765996800000, "last_seen": 1765996800000,
      "expires_at": 1766601600000, "detection_count": 1, "radius_m": 200.0 } } ] }
```

| Property | Meaning |
|---|---|
| `id` | `gk:<uuid>`, stable for the pin's life |
| `source` | always `ghostkit` (Blindspot's `CameraSource.GHOSTKIT`) |
| `verified`, `confidence` | `true`/0.95 when the user confirmed it, else `false`/0.8 |
| `brand` | the vendor of the first detection |
| `kind` | `fixed` (cameras, ALPR, audio sensors) or `mobile` (police gear, drones, trackers) |
| `category` | `tracker`, `police`, `drone`, `camera`, `alpr`, `audio_sensor`, `radar`, `other` |
| `first_seen`, `last_seen`, `expires_at` | epoch ms; `expires_at` is absent for confirmed fixed pins |
| `detection_count`, `radius_m` | merges so far; the merge radius (100 m, 200 m for police vehicles) |

Rules for consumers (Blindspot, M6): fixed pins merge with OSM cameras by Blindspot's merge rule; mobile pins are a
separate "sighting" layer and feed avoidance as soft zones (a penalty, not a block) until `expires_at`. Muted learned
spots are never exported. Sharing with friends uses the same file (the share sheet); it carries no scan history.

## Importing a friend's pins

Settings → Import pins from a file reads this format (strictly: `FeatureCollection`, at most 500 features and
512 KiB; each feature needs a Point in range, a known `category` and a numeric `last_seen` not in the future).
Malformed features are skipped and counted. Imported pins are marked shared, never confirmed, and expire 7 days after
their own `last_seen`. A pin is skipped if the user already has one of the same category within its radius, has
marked a spot False there for that category, or it has already expired. The user's own pins and marks are never
changed.

## QR text

Settings → Show pins as a QR code encodes the newest pins that fit in 500 characters (QR at low error correction):

```
GK1:<generated, epoch s>;<c>,<lat>,<lon>,<minutes before generated>;…
```

`<c>` is one letter per category: `t` tracker, `p` police, `d` drone, `c` camera, `a` alpr, `s` audio_sensor,
`r` radar, `o` other. Coordinates have 5 decimals. Import pins from copied text (and the file importer) accept it
with the same rules as the file.
