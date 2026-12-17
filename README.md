# Ghost Kit

**See what's watching. Stay a ghost.**

Ghost Kit is an open-source Android privacy kit. It is three things in one app:

1. **Detector.** A passive Wi-Fi and Bluetooth LE scanner that flags item trackers (AirTag and other Find My
   accessories, Tile, SmartTag, Google's Find My Device network), police equipment (body cameras, in-car
   routers), surveillance hardware and Remote ID drones. It learns which spots are real and which are false
   alarms, and drops pins on the map that expire after 7 days without a new detection.
2. **Guides.** The Ghost Kit "system of living": five layers of interactive checklists, each item rated by how
   much it actually helps, with a per-layer ghost score. Offline. Nothing is sent anywhere.
3. **Map.** Your detections and pins, plus the ALPR camera map from
   [Blindspot](https://github.com/0xnullsect0r/blindspot)'s engine, with a hand-off to Blindspot to route around
   them.

No account, no analytics, no crash reporting, no server. Everything stays on your phone, encrypted.

> Status: first releases, not yet field-tested. See [`docs/status.md`](docs/status.md) and the plan in [`PLAN.md`](PLAN.md).

## What a phone can and can't see

Ghost Kit is honest about its limits. Detection is **evidence, not proof**: every alert shows its confidence and
the reason it fired.

A stock Android phone **can** see:

- Bluetooth LE advertisements: names, service UUIDs, manufacturer data, and the vendor prefix (OUI) of public
  addresses.
- Wi-Fi access-point scan results: SSID, BSSID and its OUI, capabilities, and information elements (Android 11+).
- Remote ID drones over Bluetooth 4 legacy advertising (every phone), and over Wi-Fi beacon/NaN on phones that
  support it.
- Bluetooth Classic devices during discovery.

A phone **cannot**:

- see Wi-Fi probe requests or use monitor mode. That is the main signal left from Flock cameras since their late-2025
  firmware changes, so Ghost Kit relies on the **camera map** for them, plus an optional ESP32 sensor add-on;
- detect radar or lidar (that takes a radar detector; a Valentine One Gen2 plug-in is planned);
- reliably see cellular IMSI catchers without root or extra hardware (see EFF's
  [Rayhunter](https://github.com/EFForg/rayhunter));
- see a camera that doesn't radiate;
- defeat MAC randomisation. Phones and trackers rotate their addresses, so Ghost Kit classifies on payloads, company
  IDs and service UUIDs, not on MAC addresses.

## Install

Download the APK from [GitHub releases](https://github.com/0xnullsect0r/ghost-kit/releases) (`GhostKit-<version>.apk`; it
updates itself) or [ghostkit.aricummings.com](https://ghostkit.aricummings.com). Google Play (closed test) and F-Droid
are on the way.

**With Blindspot:** install Ghost Kit first, then Blindspot (or update or reinstall Blindspot after installing Ghost
Kit). Android only grants the on-phone link between the two apps (pins, alerts, Drive mode) to an app installed after
the one that defines it.

## Build

```sh
cd apps/android
./gradlew :core:test :app:assembleGithubDebug
```

Needs JDK 21 and the Android SDK (platform 36). The `github` flavour has no Google libraries at all; CI checks it.

## Repository

```
apps/android/      the Android app (app, core, scan, data, guides; more modules per PLAN.md)
brand/             the shared brand tokens (vendored from aricummings.com packages/brand)
content/guides/    the guides, Markdown + checklist YAML (CC BY-SA 4.0), shared with the website
signatures/        the signature database: one entry per signature, each with a public source
docs/              specs and status
scripts/           CI guards and generators
```

## Licences

- Code: **AGPL-3.0-or-later** ([`LICENSE`](LICENSE)).
- Guides and the signature database: **CC BY-SA 4.0** ([`LICENSE-content`](LICENSE-content)); anything derived from
  OpenStreetMap is ODbL.
- Third-party code and data: [`THIRD_PARTY.md`](THIRD_PARTY.md).

## Clean room

Ghost Kit is written from scratch. It contains no code, data, strings, artwork or branding from any closed-source
detector app. The signature database is built only from public sources, and every entry cites one. See
[`CONTRIBUTING.md`](CONTRIBUTING.md#clean-room-rule).

## Legal use only

Ghost Kit is passive: it only listens. It never jams, spoofs or transmits to interfere with anything, and the guides
stick to legal measures. Don't use it to follow, harass or interfere with anyone, including police doing their job.
