# Third-party code and data

Ghost Kit is AGPL-3.0-or-later. It reuses, with credit, the open-source projects below. Each one's NOTICE (where it
has one) is kept with the code that uses it. This file is updated whenever third-party code or data is added.

| Project | Licence | What Ghost Kit takes | Where |
|---|---|---|---|
| [AirGuard](https://github.com/seemoo-lab/AirGuard) (SEEMOO, TU Darmstadt) | Apache-2.0 | Tracker detection approach: Find My / Tile / SmartTag advertisement formats and the "following you" heuristics | `apps/android/core` (from M2) |
| [OpenDroneID receiver-android](https://github.com/opendroneid/receiver-android) | Apache-2.0 | Remote ID (ASTM F3411) message parsing | `apps/android/core` (from M2) |
| [RF Sentinel](https://github.com/CIS-C0/RFSentinel) | GPL-3.0 (combinable with AGPL-3.0) | Detection ideas; not its name or logo | cited per signature |
| [flock-you](https://github.com/colonelpanichacks/flock-you) | MIT | Detection logic only; its datasets are re-derived from cited sources, not copied | cited per signature |
| [Blindspot](https://github.com/0xnullsect0r/blindspot) engine | AGPL-3.0 | Camera model, feed parser, merge rule, spatial index, zones, scoring | `apps/android/engine` (submodule, from M1) |
| [Valentine Research ESP library](https://github.com/ValentineResearch/AndroidESPLibrary2) and ESP Specification | MIT / published spec | The Valentine One BLE service, characteristic UUIDs and ESP packet layout (reference only; no code copied) | `apps/android/core/addon/Esp.kt`, `sources-radar` |
| [NimBLE-Arduino](https://github.com/h2zero/NimBLE-Arduino) | Apache-2.0 | BLE stack in the ghostsensor firmware | `firmware/ghostsensor` |
| [IBM Plex](https://github.com/IBM/plex) | SIL OFL 1.1 | Fonts | `apps/android/app/src/main/res/font` |
| [ZXing](https://github.com/zxing/zxing) core | Apache-2.0 | QR code encoder for sharing pins (pure Java, no Google services) | `apps/android/app` (`ui/settings/QrSheet.kt`) |
| [AndroidX Biometric](https://developer.android.com/jetpack/androidx/releases/biometric) | Apache-2.0 | The system unlock prompt for the optional app lock (no Google services) | `apps/android/app` (`lock/AppLock.kt`) |
| OpenStreetMap / [DeFlock](https://deflock.me) | ODbL 1.0 | ALPR camera locations (through the Blindspot engine) | downloaded at run time |
| IEEE OUI registry | public registry | Vendor prefixes in signatures | cited per signature |
| Bluetooth SIG assigned numbers | public registry | Company identifiers and service UUIDs | cited per signature |

Android libraries (AndroidX, Kotlin, kotlinx, Jetpack Compose, MapLibre Native, SQLCipher) are listed with their
licences in the app's "Open-source licences" screen.
