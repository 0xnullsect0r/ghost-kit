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
