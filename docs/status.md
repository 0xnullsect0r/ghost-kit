# Status

One short entry per milestone (PLAN §9), newest first.

## Alert flood fix, tracker grouping, per-category modes (2026-12-31)

- **Cause of the flood** (about 800 notifications in the first second): `AlertPolicy`'s cooldown is per device key,
  and the key is the address. On a busy street every AirTag and SmartTag is its own key (and gets a new one at each
  rotation). Trackers alerted by default, and `Notifier` posted one notification per key, so each one alerted. Every
  alert also re-posted the scanning notification.
- **Fix:** consumer trackers are "log only" by default (`Category.TRACKER` no longer alerts by default, and saved
  settings get this once through `AlertSettings.migrated()`). The "following you" check still alerts. A new
  `AlertGate` sits between the pipeline and the notifications: at most one notification per category per minute
  (watchlist "always alert" skips this), at most 2 a second overall, and the rest go into one summary
  ("12 new devices nearby", updated at most once a second, sounds once). Tests: `AlertAndScanTest` (805 alert
  decisions in the first second → 2 notifications + 1 summary of 803).
- **Live list:** priority gear first (police, drones, ALPR, audio sensors, radar, cameras), consumer trackers last
  and folded into one expandable "N consumer trackers" row (Settings → Alerts → Group consumer trackers, on by
  default). "Hide consumer trackers" keeps them off the list.
- **Settings → Alerts:** each category is Alert, Log only or Hidden. Hidden categories are still logged, never
  announced and not listed. This applies to Bluetooth and Wi-Fi detections alike (one pipeline, one list).

### Wi-Fi compared with the Sophia spec (re/SPEC.md)

- Done (same day, after 0d09fa0): every unmatched access point heard in the last 5 minutes is listed under one
  folded "N other Wi-Fi networks" row on the live list, strongest first, each with name (or hidden), address, band
  and security (`DetectionPipeline.accessPoints`, `WifiInfo`). They stay in memory only, like every unmatched device.
  `Advert` now carries `frequencyMhz` and `capabilities`. The row's subtitle is the Wi-Fi scan health (`WifiHealth`):
  healthy, throttled by Android, stale or idle, with fresh, cached and refused counts and the age of the last fresh
  result. Tests: `WifiParityTest`.
- Still open: Sophia's residential and commercial buckets for ordinary networks (needs a rule that doesn't
  mislabel; the list is flat for now). BLE callback rates and adverts per minute in a diagnostics panel. ESP32 beacons
  carry no vendor elements (`Ghostsensor.kt`), so `wifi_ie` signatures can't match them until the firmware sends them.

## Blindspot link on released builds (2026-12-28)

Ghost Kit 0.3.1 and Blindspot 0.1.24 (the GitHub x86_64 APKs, same signing certificate) on the `ghostkit` emulator:

- Permission: Blindspot is granted `permission.LINK`; `adb shell content call` is refused with a SecurityException.
- Pins (app-link.md §1): two imported test pins, one fixed and one mobile. Blindspot counted the fixed one (472 cameras,
  471 without it). Wiping Ghost Kit made the running Blindspot drop it and redraw its map without a restart. A mobile
  sighting on its own draws as a dashed 200 m ring.
- Map packs (§5): with D.C. installed in Blindspot and the emulator offline, Ghost Kit installed it over the link
  (471 cameras on its map).
- "Wipe everything" works in the release build too.
- **Soft avoidance fails (open, Blindspot side).** With a police sighting at K and 16th St NW, a plan from K St at
  -77.0465 to -77.0265 went straight through its centre: one option, 3 min, 1.1 mi, the same as without the pin.
  Cause: Blindspot builds its routes from cameras only, and `GhostKitLink.preferAround` can only re-pick among routes
  already in the plan that cross no more cameras. With no camera to avoid there is one route, so nothing to pick.
  Its unit test hands it two ready-made routes, so it passes. Fix: when the chosen route passes a sighting, have
  the planner also request a route around it, then apply the existing penalty and camera rules.
- Not covered: live alerts while navigating, Android Auto (both on the field-test sheet).

## Audit follow-up (2026-12-27)

- `scripts/net-audit.sh` runs end to end again on the `ghostkit` AVD, wipe included: none of the 10 files from before
  the wipe survived unchanged, the DB is encrypted, and every app connection went to an allowed fetch host (the pack
  server, github.com / api.github.com and the release CDN). Fixes in the script: button labels render upper case, so
  taps match case-insensitively; an empty lock file no longer counts as a wipe survivor; the screen is saved when the
  wipe can't be reached. The current emulator leaves the app's own traffic out of `-tcpdump`, so the report now names
  unnamed addresses from the allowed hosts resolved on the host and GitHub's published web/api ranges.
- PLAN §11 ticked where tests or audits prove it (clean history, signature tests, learned spots, privacy, site and
  release). Still open: field checks in M13 (trackers, drones, pins, watch, battery), Blindspot and Android Auto on a car.
- Old `wip/closer-score`, `wip/lock-share` and `wip/map-trips` were superseded by 0.2.0; their heads are kept as
  `archive/wip-*` tags.

## 0.3.1: OpenStreetMap submission switched on (2026-12-25)

- The OSM OAuth app is registered (docs/spec/osm.md) and release builds carry its client id, so Settings → "Submit
  cameras to OpenStreetMap" is available. Sign-in and upload are unit-tested against a mock server; not yet tried
  against openstreetmap.org from a phone.

## 0.3.0: signatures, Spanish, Wi-Fi Aware drones, OSM submission (2026-12-25)

- Screenshot + accessibility (ATF) tests now cover every designed state: each detection kind, radio problems, map sheets, settings dialogs, QR edge cases, the watch's alert/status screens and tile, and the car's POI list; TalkBack fixes for scores, chips, the map and the signal graph.
- Remote ID over Wi-Fi Aware (NaN): passive subscribe to `org.opendroneid.remoteid` on phones with Wi-Fi Aware
  (Drive, screen-on Walk), classified by the existing `remote-id-wifi` signature. Unit-tested; not yet on hardware.
- Fixes: an ignored ("my own") tracker no longer raises "following you"; a follower alert after a MAC rotation names the right tracker; a clock set back no longer silences alerts; an expired pin is not revived before the daily cleanup; an auto-muted spot you keep passing no longer unmutes after 90 days.
- Zero-telemetry check (PLAN §10 Privacy, §11): `scripts/check-network.py` in CI and release fails on any URL host in
  source or in the built APKs/AABs (dex, resources, native libs) that isn't in `scripts/network-allowlist.txt`, on a
  new file using a network API, on mapbox:// or maptiler:// URLs, and on any analytics/crash/ads SDK package. Release
  builds of 2026-12-25 pass: no SDKs; app fetch hosts are only the pack server, GitHub releases (and api.github.com in
  the github build); the rest are inert library strings. PRIVACY.md lists each server and when it is contacted.
- `scripts/net-audit.sh` (runtime: headless GMS-free emulator with `-tcpdump`, uid-attributed sockets, DNS/SNI names
  vs the allow-list, plus the DB-encrypted and wipe checks). Run 2026-12-25 on the GMS-free `ghostkit` AVD with the
  github debug build: the app's only connection was blindspot.aricummings.com (the DC map pack); everything else in the
  capture was Android itself (connectivity check, time, remote provisioning). The database file is encrypted. The
  wipe step was skipped (the script couldn't reach Settings -> Wipe everything on screen); wipe was last verified by
  hand on the emulator in M4.
- Fixes: the app lock now hides the Recents thumbnail on Android 10-12; field captures drop more personal names, names spelling out an address, and probed network names; no "getting closer" re-alert after one weak first packet; forged QR pin times are refused.
- M13 prep: `docs/field-test.md` (printable sheet for the 10 field checks) and `scripts/battery-report.sh` (batterystats
  over adb: %/h, Ghost Kit's share, BLE/Wi-Fi/GPS, wakelocks, alarms, jobs; parser tested on a fixture).
- Battery fixes: Drive's 5-minute grace now counts real time (it stalled while the phone slept), Walk uses the network
  location provider instead of GPS, and a held-back BLE restart can no longer apply a stale screen policy.
- F-Droid submission ready in `store/fdroid/` (yml, MR text, steps); waits on 6 months of public history.
- Spanish (es, neutral Latin American) for the phone app, car POI screen and watch, per-app language on Android 13+, es-419 store listing; guides stay English for now.
- Map packs: when Blindspot already has a state, Ghost Kit copies its `basemap.pmtiles` and `cameras.geojson.gz`
  over the link instead of downloading them (app-link.md §5), still checking the manifest signature with its own key
  and every file's sha256; without Blindspot (or an older one) it downloads as before. Needs Blindspot's pack provider
  (0xnullsect0r/blindspot#3); tested with Robolectric, and on an emulator on 2026-12-28.
- Per-item OpenStreetMap submission of confirmed fixed cameras (off by default; review sheet, editable DeFlock tags,
  30 m duplicate check, OAuth 2 + PKCE): `docs/spec/osm.md`. **Needs the OSM OAuth app registered** (values in that
  spec; redirect `dev.nullsect0r.ghostkit://osm-callback`) and its client id set as the `OSM_CLIENT_ID` Actions
  variable; until then Settings shows it as unavailable.

## 0.2.1: field captures (2026-12-24)

- Settings → "Export a field capture" (PLAN §6, §10 item 10): the devices heard in the last five minutes that matched
  no signature, as JSON for a "new signature" issue. Vendor prefixes only, no addresses, no location, no time of day;
  names that look personal are left out; payloads cut to 4 bytes. Kept in memory only (max 200). Spec in
  `docs/spec/signatures.md`, covered in `PRIVACY.md`. Tested in core (`FieldCaptureTest`) and on the emulator.
- Every PLAN §5-§7 item that doesn't need new hardware or an outside account is now built. Open: M13 (Ari's field
  test), Play production access after the closed test (12 testers, 14 days), the F-Droid submission, per-item OSM
  submission (needs an OSM OAuth app), Wi-Fi NaN Remote ID (needs Wi-Fi Aware hardware), in-car "imminent" alerts and
  reusing Blindspot's downloaded packs (both need Blindspot changes).

## 0.2.0: features after the closed test (2026-12-24)

- Play review of 0.1.3 and 0.1.5 passed with no feedback; Policy status "No issues found".
- Detector: "Show on map" in a detection's sheet jumps to the Map tab, centres on it and opens its pin. Your
  overall ghost score sits under the detections (tap for the guides). A device that keeps getting closer re-alerts
  once inside the cooldown (Settings, "Alert again when it gets closer", on by default).
- Map: an optional "your trips" line layer from the recorded trips (off by default, thinned).
- Privacy and sharing: an optional app lock (system unlock prompt via AndroidX Biometric; alerts keep working while
  locked; the app hides from Recents when locked). Import a friend's GeoJSON pin file or pasted text (strict
  validation, size cap, dedupe, never overrides your own marks); show recent pins as a QR code (ZXing core).
- Onboarding mentions the Wi-Fi scan-throttling tip.

## M12: release (2026-12-17, in progress)

- `release.yml` on `v*` tags: tests and guards, then the universal and per-ABI GitHub APKs (self-updating), the F-Droid
  APK, the Play phone and watch bundles, mappings and `SHA256SUMS`, signed with Blindspot's release key from
  repository secrets (Ari's decision, set by the Blindspot builder). The no-GMS guard runs on every APK.
- The GitHub build's updater (`docs/spec/updates.md`); Play and F-Droid builds open their store.
- Play: listing text, screenshots and graphics in `fastlane/metadata/android/en-US/`, data-safety and declaration
  answers in `store/play-data-safety.md`. The app exists in the Play Console (signed with Blindspot's key); a service
  account (key in Proton Pass, `PLAY_SERVICE_ACCOUNT_JSON` secret) uploads each tag's phone bundle as a draft to the
  closed track `alpha` and the watch bundle to the Wear OS track `wear:alpha`. Listing, every App content form (FGS
  declaration with a demo video), the closed tracks (US, tester list) and v0.1.3 are staged; sending them for review
  is left to Ari. The Play build has no background location and the watch no full-screen intent (Play policy).
- Site: ghostkit.aricummings.com is live (privacy policy, guides, signatures, downloads).
- F-Droid: the `fdroid` flavour and fastlane metadata are ready; submission waits for some release history (PLAN §1).

## M10: add-ons (2026-12-17)

- Radar plug-in API (`sources-radar`) and a Valentine One Gen2 / V1connection LE adapter from Valentine Research's
  published ESP protocol (`docs/spec/radar.md`): alert tables become RADAR detections through the same rules, pins
  and learned spots. Framing, checksum and alert-table assembly are unit-tested; untested on hardware (no detector
  yet).
- ghostsensor firmware moved into `firmware/ghostsensor` and given a BLE GATT link to the phone
  (`docs/spec/esp32-link.md`); it compiles for the XIAO ESP32-S3 and esp32dev (CI builds both). `sources-esp32`
  connects to it, and its probe requests match the Flock probe fingerprint signature (tested on recorded lines).
- Settings → Add-ons finds either device nearby and remembers it; both reconnect by themselves, and Ghost Kit works
  exactly the same without them.
- Blindspot merged its side of M6 (PR #2); install notes say to install Ghost Kit before Blindspot.

## M9: Android Auto POI app (2026-12-17, code done; Play review pending)

- Play build only: a `CarAppService` in the POI category with a PlaceListMapTemplate of the six nearest recent pins
  (distance, kind, age), a detail pane with "Navigate" (the car's navigation app via `geo:`, which is Blindspot when
  it is the default and then avoids pins), refreshed as pins change. Debug builds allow every host for the Desktop
  Head Unit. A Robolectric test renders the template with the car library's test context.
- Not done here: car-side alert notifications for "imminent, on the route" items. Those show through Blindspot's
  navigation screen (M6), which is the primary path; Ghost Kit's POI app stays read-only.
- Play review of the POI category happens with the first Play submission (M12); if Google rejects it, the Blindspot
  path still works.

## M8: Wear OS (2026-12-17)

- `wear` module, same application id (versionCode = 100,000,000 + the phone's, the Aetheris scheme): an alert screen
  with big Real / False buttons sent back to the phone, a tile (mode, today's count, last detection, a Walk / Drive
  button), a SHORT_TEXT complication (today's alerts), and per-kind haptics (tracker 3 short, police long-short-long,
  drone 2 rising, radar rapid 5; shared in `core/wear/WearProtocol`, unit-tested to be distinct).
- Phone, play flavour: alerts go to the watch over the Wearable Data Layer (the phone notification then stays local,
  so nothing buzzes twice), the state goes as a data item for the tile and complication, and the watch's Real /
  False and mode messages come back. GitHub flavour: no Google services, so watches get the bridged notifications,
  which carry the Real / False actions and, now that each alert channel has its kind's vibration pattern, the same
  haptics.
- Checked on a Wear OS 6 emulator: the app installs and the tile renders. Pairing with the phone over the Data Layer
  needs Google services on both sides, so the end-to-end check is on Ari's Pixel Watch 4 (field test).
- Blindspot side of M6 is up as PR 0xnullsect0r/blindspot#2 for the Blindspot builder to merge (it shares that repo).

## M7: guides (2026-12-17)

- `content/guides/` (CC BY-SA 4.0): the research repo's system of living, ratings, legal notes, threat model and the
  five layers' sourced notes plus the detection notes, ported with CLI references replaced by the app and nothing from
  closed-source apps. One checklist per layer (setup, daily habits, sensitive-trip protocol, maintenance), each item
  with its 0-5 rating, cost and legality, plus an unscored "If someone is tracking you" list.
- `scripts/build-guides.py` validates checklists and links and bundles everything for the app (CI checks it).
- `guides` module: the bundle model and the ghost score (rating-weighted completion per layer and overall; tests).
- App: Guides tab with the overall score, layer checklists with the next most useful step, offline articles (a
  Markdown renderer; tables become cards on a phone), the legal lines; the anti-stalker list opens a tracker sweep
  and dials the DV hotline. Tracker sweep and room (hidden-camera) sweep screens with honest limits, also from the
  Detector tab. Progress stays on the phone.

## M5: map (2026-12-17)

- MapLibre Native with Blindspot's dark Protomaps style and bundled glyphs. Ghost Kit downloads only each state's
  `basemap.pmtiles` and `cameras.geojson.gz` from Blindspot's pack server (Range resume, every file checked against
  the Ed25519-signed manifest with the same pinned key), plus the hourly camera delta, applied by the engine.
  Reusing Blindspot's already-downloaded packs comes with the M6 provider.
- Layers: ALPR cameras (clustered, from the engine), Ghost Kit pins (a lettered square per category, accent for
  sightings, bone for confirmed fixed gear, fading in their last 2 days), learned spots (150 m rings: grey dashed
  muted, accent confirmed), you. Tap a pin for its history, expiry, Real / False, remove and "Route around with
  Blindspot" (a `geo:` hand-off to Blindspot's package, or "Get Blindspot" when it isn't installed).
- `docs/spec/pin-feed.md`. Checked on the emulator with the District of Columbia pack (471 cameras) and an injected
  body-camera detection; the R8 release build runs and has no Google classes.

## M4: data, learned spots, pins, privacy (2026-12-17)

- `data`: Room on SQLCipher, the 32-byte key wrapped by an AES-GCM Android Keystore key (checked on the emulator: the
  file starts with random bytes, not "SQLite format 3"). Observations hold a daily-salted HMAC of the device, the
  vendor prefix and a coarse place, never a MAC; they and trips go after 30 days (daily WorkManager job + app start).
- `core/memory`: pins merge same-category detections within 100 m (200 m for police vehicles) and expire 7 days after
  the last one (time-travel tests: a day-6 detection renews, day 7 + 1 min expires, confirmed fixed pins persist);
  learned spots (150 m, per signal): False mutes, Real confirms, auto-mute after 3 distinct trips (never for police
  gear, never after a Real), undo that never relearns, 90-day decay for auto spots, "muted N times".
- Real / False on every alert notification and in the live sheet; learned spots and watchlist in Settings with undo
  and remove; encrypted `.gkx` backup (PBKDF2 + AES-GCM) and restore; pins shared as GeoJSON in Blindspot's feed
  schema (a contract test parses it with Blindspot's own parser); "Wipe everything" (database, key, settings,
  caches, work, notifications) verified on the emulator.
- Debug builds take `adb shell am broadcast -n dev.nullsect0r.ghostkit/.DebugInject --es kind bodycam|airtag|drone|flock`
  to exercise alerts on an emulator; used to check alert → Real/False → muted spot → silence end to end.

## M3: scanner and background service (2026-12-17)

- `scan`: BLE (one long-running scan, start-rate guard, signature-derived ScanFilters screen-off, extended
  advertising and Coded PHY for Long Range Remote ID), Wi-Fi (passive listener for everyone's scans plus our own
  within 4 per 2 minutes, stale results dropped, vendor elements for Remote ID), Bluetooth Classic (Drive only),
  and location from Android's LocationManager (no Google services).
- `core`: the scan policies per mode (Drive, Walk, Low power, always-on full), rate budgets, alert rules
  (watchlist ignore/always, category switches, confidence floor, per-category cooldowns, RSSI trend) and the
  detection pipeline (live table published once a second, patrol and follower events).
- `app`: a foreground service (connectedDevice|location) with a persistent notification (mode, counts, pause and
  Drive/Walk actions); car Bluetooth switches the running service to Drive and back 5 min after disconnect;
  after a reboot it restarts where Android allows it and otherwise offers a one-tap resume. Onboarding with the
  prominent disclosure, the live screen (filters, threat then proximity order, detail sheet with reasons, sources,
  signal graph, Remote ID data, watchlist), settings (modes, per-category alerts with sound/vibration, car,
  watchlist, Wi-Fi throttling tip). Per-kind vibration patterns. Checked on a GMS-free Android 15 emulator: the
  service runs in the foreground with both types.

## M2: signatures and classifier (2026-12-17)

- `signatures/signatures.yaml`: 49 sourced signatures across every category: trackers (AirTag and Find My,
  Google Find Hub, DULT, Tile, SmartTag, Chipolo, Pebblebee), police gear (Axon, WatchGuard Video, Digital Ally,
  BodyWorn, fleet routers, Motorola radios), audio sensors (Raven, ShotSpotter), ALPR (Flock, Genetec), drones
  (Remote ID over Bluetooth and Wi-Fi, DJI) and consumer cameras. The research repo's seed is ported in full.
- `scripts/build-signatures.py` validates the schema, sources, value formats and regex safety and builds the JSON;
  CI runs it and its tests. Spec: `docs/spec/signatures.md`.
- `core`: the classifier (lead signature + noisy-OR support, `alone: false` never alerts, random addresses never
  match vendor prefixes), a Remote ID decoder (Basic ID, Location, packs), the patrol-vehicle inference (two or
  more police-type devices together, signal co-movement by correlation) and the follower detector (distance or
  three places over 10+ minutes, with rotation linking). 23 unit tests on fixture adverts cover every category.

## M1: shared engine (2026-12-17)

- Blindspot: the camera model, feed parser/writer/delta, merge rule, geometry, RTree/CameraIndex, zones and scoring
  moved from `core` into `apps/android/engine`, a standalone pure-Kotlin build (`dev.nullsect0r:blindspot-engine`),
  with no behaviour change; all of Blindspot's tests stay green. Tagged `engine-v1.0.0`; spec in Blindspot's
  `docs/spec/engine.md`.
- Ghost Kit: `apps/android/engine` is the Blindspot repository as a submodule pinned to `engine-v1.0.0`, included with
  `includeBuild`; `core` depends on it with `api(...)`. A contract test round-trips a `gk:` pin through the engine.

## M0: repo and brand (2026-12-17)

- Public repo with README (honest capability statement), AGPL-3.0 + CC BY-SA 4.0, CONTRIBUTING (DCO, clean-room
  rule, signature rules), SECURITY, PRIVACY, CODE_OF_CONDUCT, THIRD_PARTY.
- `.gitignore` keeps all of `re/` and any APK/DEX/AAB out; `scripts/check-clean-room.sh` fails CI if one is ever
  tracked (whole history). `scripts/clean-room-grep.sh` checks the local "do not use" token list before releases.
- Gradle skeleton: `app`, `core` (pure Kotlin), `scan`, `data`, `guides`; flavours `github` and `play`.
  No-GMS guard on the github APK, style guard (colours only from the generated tokens), Roborazzi + ATF
  accessibility check on the first designed state.
- Brand: phosphor green `#5FD62B` / `#9CF26B` (10.6:1 ink on fill, 14.6:1 bright on ground) added to
  aricummings.com `packages/brand` and `nullsector-brand`; the ghost-with-radar-arcs mark, adaptive + monochrome
  launcher icon, Play icon and feature graphic, splash on the ink ground.
