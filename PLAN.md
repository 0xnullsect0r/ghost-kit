# Ghost Kit: app plan

Status: APPROVED 2026-12-17, relayed through Aetheris. Build in milestone order (§9).

Ghost Kit is an open-source Android privacy kit. It combines:

1. **Detector**: a passive Wi-Fi/BLE scanner (plus optional radar and ESP32 add-ons). It flags trackers, police equipment, surveillance hardware and drones, learns real and false spots, and drops expiring pins on the map.
2. **Guides**: the Ghost Kit "system of living", five layers of interactive checklists rated by real effectiveness.
3. **Map**: detections, pins and the ALPR camera map, built on Blindspot's engine, with handoff to Blindspot for routing.

It also ships an Android Auto surface, a Wear OS companion, a background service, and a section on aricummings.com. It is a clean-room, open-source alternative to an existing closed-source detector app ("the original app"), and it has to be clearly better: honest, stable and battery-aware.

---

## 1. Decisions (from Ari, 2026-12-17)

| Topic | Decision |
|---|---|
| Name / package | **Ghost Kit**, `dev.nullsect0r.ghostkit` (Wear: same applicationId, see §4) |
| Repo | **Public GitHub, `github.com/0xnullsect0r/ghost-kit`, public from day one.** The old research repo moves separately to `ghost-kit-research`. No secrets, private data, decompiled code, APK or original-app data in the tree or history, ever |
| Licence | Code **AGPL-3.0-or-later**. Guides **CC BY-SA 4.0**. Signature database **CC BY-SA 4.0** (with ODbL for anything derived from OSM) |
| Accent / icon | **Phosphor green** (the builder proposes an exact hex, checked for contrast in dark and light, added to `nullsector-brand` and `packages/brand`). Icon: **ghost silhouette with radar arcs**, in the Lapboard-style icon family |
| Detection scope | **All categories in v1; trackers and police gear first.** Order: trackers → police gear (body cams, in-car gear, Raven) → drones (Remote ID) → consumer cameras / hidden-camera sweep → ALPR. ALPR presence comes mainly from the **map**, because Flock is nearly invisible to a phone since its late-2025 firmware changes |
| ESP32 sensor | **Optional add-on, later milestone.** Reuses the `ghostsensor` firmware idea from the research repo to see Flock probe requests. The phone app must work fully without it |
| Radar | **Plug-in radar source; Valentine One Gen2 first** (published ESP-over-BLE protocol). Ari has no detector yet. Others (Uniden, Escort, Cobra) only if a documented link exists |
| Guides | **Interactive layer checklists with progress and a per-layer "ghost score"**, backed by offline articles and the ratings table. No account, nothing sent anywhere |
| Blindspot | **Shared engine library + handoff + sightings.** Blindspot's engine (camera model, feed parser, merge, index, zones, scoring) becomes a shared library. Ghost Kit shows the camera map and its own pins. Routes hand off to Blindspot. Ghost Kit pins appear on the Blindspot map and feed its avoidance |
| Background | **Three modes: Drive, Walk (default), Low power**, plus an **"Always-on full scanning" option**. Drive starts automatically on car Bluetooth or when Blindspot starts navigating |
| Learned flags | **Uniden-style.** Manual Real/False on every alert, plus **auto-learn after 3 passes**: a fixed signal seen at the same spot on 3 separate trips and never marked real is muted there (undo-able, "muted N times"). Spot radius about 150 m. Muting applies per signal kind |
| Pins | Detections become map pins (e.g. a police car parked around a corner). **Pins expire after 7 days without a new detection; a fresh detection resets the timer.** Confirmed fixed infrastructure (cameras) persists while confirmed |
| Sharing | **Off by default.** When on, confirmed fixed cameras can be submitted to **OpenStreetMap** (feeds DeFlock and Blindspot). Mobile detections are shared only as a **file or QR code** handed to friends. **No live crowd-sourced police-sighting server** (Play risk; Google pulled ICE-sighting apps in Oct 2025) |
| Logging / privacy | **Local only, zero telemetry.** Encrypted database (key in Android Keystore). Raw scan history auto-deleted after **30 days**. Pins, learned spots and marks are kept until they expire or are deleted. One-tap "wipe everything". Encrypted export |
| Android Auto | **Alerts and pins inside Blindspot's existing Android Auto navigation screen**, plus a small **Ghost Kit POI-category car app** (list and map of recent detections). If Google rejects the POI app, the Blindspot path still works |
| Wear OS | **Companion, not standalone.** Distinct haptic pattern per alert kind, a tile (scan state, last detection, one-tap mode switch), a complication (today's threat count), and **Real/False buttons on the alert**. Ari has a Pixel Watch 4 |
| Distribution | **GitHub releases with self-updater + Google Play** (closed test, then production) **+ F-Droid** once there's history. Same flavours as Blindspot (`github`, `play`). **No iOS** |
| Play positioning | The listing presents it as a privacy and tracker-safety app (tracker alerts, drone awareness, surveillance-camera map, privacy guides). Police-gear detection is a feature, not the headline |
| Website | **ghostkit.aricummings.com** in the unified design system, phosphor green. Landing page, downloads/testers (like Blindspot), the **guides rendered from the same Markdown as the app**, and a public **signature list with sources** |

## 2. Clean-room rules (legal safety for the open-source release)

The original app was analysed (step 1) **only to produce a written spec**, `re/SPEC.md`, and summarised in §12. Implementation is written from that spec and from public sources.

- **Never copy** the original's code, signature/classification database contents, strings, artwork, icons, layouts, name or branding. Builders read `re/SPEC.md` (prose) and public sources, **not** `re/out/` (decompiled output).
- **Kept local and git-ignored**:
  - the original app's package (any `*.apk`)
  - `re/out/` (decompiled output)
  - `re/tools/bin/` (jadx, apktool)
  - any `*.apk`
  
  `re/SPEC.md` and `re/README.md` can also stay local. Commit nothing from `re/` unless Ari asks; the plan has the summary.
- The signature database is built from **public sources only**, each entry with a `source` URL (§6). Where the original's data would have helped but is off limits, §6 lists what we use instead.
- Reuse of open-source code is fine with attribution and a compatible licence:

| Project | Licence | What we take |
|---|---|---|
| AirGuard | Apache-2.0 | Tracker detection ideas/code |
| OpenDroneID receiver-android | Apache-2.0 | Remote ID parsing |
| RF Sentinel | GPL-3.0, combinable with AGPL | Ideas/code. Not its name or logo |
| flock-you | MIT | Logic only. Its uncited datasets are re-derived, not copied |

  Keep NOTICE files and credit them in `THIRD_PARTY.md`.

## 3. Honest capability statement (goes in the README and the app's "What this can't do")

A stock Android phone **can** see:
- BLE advertisements: names, service UUIDs, manufacturer data, public-address OUIs.
- Wi-Fi access-point scan results: SSID, BSSID/OUI, capabilities, information elements on API 30+.
- Remote ID drones on BT4 legacy (all phones), and on Wi-Fi beacon/NaN on supported phones.
- Bluetooth Classic devices during discovery.

A phone **cannot**:
- see Wi-Fi probe requests or use monitor mode, which is why Flock's main remaining signal needs the ESP32;
- detect radar or lidar (that needs a radar detector);
- see cellular IMSI catchers reliably without root or external hardware (point to EFF Rayhunter);
- see cameras that don't radiate;
- defeat MAC randomisation: phones and trackers rotate addresses, so we classify on payload and company IDs, not MACs.

Detection is **evidence, not proof**; every alert shows its confidence and its reason.

## 4. Architecture and stack

- **Kotlin + Jetpack Compose**, Material 3 themed by the shared brand tokens (`brand/tokens.json` generated like Blindspot's `scripts/gen-tokens.py`). minSdk 29, targetSdk 36 (same as Blindspot).
- Lapboard/Blindspot structure: `app/` + `core/` plus feature modules. Coroutines/Flow, Room + SQLCipher (or Room with Keystore-wrapped key via `androidx.sqlite` + SQLCipher community build), kotlinx.serialization, MapLibre Native (same as Blindspot), no GMS in the `github` flavour. GMS (Wear Data Layer) only in the `play` flavour and the wear module.
- **Shared engine**: Blindspot's `core` is split into a publishable library, `blindspot-engine`. It contains the geo model, camera feed parser, merge rule, `CameraIndex`/RTree, zones and scoring. It stays in the route-planner repo (`apps/android/engine/`). Ghost Kit consumes it as a **git submodule pinned to a Blindspot tag**, via Gradle `includeBuild`. F-Droid builds submodules, so this stays reproducible. Any change to the engine is made in the Blindspot repo first. Ghost Kit does **not** bundle Valhalla. Routing is a handoff to Blindspot (intent with destination + "avoid Ghost Kit pins"); if Blindspot isn't installed, a "Get Blindspot" link appears.
- **App-to-app channel (on device, no network)**: Ghost Kit exposes a `ContentProvider` (`dev.nullsect0r.ghostkit.pins`) and a live-alert broadcast, both guarded by a **signature-level permission**. Ghost Kit and Blindspot are signed with the same key, as Blindspot's own car-contract service already does. The provider serves pins in the Blindspot camera-feed schema extended with sighting fields (§7). Blindspot reads them into its map, its avoidance and its Android Auto screen.

### Repo layout (`github.com/0xnullsect0r/ghost-kit`)

```
README.md  LICENSE (AGPL-3.0)  LICENSE-content (CC BY-SA 4.0)  THIRD_PARTY.md
CONTRIBUTING.md  SECURITY.md  CODE_OF_CONDUCT.md  PRIVACY.md  PLAN.md
.github/            CI (build, test, style guard, no-GMS guard on github flavour, signature-DB validator), issue/PR templates incl. "new signature" form
apps/android/
  app/              phone app (Compose UI, navigation, settings, onboarding)
  core/             models, classifier, rules engine, learned-spots + pin logic (pure Kotlin, unit-tested)
  scan/             scanner service: BLE, Wi-Fi, BT Classic, Remote ID sources, scheduler, modes
  sources-radar/    radar plug-in API + Valentine One Gen2 adapter
  sources-esp32/    ESP32 ghostsensor link (BLE GATT / USB serial)
  data/             Room + SQLCipher, retention jobs, export/import
  guides/           guide renderer + checklist state (content from /content)
  car/              Ghost Kit POI CarAppService (play flavour only)
  wear/             Wear OS companion (tile, complication, haptics, alert actions)
  engine/           -> git submodule: route-planner (blindspot-engine via includeBuild)
content/guides/     Markdown guides + checklist YAML (CC BY-SA), shared with the website
signatures/         signatures.yaml (+ JSON build), one entry per signature with source URL; schema + validator
firmware/ghostsensor/  ESP32 firmware (moved/forked from ghost-kit-research)
docs/spec/          contracts: signature schema, pin feed, app-to-app provider, alert rules, radar plug-in
store/  fastlane/   Play listing, F-Droid metadata
re/                 git-ignored except re/README.md stating the clean-room rule (see §2)
```

## 5. Features

### 5.1 Detector
- **Sources**:
  - BLE scanner: filtered scans for screen-off; unfiltered when the screen is on or in Drive mode.
  - Wi-Fi scanner: within throttling limits, plus a passive listener for other apps' scans.
  - BT Classic discovery: Drive mode.
  - Remote ID: BLE legacy (+ Long Range where supported), Wi-Fi beacon/NaN.
  - Radar plug-in.
  - ESP32 plug-in.
- **Classifier** (in `core`, pure Kotlin): matches the signature DB (OUI prefix, BLE name regex, service UUIDs, company ID + payload patterns, SSID regex, Wi-Fi IE patterns, Remote ID frames).
  - Each match has a category, vendor and confidence.
  - **Co-occurrence inference**: two or more police-type devices moving together → "likely patrol vehicle".
  - **Follower logic**: the same tracker or device seen over ≥ N minutes across ≥ M km or ≥ 3 distinct places → "following you" (AirGuard-style; works on rotating trackers via payload-based identity windows).
- **Alert rules**:
  - per-category enable/disable and sound/haptic;
  - an RSSI trend ("getting closer");
  - cooldowns;
  - **learned-spot suppression** (§7).
  
  Every alert shows *why*: which rule, which signal, confidence.
- **Watchlist**: pin a specific device (e.g. "my own AirTag" to ignore, or "that van" to always alert).
- **Live screen**: radar-style list sorted by threat and proximity, filter chips per category, detail sheet with signal history graph, Real/False buttons, "add to watchlist", "show on map".
- **Hidden-camera sweep**: a guided room sweep that lists Wi-Fi/BLE devices whose OUI or name matches consumer camera makers, with honest limits (it can't find a non-radiating camera; it suggests a lens-reflection check with the flashlight).

### 5.2 Map
MapLibre with Blindspot's offline basemap packs: download the same PMTiles state packs, or reuse Blindspot's if installed. Layers:
- ALPR cameras (Blindspot engine, DeFlock/OSM);
- Ghost Kit pins (live, expiring);
- learned spots (muted/confirmed);
- your trips (optional).

Tap a pin for its detail; "Route around with Blindspot".

### 5.3 Guides
Five layers from the research repo, ported into `content/guides/` (CC BY-SA). The research repo's `LIVING.md`, `RATINGS.md`, `research/notes/*.md`, `LEGAL.md` and `THREAT_MODEL.md` are Ari's own material, reused freely.
- Each layer has a checklist (one-time setup, habits, sensitive-trip protocol, maintenance), every item linked to an article and its 0–5 rating, cost and legality.
- Per-layer **ghost score** = weighted completion by rating. An overall score sits on the home screen.
- Anti-stalker checklist that links straight into a tracker sweep.
- Ground rules carry over: legal only, no tampering, no jammers or plate covers; LEGAL.md is surfaced in-app.
- Offline, versioned with the app. The site renders the same files.

### 5.4 Background service
- Foreground service with types `connectedDevice|location`, a persistent notification showing mode and counts, and actions to pause or switch mode. Location is used only to place pins and learned spots.
- **Modes**:

| Mode | Behaviour |
|---|---|
| Drive | Full-rate BLE + Wi-Fi at the throttling ceiling + BT Classic + radar/ESP32. Auto-start on chosen car Bluetooth / Blindspot navigation start, auto-stop 5 min after disconnect |
| Walk (default) | Duty-cycled BLE with filters + periodic Wi-Fi |
| Low power | Screen-off filtered BLE / opportunistic scanning only |
| Always-on full (opt-in) | Drive-level scanning at all times, with a battery warning |

- Battery target: Walk ≤ ~4%/h on a Pixel; measured in the field test. On Android 15+, boot start follows FGS-at-boot restrictions: it resumes on first unlock or the car connection instead of at BOOT_COMPLETED where blocked.
- A tip in onboarding/settings explains the developer-options Wi-Fi throttling toggle (optional, for faster Wi-Fi scanning).

### 5.5 Android Auto
- **Blindspot path (primary)**: Blindspot's existing navigation CarAppService subscribes to Ghost Kit's signature-guarded alert broadcast/provider. It shows a compact alert row/toast on the nav screen and draws Ghost Kit pins on the car map. This needs a Blindspot change (§9, M6).
- **Ghost Kit POI app (secondary, play flavour)**: `androidx.car.app.category.POI`, MapWithContentTemplate / PlaceListMapTemplate of recent detections and pins, with one action, "Navigate with Blindspot". Alert notifications in the car only for "imminent, on the route" items (rule IN-1). Submitted to Play review; outcome not guaranteed.

### 5.6 Wear OS (Pixel Watch 4)
- `wear` module, same applicationId (Play multi-form-factor, the version-code scheme copied from the Aetheris app).
- Phone → watch over the Data Layer (play flavour). In the GMS-free github flavour, it falls back to bridged notifications with Real/False actions.
- Per-category **haptic patterns**:

| Kind | Pattern |
|---|---|
| Tracker | 3 short |
| Police gear | long-short-long |
| Drone | 2 rising |
| Radar | rapid 5 |

- **Tile**: scan mode, last detection, mode toggle. **Complication**: today's count. Alert screen with big Real / False buttons, synced back to the phone.

### 5.7 Website (ghostkit.aricummings.com)
Built in `~/aricummings.com` the way the Blindspot tenant was (project content, downloads, testers, admin overview):
- landing page;
- downloads (GitHub release + Play testers);
- guides rendered from `content/guides/` (pulled at build from the public repo tag);
- signature list (from `signatures/` JSON, with sources);
- privacy page;
- link to Blindspot.

Phosphor green accent; the favicon equals the app icon.

## 6. Signature database (our own, public sources only)

`signatures/signatures.yaml`. Each entry has:
- `id`, `category`, `vendor`;
- `radio` (ble/wifi/btc/rid/radar/esp32);
- `match` (oui[], name_regex, service_uuid[], company_id + payload mask, ssid_regex, wifi_ie);
- `confidence`, `source` (URL), `added`, `last_verified`;
- `status` (active / reported-dead), `notes`.

CI validates the schema, regex safety and that every entry has a source. The seed comes from the research repo's `ghostmap/ghostmap/data/signatures.json`, which is already sourced and is Ari's own work.

| Category | Public sources we use | Where the original app's data would help (off limits) |
|---|---|---|
| Trackers (AirTag/Find My, Google Find My Device network, Tile, SmartTag, Chipolo, Pebblebee) | Apple's Find My network accessory spec / tracker-detection spec (Apple + Google DULT IETF draft), AirGuard source and papers (Apache-2.0), Bluetooth SIG company IDs | Little; public specs are good |
| Police gear: body cams (Axon, Motorola/WatchGuard, Digital Ally), in-car routers (Cradlepoint, Sierra), printers, radar units, radios | IEEE OUI registry, FCC ID filings (device names and BT/Wi-Fi modules), vendor manuals and ads, RF Sentinel / flock-you notes (cited), GainSec research | Their curated vendor/device lists and observed BLE names. We use FCC and OUI data plus our own field captures (Yukon test) |
| Raven / gunshot audio sensors | GainSec / Jon Gaines published UUIDs | — |
| ALPR (Flock, Motorola/Vigilant, Genetec, others) | DeFlock/OSM map (ODbL) via the Blindspot engine; OUI B4:1E:52; flock-you research (probe IE needs ESP32) | Any newer Flock signals they found. We rely on the map + ESP32 |
| Drones | ASTM F3411 / FAA Remote ID, OpenDroneID receiver (Apache-2.0); DJI DroneID is not attempted (proprietary, needs SDR) | — |
| Consumer cameras (hidden-camera sweep) | IEEE OUI for camera makers (Wyze, Hikvision, Dahua, Tuya modules, Espressif with camera names), community camera SSID patterns (cited) | Their camera list |
| Speed / red-light cameras | OSM `highway=speed_camera` / `enforcement` relations via the Blindspot pipeline | Their speed-camera layer |

**Contributions**: anyone can open a "new signature" issue/PR with a source URL or a field capture (exported from the app as a JSON snippet, with MACs truncated to OUI and no location). Maintainer review is required; CI checks it.

## 7. Data model, learned spots, pins, privacy

Room entities (all in the encrypted DB):

| Entity | Fields | Retention |
|---|---|---|
| `Observation` (raw) | id, time, radio, address-hash (salted, rotating daily), oui, name, uuids, company_id, payload digest, rssi, lat/lon (coarse ± accuracy), trip_id | **30 days**, then deleted |
| `Detection` | id, signature_id(s), category, vendor, confidence, first/last seen, best rssi, location, trip_id, reason, user_mark (none/real/false), watchlist_id | Until its pin expires / user deletes |
| `Pin` | id (`gk:<uuid>`), category, kind (`mobile` / `fixed`), lat/lon, radius, first_seen, **last_seen**, **expires_at = last_seen + 7 d** (mobile), confirmed (bool), detection_count, signature_ids, note, shared (bool) | Mobile: deleted at `expires_at`. Fixed: kept while confirmed |
| `LearnedSpot` | id, lat/lon, radius 150 m, signal key (signature_id + stable payload features or category), state (`muted` / `confirmed`), pass_count, distinct_trip_ids, last_pass, origin (`manual` / `auto`) | Until the user removes it; auto-muted spots decay after 90 days without a pass |
| `Trip` | id, start/end, mode | 30 days |
| `WatchlistEntry` | id, label, matcher, action (ignore/always-alert) | User-managed |

**Pin rules.**
- A detection with a location creates or extends a pin. A same-category detection within the pin radius (default 100 m; 200 m for vehicles) merges into it, increments the count, and sets `last_seen = now` and `expires_at = now + 7 d`.
- No new detection within 7 days → the pin is removed by a daily WorkManager job, and again on app start.
- Fixed infrastructure (ALPR/cameras/Raven) becomes `kind = fixed`. It persists while `confirmed` is true (user marked Real, or matched to an OSM camera). Marking it False removes it and creates a muted LearnedSpot.

**Learned-spot rules (Uniden-style).**
- Marking an alert **False** creates a `muted` spot for that signal key. Future matching alerts there are suppressed: logged, counted as "muted N times", with no sound or haptic.
- Marking it **Real** creates a `confirmed` spot. Future alerts there are flagged as known and, for fixed gear, raised in confidence.
- **Auto-learn**: the same signal key at the same spot on **3 distinct trips**, never marked Real → auto-muted, shown in a "learned" list with undo. Mobile police gear never auto-mutes. A *new* signal at a muted spot still alerts.

**Feeding Blindspot.**
- The signature-guarded provider exports the active pins as a GeoJSON FeatureCollection in Blindspot's camera-feed schema: `source: "ghostkit"`, `id: "gk:…"`. Added fields:
  - `kind` (fixed/mobile)
  - `category`
  - `expires_at`
  - `detection_count`
  
  Unknown fields are already ignored by Blindspot, so it stays backward-compatible.
- Fixed pins merge with OSM cameras via Blindspot's existing merge rule.
- **Mobile pins** are drawn as a distinct "sighting" layer. They feed avoidance as **soft zones** (penalty, not a hard block) until they expire.
- Muted spots are never exported.
- Spec: `docs/spec/pin-feed.md`, mirrored into Blindspot's `docs/spec/camera-feed.md`.

**Privacy.**
- Local only. No analytics, no crash reporting, no network except:
  - basemap/pack downloads;
  - signature DB updates from the public GitHub repo (signed, opt-out);
  - the self-updater (github flavour);
  - the user's own OSM submissions.
- DB encrypted with SQLCipher. Key wrapped by the Android Keystore; optional biometric lock on the app.
- Exports: encrypted `.gkx` (passphrase) for backup; plain GeoJSON pin file / QR for sharing with friends.
- Sharing is off by default. OSM submission is per item with a preview, through Blindspot's OSM OAuth/PKCE client pattern.
- "Wipe everything" deletes the DB, key and caches.
- Observations store a salted address hash, never raw MACs. Exported captures keep only the OUI.

## 8. Risks and Android limits

| Risk | Mitigation |
|---|---|
| Wi-Fi scan throttling (4 per 2 min foreground, 1 per 30 min background) | Spend the budget in Drive mode; listen passively to other apps' scans; explain the developer-option toggle |
| BLE: unfiltered scans pause with the screen off; >5 scan starts per 30 s silently throttled | ScanFilters for screen-off (UUIDs, company IDs, OUI-irrelevant); one long-running scan, not restarts; opportunistic mode in Low power; a scheduler with a start-rate guard |
| MAC randomisation | Classify on payload, company IDs, UUIDs, names; follower identity from payload windows (AirGuard method) |
| Wi-Fi Aware (NaN Remote ID) only on some phones; it pauses while a hotspot or Wi-Fi Direct is in use, hides the peer's MAC and gives no RSSI | Optional source: only where `FEATURE_WIFI_AWARE` and `isAvailable`, re-attached on `ACTION_WIFI_AWARE_STATE_CHANGED`; passive subscribe in Drive and screen-on Walk only; BLE and beacon Remote ID cover every phone |
| No monitor mode → Flock probe requests invisible | Say so; rely on the map; optional ESP32 |
| Flock/vendors change firmware; signatures die | `status` + `last_verified` per signature; DB updates out of band from app releases |
| False positives (Espressif/generic chip OUIs, phones) | Confidence weighting, co-occurrence, learned spots, user marks; generic chip OUIs never alert alone |
| Google Play policy (police-detection apps, ICE-sighting removals, background location review, FGS type declarations) | Tracker-safety framing; no live sighting server; prominent disclosure + declaration video; GitHub + F-Droid always available |
| Android Auto has no detector category; sideloaded apps don't run in real cars | Primary path through Blindspot; POI app as a bonus |
| Wear Data Layer needs GMS | play flavour uses it; github flavour falls back to bridged notifications |
| Android 15+ FGS-at-boot restrictions | Resume on unlock / car connect |
| Battery | Modes, measured budgets, a battery card in settings |
| Legal/clean-room | §2 rules; contributors sign off (DCO) that they didn't copy from the original app |
| Shared engine coupling with Blindspot | Pin to tags; engine changes go through Blindspot's CI first |
| Valentine One protocol details | Implement from the public ESP spec / open projects; test with a borrowed or bought V1 Gen2 (ask Ari before buying) |

## 9. Milestones

Each milestone ends with tests green in CI and a short status in `docs/status.md`.

- **M0: Repo and brand.**
  - Public repo `0xnullsect0r/ghost-kit` with README (honest capability statement), LICENSE, LICENSE-content, CONTRIBUTING (DCO, signature PR rules, clean-room rule), SECURITY, PRIVACY, CODE_OF_CONDUCT, THIRD_PARTY.
  - `.gitignore` covering `re/` contents and `*.apk`. A CI check fails if any `*.apk`/`*.dex`/`*.aab` or any path under `re/` is ever tracked.
  - Gradle skeleton (`app`, `core`, `scan`, `data`, `guides`), flavours `github`/`play`, no-GMS guard, style guard.
  - Phosphor green tokens, ghost + radar icon (mark + adaptive icon + monochrome + Wear), splash.
- **M1: Shared engine.**
  - In the route-planner repo: extract `blindspot-engine` from `core` (no behaviour change; Blindspot's tests stay green), tag it.
  - In Ghost Kit: add it as a submodule + `includeBuild`.
- **M2: Signatures and classifier.**
  - `signatures.yaml` schema, validator, seed from the research repo, plus sourced tracker / body-cam / Raven / Remote ID / consumer-camera entries.
  - Classifier, co-occurrence and follower logic in `core`, with unit tests on fixture advertisements.
- **M3: Scanner and background service.**
  - BLE, Wi-Fi, BT Classic, Remote ID sources; the four modes; FGS; car-BT auto Drive.
  - Permissions onboarding with the prominent disclosure.
  - Live screen, detail sheet, alerts with reasons, watchlist.
- **M4: Data, learned spots, pins, privacy.**
  - Encrypted Room, retention jobs, the 7-day pin expiry, Real/False marks, auto-learn after 3 trips, muted list with undo.
  - Export/import, wipe.
- **M5: Map.**
  - MapLibre + packs (shared with Blindspot), camera layer via the engine, pin and learned-spot layers.
  - "Route around with Blindspot" handoff.
- **M6: Blindspot integration** (changes in both repos).
  - The signature-guarded pin provider + alert broadcast.
  - Blindspot reads Ghost Kit pins (sighting layer, soft avoidance zones) and shows alerts and pins on its Android Auto navigation screen.
  - Blindspot's "start navigation" tells Ghost Kit to enter Drive mode.
- **M7: Guides.**
  - Port the research content to `content/guides/`, the checklist engine, ghost score, anti-stalker flow into the tracker sweep, LEGAL surfaced in-app.
- **M8: Wear OS.**
  - Wear module, haptics, tile, complication, Real/False on the watch, notification bridging fallback.
- **M9: Android Auto POI app** (play flavour) and Play review submission.
- **M10: Add-ons.**
  - Radar plug-in API + Valentine One Gen2 adapter.
  - ESP32 ghostsensor link (firmware moved into this repo, BLE GATT protocol spec).
- **M11: Website.** ghostkit.aricummings.com tenant: landing page, downloads/testers, guides, signature list, privacy.
- **M12: Release.**
  - GitHub release + self-updater.
  - Play closed test (data safety form, background location + FGS declarations, video), then production.
  - F-Droid submission after the required history.
- **M13: Field test** on Ari's Yukon (§10) and tuning.

## 10. Test plan

- **Unit** (`core`): signature matching per category on recorded fixture advertisements/scan results; regex safety; co-occurrence and follower logic; pin merge/expiry (time-travel clock: day 6 detection resets, day 7 + 1 min expires, fixed confirmed persists); learned-spot auto-learn (3 distinct trips, not 3 passes on one trip; mobile police never auto-mutes); retention (30-day delete).
- **Contract**: pin-feed GeoJSON validated against Blindspot's camera-feed parser via the shared engine; provider permission rejects a differently signed caller.
- **UI**: Roborazzi screenshot tests + accessibility checks on every designed state (as Blindspot does); TalkBack labels.
- **Emulator**: GMS-free AOSP image for the github flavour; Wear OS emulator; Desktop Head Unit for the POI app and Blindspot's alert row.
- **Battery**: Batterystats over 1 h per mode on a Pixel.
- **Privacy**: a network-traffic check (no requests other than the allowed ones); the DB file is not readable without the key; wipe leaves nothing.
- **Clean-room check**: script that greps the repo for distinctive tokens listed in `re/SPEC.md`'s local "do not use" list (kept outside git) before each release.

### Field-test checklist (Ari's GMC Yukon)
1. Phone mounted and charging; Ghost Kit in Drive mode auto-started on Yukon Bluetooth. Blindspot navigating in Android Auto on the Yukon head unit; check the Ghost Kit alert row and pins appear there.
2. Own devices: carry a known AirTag/Tile/SmartTag (Ari's or borrowed) in the cabin for 20 min across 3 places. The follower alert fires, and Real/False works on phone and watch.
3. Drive past known DeFlock-mapped Flock cameras: the map layer shows them and approach alerts fire from the map; note any RF hit (expect few without ESP32).
4. Patrol presence: note any body-cam/in-car gear alerts near police stations or parked cruisers (public roads only, no stopping to follow). Check the pin appears, then re-check it after 7 days for expiry/renewal.
5. Learned flags: pass the same false-positive spot (e.g. a shop with a matching OUI) on 3 separate trips; confirm it auto-mutes and undo works.
6. Drone: if any Remote ID drone is flying legally nearby (e.g. a park), check it appears.
7. Battery: note % used per hour in Drive and Walk.
8. Wear: haptic patterns are distinguishable without looking; the tile mode switch works.
9. Drive with phone screen off for 30 min: BLE detections keep arriving (filtered scan path).
10. Export captures for any unknown suspicious device (OUI only, no MAC) for signature review.

Safety: the driver never handles the phone while moving. Only Android Auto and the watch are used while driving.

## 11. Acceptance checks (v1.0)

- [x] Public repo is clean: no APK, decompiled code or original-app data in any commit (CI guard + manual `git log --all` audit). *(2026-12-27: guard ok; all 388 paths in history audited, none under re/ or binary)*
- [ ] Detects an AirTag, Tile and SmartTag, and raises a follower alert within 15 min of co-travel.
- [ ] Detects a Remote ID drone (BT4 legacy) on Ari's phone.
- [x] Classifier unit tests cover every signature category; every signature has a source. *(ClassifierTest: everyCategoryWithSignaturesIsCoveredByAFixture, everySignatureHasAPublicSourceAndDates; build-signatures.py)*
- [ ] Pins: a 7-day expiry with renewal on re-detection, verified by test and in the field. *(test: done in MemoryTest/MemoryDbTest; field: M13)*
- [x] Learned spots: manual Real/False plus auto-mute after 3 distinct trips, with undo. *(MemoryTest, MemoryDbTest.autoLearnAcrossThreeTripsWithUndo, falseMutesTheSpotAndRemovesThePin)*
- [ ] Blindspot shows Ghost Kit pins on its map and avoids mobile pins softly; Android Auto shows Ghost Kit alerts through Blindspot. *(2026-12-28, released builds on an emulator: pins reach Blindspot's map and clear live; soft avoidance FAILS, see docs/status.md, needs a Blindspot change; Android Auto: M13)*
- [ ] Watch: haptics, tile, complication, Real/False, working on the Pixel Watch 4.
- [x] Guides: all five layers with checklists, ratings and scores, offline; identical on the website. *(2026-12-27: `build-guides.py --check` ok, 6 checklists / 73 items bundled in the app; all 73 items found on ghostkit.aricummings.com/guides/<layer>)*
- [x] Zero telemetry verified; DB encrypted; wipe works; 30-day raw retention runs. *(2026-12-27 `scripts/net-audit.sh`: only allowed hosts, DB encrypted, wipe ok; MemoryDbTest.rawObservationsGoAfterThirtyDaysAndHoldNoMac)*
- [ ] Walk mode ≤ ~4%/h battery on Ari's phone.
- [x] ghostkit.aricummings.com live; GitHub release with updater; Play closed test approved. *(site serves 0.3.1; v0.3.1 release; Play review of the closed test passed)*

## 12. Clean-room spec summary (from `re/SPEC.md`)

Static analysis only, 2026-12-17. Nothing was installed or run.

- **Package**: a 725 KB Kotlin-only APK (identifying details kept in the local spec), minSdk 26 / targetSdk 33.
- **Libraries and network**: Kotlin stdlib only. No internet permission, so no telemetry, licensing checks or endpoints. No native code, no assets.
- **What this build has**: a foreground-service Wi-Fi + BLE scanner that sorts devices into four buckets (police/public safety, fleet routers, commercial, residential). It also has:
  - a list of police/fleet hits;
  - an optional beep and filters;
  - a "safe mode" that hides identifiers;
  - a decorative radar and a diagnostics panel;
  - CSV/JSON export;
  - a canned "debrief" text to paste into a chatbot.
- **What it lacks** despite the marketing: no watchlist, camera database, map, GPS, persistence, tracker or drone detection, follower or patrol-vehicle logic, or cell checks. Everything is lost when it closes.
- **Classification in principle**: a MAC-prefix (OUI) lookup on Wi-Fi BSSIDs and BLE addresses, plus loose keyword matching on vendor, SSID and device names. It ignores BLE manufacturer IDs, service UUIDs and payloads, and has no scoring.
- **Its data has no value to us**:
  - The police/fleet table is tiny (17 prefixes, about 350 consumer prefixes, 57 keywords), and all of it is compiled into the code with no way to update it.
  - Checked against the IEEE registry, almost all police entries are mislabelled (chipset makers, unrelated vendors). Only the Axon prefix is correct, and its "Flock" prefix is not Flock's block.
  - Conclusion: nothing is lost by not using it. Our public-source database (§6) is better in every category.
- **Jank and bugs Ghost Kit must not repeat**:
  - No alerts in the background: classification only runs with the screen open, BLE stops with the screen off, and there's no wakelock.
  - The 3–15 s scan intervals guarantee Wi-Fi throttling, so it shows stale results.
  - It ships the whole growing BLE list between components every second, which likely crashes long sessions; it also re-sorts on every packet, a battery drain.
  - Exports always report "failed", and only export the latest snapshot.
  - Reset is undone after a second; interval changes need a restart.
  - BLE classification only works on Android 14+ with public addresses.
  - It probably never asks for location correctly on Android 12+.
  - It leaks full MACs to logcat even in safe mode, and copies to the clipboard automatically.
- **Takeaway for Ghost Kit**: the original is a thin prototype. Our differentiators are all in this plan:
  - a sourced, versioned, updatable signature DB;
  - full BLE-advert matching;
  - in-pocket background alerts;
  - follower and co-movement logic;
  - map, pins and learned spots;
  - trackers and Remote ID;
  - the ESP32 and radar add-ons;
  - privacy by default;
  - guides, Wear OS, Android Auto and Blindspot.

The full prose spec stays local at `re/SPEC.md` (git-ignored with the rest of `re/`).
