# Status

One short entry per milestone (PLAN §9), newest first.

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
