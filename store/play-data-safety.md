# Google Play: data safety and declarations (answers for the Console)

**Data collected: none. Data shared: none.** Ghost Kit has no server. Nothing leaves the phone except requests the user
starts or that fetch public data (map packs from blindspot.aricummings.com; signed signature-database updates from
this project's public GitHub releases; OpenStreetMap only when the user submits a camera; on the GitHub build only, the
GitHub releases API for updates). No identifiers, location or scan data are ever sent. No analytics, crash-reporting
or ads SDK is in any build (CI checks: `scripts/check-network.py`).

- Location: used on the device only, to place detections on the user's own map. Not collected or shared.
- Nearby devices (Bluetooth, Wi-Fi scan results): processed on the device; not collected or shared.
- Encryption: everything stored is encrypted (SQLCipher, key in the Android Keystore). Users can wipe everything.
- Account deletion: there are no accounts (ghostkit.aricummings.com/delete-account says so).

**Foreground service types**: `connectedDevice` (continuous Bluetooth LE scanning for trackers and nearby surveillance
devices, user-visible notification, pause/mode actions) and `location` (placing detections on the user's map while
scanning in the background). Video: the onboarding disclosure, the permission prompts, the persistent notification, an
alert with Real / False, and the pin on the map.

**Background location**: not in the Play build (removed in `src/play/AndroidManifest.xml`). After a reboot, or when
the car connects while Android won't let a location service start from the background, Drive mode posts a one-tap
"resume scanning" notification instead. The GitHub and F-Droid builds keep the optional permission (asked in Settings).

**Full-screen intents**: none (the watch shows alerts as a high-priority notification with its haptic pattern).

**Prominent disclosure** (shown before any permission prompt, onboarding): "Ghost Kit scans for nearby Bluetooth and
Wi-Fi devices in the background, also while the app is closed, and uses your location to put what it finds on your
map. Everything stays on this phone, encrypted. Ghost Kit has no account and no server, and it sends nothing anywhere."

**Category / positioning**: Tools. Privacy and tracker safety first (tracker alerts, drone
awareness, surveillance-camera map, privacy guides); police-gear detection is one feature, never the headline. No live
crowd-sourced sightings (by design).

**Android Auto**: the Play build includes a POI-category car app (recent pins, Navigate). Submit for Android Auto review
with the first closed-test release; if it is refused, remove the car service from the play manifest and resubmit.

**Wear OS**: the watch bundle (`GhostKit-<v>-wear.aab`) goes to the same listing on its own Wear OS track (`wear:alpha`;
add the Wear OS form factor under Advanced settings first); screenshots from the Wear emulator.
