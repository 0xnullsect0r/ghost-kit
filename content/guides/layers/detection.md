# Mapping & detection: ALPR / surveillance-camera data, RF signatures, routing

Researched 2026-12-12; §3.4–3.5 added 2026-12-25. Every claim has a source URL next to it. "Verified" means I ran it or read the source code myself (repos shallow-cloned on 2026-12-12). It does not mean the claim was confirmed in the field.

Note: the web-search quota ran out partway through. Items marked **(not found / unverified)** were not chased further; a follow-up session could pick them up.

---

## 0. TL;DR for Ghost Kit

- **Map data:** query OSM directly. Use Overpass with `man_made=surveillance` + `surveillance:type=ALPR`, nodes plus ways. taginfo counts about 162k such objects worldwide, and DeFlock's own US counter reads 148,704. Running your own Overpass, or a planet/US extract filtered with osmium, is the robust option. The public endpoints were at capacity when I tested them.
- **Flock RF detection on a stock Android phone is mostly dead.** Flock turned off its management SoftAP around Dec 2025. The BLE battery-pack signals also "stopped working some time in the spring" of 2026. What remains is a **wildcard probe request** from the camera's radio. Phones cannot see probe requests because that needs monitor/promiscuous mode, so you need an **ESP32 or a monitor-mode USB Wi-Fi adapter**. A phone BLE scan is still useful for **Axon body cams** (`BWCDEVICE` tag, OUI `00:25:DF`) and **Raven** audio sensors (`0x3100`–`0x3500`).
- **Routing:** the best open path is **self-hosted GraphHopper** with a per-request `custom_model.areas` FeatureCollection of camera polygons and `priority` `multiply_by` 0 (hard avoid) or e.g. 0.05 (soft). Use **BRouter `nogos=lon,lat,radius,weight`** for offline Android. Valhalla's `exclude_polygons`/`exclude_locations` work, but default service limits are tiny (50 locations, 10 km total perimeter), so you have to self-host with raised limits. OSRM cannot do it at runtime.

---

## 1. DeFlock

### 1.1 Repos and licenses

| Repo | What | License | Source |
|---|---|---|---|
| `FoggedLens/deflock` | deflock.me / deflock.org site (Vue 3 webapp, Fastify `api/`, Directus `cms/`, AWS Lambda `serverless/`, Terraform) | MIT | https://github.com/FoggedLens/deflock |
| `FoggedLens/deflockhopper_maps` | Map plus camera-avoidance routing at maps.deflock.org. Fork of FlockHopper (`flockhopper3/deflock_maps`); Cloudflare Worker data pipeline | MIT ("Copyright (c) 2025 FlockHopper Contributors") | https://github.com/FoggedLens/deflockhopper_maps |
| `FoggedLens/deflock-app` | Flutter iOS/Android app for mapping and submitting to OSM | AGPL-3.0 | https://github.com/FoggedLens/deflock-app |
| OSM data itself | All camera points | ODbL (Overpass responses say: "The data included in this document is from www.openstreetmap.org. The data is made available under ODbL.") | verified in Overpass response, https://www.openstreetmap.org/copyright |

The deflock README says the map has moved to `deflockhopper_maps`, and it lists "Cloudflare R2 for ALPR points and vector tiles" and "OpenStreetMap - Overpass API" as services (https://github.com/FoggedLens/deflock).

### 1.2 Data model: OSM tags

**OSM wiki, Tag:surveillance:type=ALPR** (https://wiki.openstreetmap.org/wiki/Tag:surveillance:type=ALPR):
- Required: `man_made=surveillance`, `surveillance:type=ALPR`, `surveillance=*` (`public` for street-facing units, `outdoor` for lots), `surveillance:zone=*` (`traffic` | `parking` | `entrance`)
- Implied: `camera:type=fixed`
- Recommended: `camera:mount=pole`, `direction=*` (degrees clockwise from north; preferred over `camera:direction`), `electricity=solar|grid`, `manufacturer=Flock Safety` + `manufacturer:wikidata=Q108485435`, `manufacturer=Axis Communications` + `manufacturer:wikidata=Q2347731`, `operator=*` / `operator:wikidata=*`
- Don't use `name=Flock Falcon`; use `manufacturer=Flock Safety` + `model=Falcon` instead.

**Key:surveillance** (https://wiki.openstreetmap.org/wiki/Key:surveillance): `surveillance=indoor|outdoor|public|yes|no`; `surveillance:type=camera|guard|ALPR`; `camera:type=fixed|panning|dome`; `camera:mount`, `camera:direction`.

**DeFlock webapp base tags** (`webapp/src/constants.ts`, verified in source):
```ts
export const lprBaseTags = {
    "man_made": "surveillance",
    "surveillance:type": "ALPR",
    "surveillance": "public",
    "camera:type": "fixed",
    "surveillance:zone": "traffic",
    "camera:mount": "",
    "electricity": "",
    "note": ""
}
```

**DeFlock app built-in profiles** (`lib/models/node_profile.dart`, verified in source, https://github.com/FoggedLens/deflock-app). Every ALPR profile shares `man_made=surveillance`, `surveillance=public`, `surveillance:type=ALPR`, `surveillance:zone=traffic`, `camera:type=fixed`, `camera:mount=` (filled in by the user), and requires a direction.

| Profile | manufacturer | manufacturer:wikidata |
|---|---|---|
| Flock | `Flock Safety` | `Q108485435` |
| Motorola/Vigilant | `Motorola Solutions` | `Q634815` |
| Genetec | `Genetec` | `Q30295174` |
| Leonardo/ELSAG | `Leonardo` | `Q910379` |
| Neology | `Neology, Inc.` | (none) |
| Rekor | `Rekor` | (none) |
| Axis | `Axis Communications` | `Q2347731` |
| Flock Raven (gunshot) | `surveillance:type=gunshot_detector`, `brand=Flock Safety`, `brand:wikidata=Q108485435` | |
| ShotSpotter | `surveillance:type=gunshot_detector`, `surveillance:brand=ShotSpotter`, `surveillance:brand:wikidata=Q107740188` | |

**Actual tag usage, taginfo on 2026-12-12** (https://taginfo.openstreetmap.org/api/4/tag/stats?key=surveillance:type&value=ALPR and `/api/4/tag/combinations?...`, verified):
- `surveillance:type=ALPR`: **162,081 objects** (161,921 nodes, 155 ways, 5 relations)
- Co-occurring tags: `direction` 151,493 · `camera:type=fixed` 149,301 · `surveillance:zone=traffic` 137,394 · `manufacturer=Flock Safety` **113,693** · `manufacturer:wikidata=Q108485435` 112,548 · `surveillance=public` 126,388 · `camera:mount=pole` 34,363 · `camera:mount=street_lamp` 4,567 · `camera:direction` 5,745 · `brand` 5,342 · `operator` 29,463 · `surveillance=traffic` 12,974 (legacy) · `surveillance:zone=street` 1,970 (non-standard)
- Implication: parse **both `direction` and `camera:direction`**. Values can be degrees, cardinal strings (`N`, `SE`) or multiple values separated by `;`. DeFlockHopper's parser handles `;`- and `,`-separated lists and cardinals (`worker/src/fetchers/cameras.ts`). Also read `brand` as a fallback for `manufacturer`. Some mappers use case variants such as `surveillance:type=alpr` (https://community.openstreetmap.org/t/how-do-i-make-a-gpx-file-for-location-of-flock-surveillance-cameras/134886); a case-insensitive regex picks those up.

### 1.3 How DeFlock queries and hosts data

**Count Lambda** (`serverless/alpr_counts/src/alpr_counts.py`, verified). It runs hourly and writes `https://cdn.deflock.me/alpr-counts.json`:
```
[out:json][timeout:180];
area["ISO3166-1"="US"]->.searchArea;
node["man_made"="surveillance"]["surveillance:type"="ALPR"](area.searchArea);
out count;
```
Live value fetched 2026-12-12: `{"us": "148704", "worldwide": "148704", "wins": 318}`. The code comments note that "worldwide" is actually the US count; "wins" comes from the IJ ALPR-cancellations API.

**Legacy region-tile cache** (`serverless/alpr_cache/src/alpr_cache.py`, marked deprecated). It pulls every ALPR node worldwide, buckets them into 20° tiles and writes them to `https://cdn.deflock.me/regions/{lat}/{lon}.json`, with an index at `https://cdn.deflock.me/regions/index.json` (fields `expiration_utc`, `regions[]`, `tile_url`, `tile_size_degrees`). Tags are whitelisted to: `operator, manufacturer, direction, brand, camera:direction, surveillance:brand, surveillance:operator, surveillance:manufacturer, wikimedia_commons`. The index was still live on 2026-12-12.

**Current pipeline: DeFlockHopper Cloudflare Worker** (`worker/src/fetchers/cameras.ts`, `worker/src/lib/overpass.ts`, verified):
- Overpass endpoints tried in order: `https://overpass.deflock.org/api/interpreter`, `https://overpass-api.de/api/interpreter`, `https://overpass.kumi.systems/api/interpreter`. Requests time out after 55 s because DeFlock's reverse proxy returns 504 at about 60 s. The mirrors require a User-Agent that identifies the client and gives a contact.
- The single-shot US query (~107k elements, ~54 MB) hit the 60 s ceiling, so the pipeline now uses adaptive bbox tiling (`out count` first, then `out meta;>;out skel qt;`). Country-subtraction queries use `area["ISO3166-1"="XX"]["admin_level"="2"]`.
- Output: gzipped GeoJSON at `https://data.dontgetflocked.com/cameras.geojson.gz` (US, about 39.9 MB, served via Cloudflare and confirmed live) and `cameras-ca.geojson.gz` (Canada) (`src/services/cameraDataService.ts`). Vector tiles are at `https://tiles.dontgetflocked.com` (`.env.example`). Feature properties: `osmId, osmType, operator, brand, direction, directions[], directionCardinal, surveillanceZone, mountType, ref, startDate, osmTimestamp, osmVersion`.
- Routing is server-side at `https://api.dontgetflocked.com` (`src/services/apiClient.ts`); the client says "All routing/avoidance logic is now handled by the API". Visualization constants in `src/services/routingConfig.ts`: `cameraFovDegrees: 50`, `detectionRangeMeters: 120` (legacy), `backBufferMeters: 15`, `routeBufferMeters: 75`, block zone 1.6× and penalty zone 2.5× the user's detection radius.

**App query** (`deflock-app/lib/services/overpass_service.dart`, verified). Primary endpoint `https://overpass.deflock.org/api/interpreter`, fallback `overpass-api.de`. It builds one clause per profile from the profile's non-empty tags, then marks nodes that belong to ways or relations as "constrained" so they aren't moved or deleted:
```
[out:json][timeout:N];
(
  node["man_made"="surveillance"]["surveillance:type"="ALPR"](S,W,N,E);
)->.allNodes;
.allNodes out body;
way(bn.allNodes); node(w)->.wayNodes;
relation(bn.allNodes); node(r)->.relNodes;
(.wayNodes;.relNodes;)->.resNodes;
( node.resNodes["man_made"="surveillance"]["surveillance:type"="ALPR"]; );
convert restriction ::id = id();
out;
```

### 1.4 Submission flow (deflock-app)
- OAuth2 to OSM, with three modes: production, sandbox, or simulate-only (https://github.com/FoggedLens/deflock-app).
- Edits go into an offline upload queue (review, edit, retry, cancel) and are uploaded in three steps: `PUT /api/0.6/changeset/create` (tags `created_by=<client> <version>` and a user-editable `comment`), node create/modify, then close changeset (`lib/services/uploader.dart`, verified).
- Profiles can be imported through a deep link: `deflockapp://profiles/add?p=<base64>`.
- The web flow points users to the OSM iD editor (https://github.com/FoggedLens/deflock).

### 1.5 Working Overpass QL (tested 2026-12-12)

**A. Bounding box** (south,west,north,east). This returned 1,175 elements for Atlanta from `overpass.deflock.org`; `overpass-api.de` returned 502 "at capacity" on the same request:
```
[out:json][timeout:60];
(
  node["man_made"="surveillance"]["surveillance:type"="ALPR"](33.70,-84.55,33.90,-84.30);
  way["man_made"="surveillance"]["surveillance:type"="ALPR"](33.70,-84.55,33.90,-84.30);
);
out center tags;
```
`out center tags;` gives nodes their lat/lon and gives ways a `center`, with no extra recursion.

**B. US state** (ISO 3166-2 code). Georgia returned **10,545 nodes** with `out count`. Swap in `out center tags;` to get the data:
```
[out:json][timeout:120];
area["ISO3166-2"="US-GA"]["admin_level"="4"]->.st;
(
  node["man_made"="surveillance"]["surveillance:type"="ALPR"](area.st);
  way["man_made"="surveillance"]["surveillance:type"="ALPR"](area.st);
);
out center tags;
```

**C. Case-insensitive variant plus metadata, for QA or diffing:**
```
[out:json][timeout:120];
area["ISO3166-2"="US-GA"]["admin_level"="4"]->.st;
(
  nwr["man_made"="surveillance"]["surveillance:type"~"^alpr$",i](area.st);
  nwr["surveillance:ALPR"](area.st);
);
out center meta;
```
`surveillance:ALPR=*` is the alternative scheme the wiki mentions for car parks (https://wiki.openstreetmap.org/wiki/Key:surveillance).

**D. US count, DeFlock's query** (see 1.3).

**Production advice:** don't hammer the public Overpass endpoints. Run your own Overpass instance, or do a nightly `osmium tags-filter` over a Geofabrik US extract (`n/man_made=surveillance` then filter `surveillance:type=ALPR`), and publish GeoJSON or PMTiles under ODbL with attribution. If you do call public endpoints, send an identifying User-Agent with a contact, as DeFlockHopper does.

---

## 2. Other data sources

| Source | What | Format / access | License / notes | URL |
|---|---|---|---|---|
| EFF Atlas of Surveillance | Agency-level records of which agencies use which technology. **No coordinates.** | Full CSV: `https://www.atlasofsurveillance.org/download.csv` (8.5 MB, 15,239 rows on 2026-12-12). Columns: `AOSNUMBER, NEWAOSNUMBER (ORI9), City, County, State, Agency, Type of LEA, Summary, Type of Juris, Technology, TECH ABV, Vendor, Link 1..3 (+Snapshot/Source/Type/Date), Other Links` | Footer links "CC-by"; eff.org/copyright says "Creative Commons Attribution 4.0 International License (CC-BY), unless otherwise noted". ALPR rows: 3,865 (Flock Safety 2,389, blank 1,108, Vigilant 112, Motorola 58, ELSAG 30, Rekor 28), all verified by parsing the CSV. Last updated 2026-08-11 (https://www.atlasofsurveillance.org/methodology) | https://atlasofsurveillance.org/data-library, https://www.eff.org/copyright |
| EFF "Data Driven" ALPR dataset | Plates scanned, hits, and sharing reports (older) | CSV | CC-BY (EFF) | https://www.eff.org/pages/download-alpr-dataset |
| Flock Transparency Portals (`transparency.flocksafety.com/<agency>`) | Per agency: policy, retention period, **camera count**, 30-day detections, hot-list alerts and searches, and the **list of agencies with access**. **No camera locations.** | HTML. The site returned 403 to automated fetches. | Publishing a portal is optional. Pew counted 1,517 agencies with portals: retention disclosed by 96%, camera count by 93%, search count by 90%, sharing by 66%, individual-search info by 50% | https://www.sierravistaaz.gov/our-city/departments/police/flock-transparency-portal, https://www.pewresearch.org/chart/agencies-using-flock-cameras-differ-in-what-data-they-disclose/ |
| EyesOnFlock | Scrapes and aggregates the portals: 39,465 cameras across 1,517 agencies, about 36% of the mapped total. Reportedly banned from the portals by Flock. | (repo not found) | | https://haveibeenflocked.com/news/revised-edition, https://www.gadgetreview.com/?p=429326 |
| HaveIBeenFlocked | Plate lookup against Flock **audit logs** (searches) released via FOIA, many through MuckRock. Data is incomplete and lags by months. Flock has since removed officer name, plate and reason from network audit logs. | Web lookup | Not a location dataset | https://haveibeenflocked.com/, https://www.hawaiinewsnow.com/2026/08/10/flock-alters-system-tracking-transparency-while-shadow-alleged-misuse-cases-expands/ |
| MuckRock | FOIA requests and responses, including Flock audit logs, contracts and camera lists. Mine per-agency PDFs/CSVs for install locations to cross-check OSM. | Per request | Public records | https://www.muckrock.com/ (via https://www.govtech.com/question-of-the-day/can-you-find-out-if-youve-been-searched-for-on-flock) |
| FlockWatch / MaxIntel | Deduplicated corpus of released ALPR search records (GitHub release) | (repo URL not given) | **unverified** | https://maxintel.org/alpr-audit-logs-dataset-2026.html |
| IJ ALPR cancellations | Cities that cancelled ALPR contracts (DeFlock's "wins") | JSON `https://ij.org/wp-json/ij/v1/alpr-cancellations` | | seen in `alpr_counts.py` |
| The Intercept estimate | About 300k Flock devices in the US. So OSM covers roughly half. | Article | | https://theintercept.com/2026/09/24/how-many-flock-devices-in-united-states-300000/ |

**Takeaway:** OSM (via DeFlock) is the only open, **geolocated**, ODbL camera dataset. Everything else is agency-level metadata that's useful for priors, e.g. "this city has N Flock cameras, OSM shows M, so coverage is M/N".

---

## 3. RF detection of Flock / ALPR / police gear

### 3.1 Projects

| Project | Platform | What / how | License | URL |
|---|---|---|---|---|
| **flock-you** (colonelpanichacks) | Seeed XIAO ESP32-S3 (+ Flask GPS dashboard) | Passive 2.4 GHz promiscuous sniffing: hops channels 11/6/1 with 250 ms dwell, matches OUIs in addr2, addr1 or addr3, and IE-fingerprints wildcard probes. A NimBLE passive scan covers Penguin, Flock and Raven BLE. Emits JSON lines over USB CDC. | MIT | https://github.com/colonelpanichacks/flock-you |
| **RF Sentinel** (CIS-C0) | Android 8+, no root. Optional USB monitor-mode Wi-Fi, RTL-SDR/HackRF, ESP32 "Sentinel Link". | Passive BLE adverts and Wi-Fi beacons → signature engine (confidence 0–100) → noisy-OR fusion, plus patrol-vehicle clustering by RSSI correlation (Pearson r ≥ 0.6 over ≥ 8 s). Links rotated BLE addresses by advert-structure fingerprint. OSM ALPR proximity alerts (150–600 m look-ahead). Cell IMSI-catcher heuristics. | GPL-3.0 | https://cis-c0.github.io/RFSentinel, https://github.com/CIS-C0/RFSentinel, signature table `docs/SIGNATURES.md` |
| all-cameras-are-beacons (ACAB) | Signature reference | Field-validated signatures, plus documented rejections (bare 10-digit name, `-FALCON` SSID suffix, Liteon blocks, Motorola Mobility) | Apache-2.0 | https://github.com/soyboi1312/all-cameras-are-beacons/blob/main/docs/signatures.md (cited by RF Sentinel) |
| eye-spy | M5Stack Atom Lite (ESP32) | Additive score with a 120 s cooldown and decay of 1 per 60 s. Flock, Axon, Motorola/Vigilant, glasses, drones. | Apache-2.0 | https://github.com/simeononsecurity/eye-spy, https://simeononsecurity.com/articles/eye-spy-passive-surveillance-detector-esp32-2026/ |
| SignalSweep | ESP32-C5 (dual-band) | BLE and Wi-Fi counter-surveillance; source of the Axon `AB2-/AB3-/AB4-/AXON-` SSIDs and the newer Flock module blocks | GPL-3.0 | https://github.com/B0z0dcl0wn/SignalSweep |
| FlipDeFlock | Flipper + Wi-Fi devboard | Probe-request "skeleton" hash | ? | https://github.com/ReconGrunt/FlipDeFlock |
| nite-oui-collection | Data | Community Flock radio-module OUIs (promiscuous addr1 research) | ? | https://github.com/nitekry/nite-oui-collection |
| lookout.py (judcrandall) | Linux/Python, bleak | Matches BLE MAC OUI `00:25:df` (Axon), scanning every 12 s and logging to `cops.log`. About 100 ft range in practice. | none stated | https://github.com/judcrandall/lookout.py |
| VirtuallyScott/flock-you (fork) | docs | Raven BLE service UUID table, credited to GainSec's `raven_configurations.json` (firmware 1.1.7 / 1.2.0 / 1.3.1) | ? | https://virtuallyscott.github.io/flock-you/ble-protocol, https://github.com/VirtuallyScott/flock-you |
| Chasing Your Tail NG (ArgeliusLabs) | Linux + Kismet (schema v11) | Follower detection by recurrence of **exact** MACs from Kismet captures (wildcard probes, AP beacons, data-frame TAs). Labels: `observed`/`recurring`/`recurring_across_locations`. GPS comes from a gpsd log joined after the trip. Example `--window-seconds 1200`. BLE import via JSONL only. | MIT | https://github.com/ArgeliusLabs/Chasing-Your-Tail-NG, original https://github.com/alphafox02/chasing_your_tail, talk https://i.blackhat.com/USA-22/Thursday/US-22-Edmondson-Chasing-Your-Tail.pdf |
| rfparty | — | **(not found):** `github.com/rfparty/rfparty` returned 404. "Yellow Box" was also not found. | | |

### 3.2 Signature table

Confidence key: **H** means vendor-specific and field-validated; **M** means plausible but either vendor-shared or single-source; **L** means a generic chipset/module block or a known false-positive source. RF Sentinel's numeric score (0–100) is shown where it has one. Each OUI's IEEE registrant was checked against `standards-oui.ieee.org/oui/oui.csv` on 2026-12-12.

| Target | Medium | Signature | Conf. | Caveat | Source |
|---|---|---|---|---|---|
| Flock ALPR | Wi-Fi OUI | `B4:1E:52` (IEEE: **Flock Safety**) | H (RFS 75) | Only seen if the radio uses its burned-in MAC | flock-you `datasets/firmware_derived_signatures.md`; RFS SIGNATURES.md; IEEE |
| Flock ALPR | Wi-Fi OUI | `00:03:7F` (Atheros; QCA9377 default MACs `00:03:7f:50:00:01`, `00:03:7f:4f:00:16`) | L–M | Generic Qualcomm default, found in a firmware dump of one hardware generation | flock-you firmware_derived_signatures.md |
| Flock ALPR | Wi-Fi probe | Probe Request (type 0 / subtype 4), SSID IE length 0, about every 125 ms, channel-hopping. Transmitter OUI in the Flock module list. **IE fingerprint** `2,12,127,221:506f9a16030103,45,191,221:0050f208000000` (tag order, SSID skipped, vendor IE = `221:` + first ≤8 payload bytes in hex). Prefix anchor `221:506f9a16030103`. | H (with fingerprint) / M (OUI + wildcard only; RFS 60 → 75 with the WFA element `50:6F:9A:16 03 01 03`) | **Needs monitor/promiscuous mode, so not visible on stock Android.** RFS reports 11/12 cameras detected with 2 false alarms. | flock-you `main.cpp` and README; RFS SIGNATURES.md |
| Flock ALPR | Wi-Fi OUIs (community "radio module" list) | `70:C9:4E 3C:91:80 D8:F3:BC 80:30:49 B8:35:32 14:5A:FC 74:4C:A1 08:3A:88 9C:2F:9D C0:35:32 94:08:53 E4:AA:EA F4:6A:DD E0:0A:F6 24:B2:B9 00:F4:8D D0:39:57 E8:D0:FC E0:4F:43 B8:1E:A4 70:08:94 58:8E:81 EC:1B:BD 3C:71:BF 58:00:E3 90:35:EA 5C:93:A2 64:6E:69 48:27:EA A4:CF:12 14:B5:CD 82:6B:F2` + newer `04:0D:84 1C:34:F1 38:5B:44 94:34:69 B4:E3:F9 F0:82:C0` | **L** (RFS 35; 10 for `A4:CF:12`, `F8:A2:D6`, `3C:71:BF`, `82:6B:F2`) | IEEE registrants are **Liteon** (most), **Silicon Labs** (`58:8E:81`, `EC:1B:BD`, `90:35:EA`), **Espressif** (`3C:71:BF`, `A4:CF:12`), **USI** (`08:3A:88`, `E0:4F:43`), **Samsung** (`48:27:EA`). These are in millions of laptops and IoT devices. `82:6B:F2` is a locally-administered (randomized) address. Use only as a gate combined with the probe/IE fingerprint. | flock-you `datasets/NitekryDPaul_wifi_ouis.md`; RFS SIGNATURES.md; IEEE oui.csv |
| Flock ALPR | Wi-Fi SSID (SoftAP) | `^Flock-[0-9A-F]{6}$` ("Flock-" + last 6 of MAC, WPA2 PSK `security`); bare `Flock` | H historically (RFS 88), **dead since ~Dec 2025** | The management AP was deactivated | flock-you README & firmware_derived_signatures.md; RFS |
| Flock battery ("Penguin") | BLE name | `FS Ext Battery` (RFS 80); `^Penguin-\d{10}$` (RFS 70, 80 with `0x09C8`); `^FS-[0-9A-F]+` (RFS 70); `DfuTarg` | M, **reported to have stopped in spring 2026** | A bare 10-digit name is rejected because it false-positived on a phone (ACAB/RFS) | flock-you; RFS |
| Flock battery | BLE mfg data | Company ID `0x09C8` (XUNTONG) with an ASCII serial `TN\d+` (e.g. `TN72023022000771`) | M (RFS 80 with serial, 45 alone) | Shared silicon vendor | flock-you; RFS |
| Flock accessory | BLE service UUID | `e8ccbb38-9532-46a8-9fe5-1814df172e6f` (chars `628913a6-8701-40ff-a3ce-8f453ff0818d` key, `bb18d1d2-fe71-439f-9529-d4b472d139b5` control); battery `20c944c1-add2-42d7-a638-967ee9a26ff6` | M–H (RFS 80) | | flock-you firmware_derived_signatures.md; RFS |
| Flock (DFU) | BLE service UUID | Nordic DFU `00001530-1212-efde-1523-785feabcd123` | L | Generic Nordic DFU, appears on many devices | flock-you |
| Flock camera (BT classic) | BT name / SDP | `msm8953_32`, `Android`; SDP DID vendor `0x001D`, product `0x1200` | L (corroboration only) | Generic Qualcomm/Android | flock-you |
| Flock Raven (audio) | BLE service UUIDs | 16-bit `0x3100` GPS, `0x3200` power/battery, `0x3300` network, `0x3400` upload stats, `0x3500` error (as 128-bit `0000XXXX-0000-1000-8000-00805f9b34fb`); fw 1.1.7 legacy uses `0x1809` and `0x1819`; `0x180A` device info | M–H (RFS 80) | `0x3101`/`0x3102` reportedly leak GPS without authentication. `0x1809`/`0x1819`/`0x180A` are generic SIG UUIDs, so match only on the 0x31xx–0x35xx range. I did not find GainSec's primary write-up. | flock-you README; https://virtuallyscott.github.io/flock-you/ble-protocol; RFS |
| Axon body cam / TASER | BLE payload | ASCII `BWCDEVICE` in service data, mfg data or raw advert (either byte order) | **H (RFS 90)** | Some cameras include it only in some packets, so hold matches for about 2 min | RFS SIGNATURES.md (ACAB field-validated) |
| Axon | BLE/Wi-Fi OUI | `00:25:DF` (IEEE: **Axon Enterprise**) | H (RFS 75) | Only when the device uses its public address | IEEE; https://github.com/judcrandall/lookout.py; RFS |
| Axon (attrib.) | OUI | `D8:1F:65` (IEEE private; field-attributed to Axon by ACAB) | M (RFS 75) | | RFS |
| Axon/TASER | BLE company ID / UUID | Company `0x034D` (TASER International); service UUIDs `0xFC81` (Axon), `0xFE6B`, `0xFE6C` (TASER) | M (RFS 60) | | RFS (Bluetooth SIG assigned numbers) |
| Axon Body | Wi-Fi SSID | `^AB[234]-` (camera pairing), `^AXON-` (hotspot; excludes `Axon12-5g` fleet names) | H/M (RFS 80/75) | | RFS via SignalSweep / Axon admin docs |
| Motorola Solutions | BLE | Company `0x04EC`; UUIDs `0xFD8E`, `0xFE04` | L (RFS 45) | Mostly two-way radios | RFS |
| Motorola Solutions | Wi-Fi OUI | `00:1F:92 4C:CC:34 00:18:85 00:04:7D 10:74:6F B8:E2:8C 9C:86:2B` | L (RFS 45) | In ACAB's capture, 27 of 27 hits were **not** body cams | RFS |
| Motorola/Vigilant | Wi-Fi OUI / SSID | `00:0E:58`; SSID keywords `alpr, lpr, vigilant, plateread, licenseplat, motorola, automate` | L–M | Keyword matching is noisy | eye-spy article |
| WatchGuard (Motorola) | OUI | `00:1D:96` | M (RFS 70) | | RFS |
| Digital Ally | OUI | `00:23:BD` | M (RFS 70) | | RFS |
| Utility Inc. (BodyWorn) | OUI / BLE name | `00:09:BC`, `00:16:ED` (45); name contains `BodyWorn Remote` (80) | M | | RFS |
| ShotSpotter/SoundThinking | OUI | `D4:11:D6` | M (RFS 75) | | RFS |
| Kustom Signals (radar) | OUI-28 | `58:E8:76:C` | M (RFS 70) | | RFS |
| Zebra e-ticket printers | BLE | UUID `0xFE79`/`0xFD66` + name `^[A-Z0-9]{2}[A-Z]{3}\d{9}$` | L–M (RFS 50) | Warehouse and retail printers | RFS |
| Cellebrite / GrayKey | OUI | `00:16:00` / `70:B3:D5:71:F` (36-bit) | M | Unlikely to be seen on the road | RFS |
| Cell-site simulator vendor | OUI | Digital Receiver Technology (1 block) | M | | RFS |

Patrol-vehicle inference (RF Sentinel): two or more *different* roles (body cam, ALPR, radio, vehicle router, printer, rugged laptop) whose RSSI moves together, or that are both flat and appeared within 30 s of each other. Score = 24 + 12×roles (+10 if they co-move), capped at 88 (https://github.com/CIS-C0/RFSentinel/blob/main/docs/SIGNATURES.md).

### 3.3 Caveats
1. **Flock firmware changes (OTA):** the SoftAP went off around Dec 2025, and BLE signals "stopped working some time in the spring" of 2026. As of late 2026 the reliable signal is wildcard probe requests seen in monitor mode (https://github.com/colonelpanichacks/flock-you README). Treat every Flock signature as perishable: version the signature DB and ship updates OTA.
2. **Echo false positives:** addr1/addr3 matches are often an AP's probe response *to* some device with a matching OUI. flock-you says they "do misfire" and puts them in the lowest tiers.
3. **Generic module OUIs:** the community list is mostly Liteon, Silicon Labs, Espressif, USI and Samsung blocks (IEEE-verified above). Never alert on them alone.
4. **MAC randomization:** phones and many BLE devices rotate private addresses, so OUI matching works only on devices with public addresses (body cams, infrastructure). Locally-administered addresses (second hex digit 2/6/A/E) aren't OUIs, which makes `82:6B:F2` suspect. RF Sentinel links rotations through an advert-structure fingerprint (names, UUIDs, payload sizes, TX power, connectable flag; 1.5–30 s gap). CYT-NG matches only exact addresses.
5. **Geography:** Flock hardware is US/Canada (flock-you).
6. **Legal and ethics:** keep the scanner strictly receive-only. Don't connect to Raven GATT or read GPS characteristics; that's active access to someone else's device.
7. **Evidence:** a match is context, not proof (RF Sentinel).

### 3.4 Drones: FAA Remote ID (added 2026-12-25)
- **What's broadcast:** under 14 CFR Part 89, drones over 0.55 lb (and every Part 107 flight) must broadcast Remote ID. The FAA ended discretionary enforcement on 2024-03-16. Standard Remote ID drones send their serial number or session ID, position, altitude, velocity, and the **control station's** latitude, longitude and altitude. Add-on broadcast modules send the **take-off** location instead. https://www.faa.gov/newsroom/faa-ends-discretionary-enforcement-policy-drone-remote-identification ; https://www.faa.gov/sites/faa.gov/files/2021-08/RemoteID_Executive_Summary.pdf
- **Who can receive it:** the FAA designed the broadcast to be "compatible with existing personal wireless devices", so anyone in range can read it. Only the FAA can match a serial number to the registered owner; police can ask the FAA. https://www.federalregister.gov/documents/2021/01/15/2020-28948/remote-identification-of-unmanned-aircraft
- **Transports (ASTM F3411 / OpenDroneID):** Bluetooth 4 legacy adverts (every phone receives these), Bluetooth 5 long range (phone-dependent), Wi-Fi NAN, and Wi-Fi beacons (subject to Android's scan throttling, §4.2). The open-source OpenDroneID Android receiver (Apache-2.0) decodes all four and plots the operator or take-off point when it is sent. https://github.com/opendroneid/receiver-android
- **Limits:** drones under 0.55 lb flown recreationally, flights inside FAA-recognized identification areas, and some government flights may not broadcast, and non-compliant drones simply don't. A missing Remote ID signal is not proof that no drone is there. Receiving is legal; jamming, spoofing or disabling a drone is not (legal.md §3).

### 3.5 Personal trackers and the DULT standard (added 2026-12-25)
- **Built-in alerts:** since May 2024 iPhones (iOS 17.5+) and Android phones (6.0+, through Google Play services) alert on trackers that implement the joint Apple-Google unwanted-tracker specification. Android's alerts cover Find Hub tags and AirTags and offer a manual scan; a "Tracker traveling with you" alert can be paused for up to 24 hours. https://support.google.com/android/answer/13658562 ; https://support.apple.com/en-us/119874
- **Standard status:** the IETF DULT working group (Detecting Unwanted Location Trackers) is turning that spec into a standard. As of December 2026 it is **still a draft, not an RFC**: the accessory protocol is at draft-ietf-dult-accessory-protocol-01 (2026-10-27), the threat model at -06 (2026-12-10), and the "finding tracking tags" draft has expired. Trackers that don't implement it, including cheap GPS trackers with their own SIM, raise no phone alert at all. https://datatracker.ietf.org/group/dult/documents/
- **Implication for Ghost Kit:** the OS alerts are the first line; Ghost Kit's tracker sweep adds tags the OS misses and a log over time. A cellular GPS tracker doesn't advertise over BLE while idle, so a physical check of the car (§4 of living.md) is still needed.

---

## 4. Platform APIs for a passive scanner

### 4.1 Android BLE
- API: `BluetoothLeScanner.startScan(List<ScanFilter>, ScanSettings, ScanCallback)` or the `PendingIntent` overload for background delivery.
- **Start quota:** 5 `startScan` calls per 30 s per app. AOSP `AdapterService.DeviceConfigListener`: `DEFAULT_SCAN_QUOTA_COUNT = 5`, `DEFAULT_SCAN_QUOTA_WINDOW_MILLIS = 30 * SECOND_IN_MILLIS`. Exceeding it returns `SCAN_FAILED_SCANNING_TOO_FREQUENTLY` (`ScanController.java`, "is scanning too frequently"). The limit is silent on many OEM builds, so start one long-lived scan and never cycle it. https://android.googlesource.com/platform/packages/modules/Bluetooth/+/refs/heads/main/android/app/src/com/android/bluetooth/btservice/AdapterService.java
- **Long-scan downgrade:** `DEFAULT_SCAN_TIMEOUT_MILLIS = 10 * MINUTE_IN_MILLIS`. After 10 min an **unfiltered** scan is moved to `SCAN_MODE_OPPORTUNISTIC` with its filters removed, and a **filtered** scan is downgraded (`ScanManager.regularScanTimeout`). Opportunistic and first-match scans are exempt. https://android.googlesource.com/platform/packages/modules/Bluetooth/+/refs/heads/main/android/app/src/com/android/bluetooth/le_scan/ScanManager.java
- **Screen-off:** "Cannot start unfiltered scan in screen-off"; unfiltered scans are suspended while the screen is off. Screen-off duty cycles are 512 ms per 10,240 ms (low power) and 183 ms per 730 ms (balanced) (same file). **Implication:** always pass non-empty `ScanFilter`s for background operation, e.g. one per target company ID (`0x034D`, `0x09C8`, `0x04EC`), service UUID (`0xFC81`, `0xFE6B`, `0xFE6C`, `e8ccbb38-…`, `0x3100`–`0x3500` individually) and service data. Payload checks like `BWCDEVICE` that filters can't express are done in the callback. Also run a foreground service of type `connectedDevice|location`.
- **Permissions (target 31+):** `BLUETOOTH_SCAN` plus `ACCESS_FINE_LOCATION` if you derive location. With `usesPermissionFlags="neverForLocation"`, "some BLE beacons are filtered from the scan results", so **don't** use `neverForLocation` here. https://developer.android.com/develop/connectivity/bluetooth/bt-permissions
- Use `ScanSettings.SCAN_MODE_LOW_LATENCY`, `CALLBACK_TYPE_ALL_MATCHES`, `setLegacy(false)` to also receive extended adverts, and `setReportDelay(0)`.

### 4.2 Android Wi-Fi
- `WifiManager.startScan()` throttling: **Android 9+: each foreground app 4 scans per 2 minutes; all background apps combined 1 scan per 30 minutes.** Android 10+ has a developer toggle under Developer Options > Networking > Wi-Fi scan throttling. Requires `ACCESS_FINE_LOCATION`, `CHANGE_WIFI_STATE`, `ACCESS_WIFI_STATE`, and Location turned on (https://developer.android.com/develop/connectivity/wifi/wifi-scan).
- **Passive trick:** on Android 10+, `SCAN_RESULTS_AVAILABLE_ACTION` "will be sent for any full Wi-Fi scan performed on the device by the platform or other apps", so you can listen without calling `startScan()` (same page). `ScanResult.getInformationElements()` (API 30+) exposes beacon/probe-response IEs, which allows WPS and vendor-IE fingerprinting as RF Sentinel does.
- **Hard limit:** Android exposes only APs (beacons and probe responses). **No probe requests, no data frames, no monitor mode without root or external hardware**, so the current Flock signature isn't reachable. Options: a USB OTG monitor-mode adapter (RF Sentinel supports this), or an ESP32 bridged over BLE, USB serial or Wi-Fi.

### 4.3 Linux
- **BLE:** BlueZ over D-Bus, via `bleak` (`BleakScanner(detection_callback=..., scanning_mode="passive")`; passive mode needs BlueZ advertisement monitor support plus `or_patterns`) or `bluetoothctl`/`btmon` for raw HCI. lookout.py is a minimal bleak example (https://github.com/judcrandall/lookout.py). Reference: https://bleak.readthedocs.io/ (not fetched this session).
- **Wi-Fi managed scan:** `iw dev wlan0 scan` (root) returns beacons/IEs only.
- **Monitor mode:** `iw dev wlan0 set type monitor` (or `airmon-ng start wlan0`), hop channels 1/6/11 with `iw dev wlan0mon set channel N`, then sniff with scapy: `sniff(iface="wlan0mon", prn=cb, lfilter=lambda p: p.haslayer(Dot11ProbeReq))`. Parse `Dot11Elt` IDs into the same `2,12,127,221:…` fingerprint format. Alternatively run Kismet as the capture engine (CYT-NG consumes Kismet DB schema v11; https://github.com/ArgeliusLabs/Chasing-Your-Tail-NG). Use chipsets with solid monitor mode, e.g. MT7612U, MT7921AU, RTL8812AU (community knowledge, not verified this session).

### 4.4 ESP32
- **ESP32-S3 (XIAO):** flock-you's target. `esp_wifi_set_promiscuous(true)` with a callback that filters mgmt subtype 4; NimBLE passive scan at the same time; 2.4 GHz only (https://github.com/colonelpanichacks/flock-you).
- **ESP32-C5:** dual-band 2.4/5 GHz Wi-Fi 6 plus BLE (SignalSweep, https://github.com/B0z0dcl0wn/SignalSweep).
- **M5Stack Atom Lite:** eye-spy (https://github.com/simeononsecurity/eye-spy).
- RF Sentinel can pair with ESP32 "Sentinel Link" boards (https://cis-c0.github.io/RFSentinel). Ghost Kit can use the same split: the ESP32 does promiscuous sniffing and streams JSON lines over USB CDC or BLE GATT to the phone app.

---

## 5. Route planning: camera exposure and avoidance

### 5.1 Exposure model (proposed; parameters cited where possible)
- **Inputs per camera:** position, `direction` (one or more bearings, or none), `surveillance:zone`, `manufacturer`.
- **Capture geometry:** a sector (cone) with half-angle θ and range R, plus a small back buffer.
  - DeFlockHopper defaults: FOV 50° (θ = 25°), legacy range 120 m, back buffer 15 m, "on route" buffer 75 m (`src/services/routingConfig.ts`).
  - The commonly cited ALPR read range is about 30–100 ft (9–30 m) for plate OCR. Use **R = 50 m (conservative) to 120 m (paranoid)**, θ = 25–35°. (No vendor spec was found this session; treat ranges as tunable.)
  - Cameras **without** `direction`: use a circle of radius R (about 6% of OSM ALPRs lack `direction`: 151,493 of 162,081 have it, per taginfo).
- **Directional capture:** a fixed ALPR facing bearing φ reads plates of vehicles **driving away from it** (rear plate, motion along φ) or **towards it** (front plate, motion along φ+180°), depending on the install. Count a route segment as exposed if it intersects the sector **and** the segment heading is within ±45° of φ or φ+180°. That excludes cross-streets clipping the cone.
- **Score:** `exposure = Σ_cameras w_manufacturer · 1[segment ∩ sector ≠ ∅ ∧ heading-match]`. Report the count of unique cameras, plus Flock-network cameras separately, because Flock's national sharing makes those higher-impact.
- **Implementation:** snap cameras to OSM ways at build time (nearest way within 30 m whose bearing matches the camera's facing ±60°). Precompute a per-edge `alpr_count` and penalize per edge. That's far cheaper and more precise than polygon intersection at request time.

### 5.2 Engine support

| Engine | Mechanism | Limits / notes | Source |
|---|---|---|---|
| **GraphHopper** (Apache-2.0) | Per-request `custom_model` with `areas` (GeoJSON FeatureCollection of Polygon features, each with an `id`) and `priority: [{"if":"in_<id>","multiply_by":"0"}]` (block) or `"0.05"` (penalty). POST /route with `"ch.disable": true`. | "this only works for custom profiles and so far only for POST /route". With an LM (hybrid) profile, request changes may only *increase* weights; otherwise use `lm.disable=true`. No documented cap on area count, but performance scales with polygon count. Better: build-time encoded value plus a server-side custom model. | https://github.com/graphhopper/graphhopper/blob/master/docs/core/custom-models.md |
| **Valhalla** (MIT) | `exclude_locations` (same format as locations; "mapped to the closest road or roads and these roads are excluded") and `exclude_polygons` (rings or a FeatureCollection; "Roads intersecting these rings will be avoided") | Defaults: `max_exclude_locations: 50`, `max_exclude_polygons_length: 10000` m total perimeter, `max_exclude_polygons_vertices: 100`. **Hard exclusion only, no soft penalty.** Raise limits when self-hosting. | https://github.com/valhalla/valhalla/blob/master/docs/docs/api/route/api-reference.md, https://github.com/valhalla/valhalla/blob/master/scripts/valhalla_build_config |
| **BRouter** (MIT) | Query params `nogos=lon,lat,radius,weight|...` (circle in metres; optional **weight**, which makes it a soft penalty), `polylines=lon,lat,...,weight|...`, `polygons=lon,lat,...,weight|...` | Offline Android app with on-device segments; nogos map directly to cameras | https://github.com/abrensch/brouter (`brouter-server/.../ServerHandler.java`) |
| **OSRM** (BSD-2) | Only `exclude={class}` for classes defined in the Lua profile at preprocessing time | No runtime polygons or points. You'd have to bake camera edges into the profile and re-run preprocessing. | https://github.com/Project-OSRM/osrm-backend/blob/master/docs/http.md |

### 5.3 Recommended path: "route avoiding ALPRs"
1. **Data:** nightly osmium filter (or self-hosted Overpass) → `cameras.geojson` (ODbL) → edge-snapping job → `edge_id → [camera ids, weights]`.
2. **Server routing:** self-host **GraphHopper**.
   - (a) Fast path: write camera counts into the graph at import, e.g. a custom tag on the OSM way in a preprocessed PBF, or a custom encoded value. Then expose a server-side custom model with `priority` `multiply_by` `0.05^count`-style rules and a user `p_avoid_strength` parameter, which keeps CH/LM usable.
   - (b) Flexible path: per-request `areas` built from camera sectors inside the route corridor's bbox, with `ch.disable:true`.
   - Return K alternatives scored with the §5.1 exposure function.
3. **Offline/mobile:** **BRouter** with `nogos` generated from cameras near the corridor (soft weight for "minimize", no weight for "hard avoid"). Or ship a GraphHopper-Android graph that has the camera penalty baked in.
4. **Valhalla** if you already run it: `exclude_polygons` with raised `service_limits`. Fine for hard-avoid only.
5. **Output:** "N cameras on fastest route vs M on avoidance route, +X min". This mirrors DeFlockHopper's comparison UI (`src/components/panels/RouteComparison.tsx`).

---

## Appendix: verification log (2026-12-12)
- Cloned at depth 1: FoggedLens/deflock, deflockhopper_maps, deflock-app, colonelpanichacks/flock-you, CIS-C0/RFSentinel.
- Overpass: bbox query → 1,175 elements (overpass.deflock.org); GA state `out count` → 10,545 nodes; overpass-api.de returned 502 "at capacity" once.
- `cdn.deflock.me/alpr-counts.json` → us 148,704; `cdn.deflock.me/regions/index.json` live; `data.dontgetflocked.com/cameras.geojson.gz` 200 OK, 39,883,907 bytes.
- taginfo `surveillance:type=ALPR` = 162,081.
- IEEE oui.csv lookups for every OUI in §3.2.
- Atlas of Surveillance CSV parsed: 15,239 rows, 3,865 ALPR.
- 2026-12-25: added §3.4 (Remote ID; FAA, Federal Register, OpenDroneID receiver README) and §3.5 (unwanted-tracker alerts; IETF DULT datatracker). Link check: every source URL answered except API endpoints that need a query (Overpass, dontgetflocked API and tiles) and sites that block automated fetches (MuckRock, Sierra Vista).
- Not found: GainSec primary Raven write-up, rfparty repo, "Yellow Box", an EyesOnFlock repo, and the vendor's official Flock read-range spec.
