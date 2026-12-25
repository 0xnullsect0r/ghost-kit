# Privacy

Ghost Kit has no account, no analytics, no crash reporting and no server. Nothing you do in it leaves your phone
unless you export or share it yourself.

## What is stored, on your phone only

All of it is in an encrypted database (SQLCipher; the key is wrapped by the Android Keystore).

| Data | Kept for |
|---|---|
| Raw scan observations: time, radio, a salted hash of the address (the salt rotates daily), the vendor prefix, the advertised name/UUIDs/company ID, signal strength, a coarse location | **30 days**, then deleted automatically |
| Detections (what matched, why, how sure) and your Real/False marks | until the pin they belong to expires, or you delete them |
| Map pins | mobile sightings: **7 days** after the last detection; confirmed fixed cameras: while confirmed |
| Learned spots (muted or confirmed) | until you remove them; auto-muted spots fade after 90 days without a pass |
| Trips (start, end, mode) | 30 days |
| Watchlist, settings, guide progress | until you change or wipe them |

Full MAC addresses are never stored. Location is used only to place pins and learned spots.

**Wipe everything** (Settings) deletes the database, its key, every cache and the OpenStreetMap sign-in.

**Lock Ghost Kit** (Settings, off by default) asks for your phone's own fingerprint, face or screen lock to open the
app, and again after a minute away. It is Android's system prompt: Ghost Kit never sees your biometrics or PIN.
Alerts and their Real/False buttons keep working while it's locked.

**Wi-Fi Aware.** On phones that support it, Ghost Kit listens passively for drones' Remote ID over Wi-Fi Aware
(Android's "Nearby Wi-Fi devices" permission). It never publishes a service or transmits to the drone, and a drone
heard this way is stored like any other detection.

## Network

The only network requests Ghost Kit makes, and the only servers it talks to:

| Server | When | What is sent |
|---|---|---|
| `blindspot.aricummings.com` | when you download a state's map pack (the same offline packs as Blindspot), and, while a pack is installed, its small camera update (on app start, at most every 6 hours) | the file names of the pack; a generic `GhostKit-Android/<version>` user agent |
| `github.com`, redirected to `release-assets.githubusercontent.com` / `objects.githubusercontent.com` | weekly on Wi-Fi, signature-database updates from this public repository's `signatures-latest` release (signed with the app's key; can be turned off in Settings); and, GitHub build only, the update APK you agree to install | nothing but the request for the public file |
| `api.github.com` | GitHub build only: on launch, the self-updater asks for this repository's latest release | nothing but the request for the public release list |
| `api.openstreetmap.org`, `www.openstreetmap.org` | only when you choose to submit a camera to OpenStreetMap, item by item, after a preview (sign-in through OpenStreetMap's own page) | the camera you chose to submit, under your OSM account |

No request carries your location (beyond a camera you submit to OSM yourself), scan data, an identifier or a cookie.
There is no analytics, crash-reporting or advertising library in any build. Links you tap (this project's site, the
sources cited in the guides and signatures, the Play or F-Droid listing) open in your own browser or store app, not in
Ghost Kit. A check in CI fails the build if any other server appears in the app or its libraries
(`scripts/check-network.py`, list in `scripts/network-allowlist.txt`), and `scripts/net-audit.sh` records what a
running build actually contacts.

## Sharing

Off by default. When you turn it on, you can submit confirmed fixed cameras to OpenStreetMap, and share mobile
sightings with friends as a file or QR code. There is no live crowd-sourced sighting server, by design. A pin file
or QR code holds only each pin's category, place and time (the file also the vendor and count), never scan history.
Importing a friend's pins reads the file or text on your phone; nothing is fetched.

**OpenStreetMap submission** (Settings → "Submit cameras to OpenStreetMap", off by default). For a confirmed fixed
camera you choose, Ghost Kit shows a review of exactly what will be sent: the camera's position and its tags (which you
can edit) plus a changeset comment, `created_by=Ghost Kit <version>` and `source=survey`. Only on Upload does it send
that one node to openstreetmap.org, under your own OpenStreetMap account. It is then public, licensed ODbL, and kept in
OpenStreetMap's history with your username, like any OSM edit. Nothing else is sent: no trips, no other pins, no scan
data, nothing about your phone. Before the review, Ghost Kit asks OpenStreetMap for the surveillance nodes already
mapped within 30 m of that camera (a small area around the camera only, without your account) to warn about duplicates.

You sign in on openstreetmap.org in your browser (Ghost Kit never sees your password) and grant only "modify the map".
The access token is stored encrypted with a key in the Android Keystore, is not backed up or exported, and is deleted by
"Sign out of OpenStreetMap" or "Wipe everything" (you can also revoke it on openstreetmap.org). OpenStreetMap's own
privacy policy applies to what you send it: https://osmfoundation.org/wiki/Privacy_Policy

**Field captures.** Devices that match no signature are counted and kept in memory for five minutes (never written
to storage) so you can export a field capture for a new signature. The export holds vendor prefixes only: no
addresses, no location, no time of day, and names that look personal are left out. It leaves the phone only if you
share it.

## Your watch

With the Play build and Ghost Kit on a Wear OS watch, alerts and a small status (mode, today's count, last
detection) go from the phone to your watch over Google's Wearable Data Layer, which stays between your paired devices.
The GitHub build uses ordinary notification bridging instead.

## Other apps

Blindspot (signed with the same key) can read your active pins and live alerts through a signature-protected
channel on the phone, so it can show them and route around them. No other app can.
