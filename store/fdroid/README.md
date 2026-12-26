# F-Droid submission

Everything needed for the inclusion merge request on
[gitlab.com/fdroid/fdroiddata](https://gitlab.com/fdroid/fdroiddata). Opening the MR is the only step left. Nothing
here has been sent anywhere.

- `dev.nullsect0r.ghostkit.yml`: the fdroiddata metadata. It goes in the MR as `metadata/dev.nullsect0r.ghostkit.yml`.
- Listing text, icon, feature graphic, screenshots and changelogs come from `fastlane/metadata/android/en-US/` in this
  repo. F-Droid reads them from the source. Don't copy them into the MR.

## When to submit

The [inclusion policy](https://f-droid.org/docs/Inclusion_Policy) and the MR template ask for **at least 6 months of
public, active maintenance**. The repo went public on 2026-12-17, so the earliest date is about **2027-06-17**,
unless we argue for an exception. PLAN §1 already says "F-Droid once there's history". Until then, people who want
F-Droid can add the GitHub releases with Obtainium or a self-hosted repo.

## Steps

1. Cut a fresh plain `vX.Y.Z` tag from a commit that includes `apps/android/release.properties` (bump it in the
   tagged commit; `release.yml` now refuses a tag that doesn't match). F-Droid's update check reads that file. v0.2.1
   predates it, so checkupdates finds nothing until the next tag.
2. In the yml, point the `Builds` entry at that tag: `versionName`, `versionCode`, and `commit` (the full commit
   hash, not the tag name). Also set `CurrentVersion` and `CurrentVersionCode`. Keep the `rm` and `prebuild` lines as
   they are. The `$$VERSION$$`/`$$VERCODE$$` seds stay because local builds deliberately fall back to versionCode 1
   (`docs/spec/updates.md`).
3. Check the yml in a scratch fdroiddata checkout (fdroidserver from pip in a venv, with apksigner on PATH):
   `fdroid rewritemeta dev.nullsect0r.ghostkit` (should leave the file unchanged), `fdroid lint dev.nullsect0r.ghostkit`,
   `fdroid scanner dev.nullsect0r.ghostkit:<code>` (should report 0 problems), and if you can,
   `fdroid build -v -l dev.nullsect0r.ghostkit`.
4. Fork fdroiddata on GitLab (it must be public, with an unprotected branch). Create the branch
   `dev.nullsect0r.ghostkit`, add the yml as `metadata/dev.nullsect0r.ghostkit.yml`, and commit it as
   "New app: Ghost Kit". Push, then open the MR with the text below. Then watch the MR's CI pipeline: fdroid lint,
   checkupdates and a full build run there.
5. Answer reviewer questions. They most often ask about the tracker and police-gear framing, the Google brand names
   in the description, and the downloaded data. The answers are under "Notes for reviewers".

## Decisions

- **Flavour:** `fdroid`. It has no self-updater, no `REQUEST_INSTALL_PACKAGES`, and no Google libraries. "Check for
  updates" opens the F-Droid page. The `play` source set, its `playImplementation` lines (play-services-wearable,
  car-app) and the `:wear` module are removed before the build. The release signing block is neutralised, and F-Droid
  also strips `signingConfigs` itself.
- **Removed from the source:** `apps/android/engine/pipeline` (Blindspot's map-pack pipeline). It isn't part of the
  Android build and holds test fixtures (`cameras.geojson.gz`, a `.pmtiles` basemap) that the scanner flags. The
  scanner deletes the Gradle wrapper jars by itself, and F-Droid builds with its own Gradle (8.14.3 from
  `gradle-wrapper.properties`).
- **Dependencies:** all FOSS, from Maven Central, Google Maven and the Gradle plugin portal (plugins only). MapLibre
  Native (BSD-2), SQLCipher for Android (BSD-3), OkHttp, Bouncy Castle, commonmark, ZXing core, AndroidX, kotlinx.
  The engine is the AGPL Blindspot submodule, built from source with `includeBuild`. Native code comes only inside
  MapLibre's and SQLCipher's Maven AARs. There are no jars, aars or .so files in either tree.
- **AntiFeatures: none.** There is no tracking, analytics or account. Over the network the app only fetches:
  1. Blindspot's map/camera packs from `blindspot.aricummings.com`. These are static files built by the open
     pipeline (in the submodule) from OpenStreetMap/DeFlock data (ODbL), and they are Ed25519-signed.
  2. The signature database, a CC BY-SA file attached to this repo's GitHub releases.

  Neither one is a non-free network service. Both are static, open data that anyone can rebuild or mirror. The
  optional radar add-on talks to a Valentine One over its published protocol. It is optional hardware, and the app
  works fully without it, so this isn't NonFreeDep. The hand-off target, Blindspot, is AGPL too.
- **Categories:** Security, Navigation. Both are valid in fdroiddata's `config/categories.yml`.
- **AuthorName:** `nullsect0r`, the handle on the signing certificate (`CN=Blindspot, O=nullsect0r`). Change it if
  Ari wants another name. No Donate link, because none exists.
- **Updates:** `AutoUpdateMode: Version`, `UpdateCheckMode: Tags ^v[0-9]+\.[0-9]+\.[0-9]+$` (pre-release tags are
  ignored), with `UpdateCheckData` reading `apps/android/release.properties`. Checked with `fdroid checkupdates`
  against a local test tag: it found 0.2.2 (202).
- **Reproducible builds / signing:** enabled. See the next section.

## Reproducible builds

CI already builds `GhostKit-<v>-fdroid.apk` from the same flavour and attaches it to every GitHub release. It is
signed with Blindspot's release key: certificate SHA-256
`92c0da99ead52ae063398766e373246f88d6285594309ffb1028820897662a6d`, `CN=Blindspot, O=nullsect0r`. With
`Binaries:` and `AllowedAPKSigningKeys:`, F-Droid would ship that APK under our signature, but only if its own build is
byte-identical apart from the signature. Users could then move between the GitHub, F-Droid and (same key) Play
builds without reinstalling.

**Enabled: it works.** On 2026-12-25 the tree F-Droid prepares for v0.2.1 (a fresh clone from `fdroid scanner`,
with the `rm` and `prebuild` lines applied) was built with `:app:assembleFdroidRelease` (Temurin JDK 21, the same as
CI, and Gradle 8.14.3). Apart from the signing block, the unsigned APK is byte-identical to the release asset
`GhostKit-0.2.1-fdroid.apk`. After copying CI's signature onto it with apksigcopier (bundled in fdroidserver), the
file has the release's SHA-256 (`1b0825a5…3fa3`), and `apksigner verify` passes. So the yml carries `Binaries:` and
`AllowedAPKSigningKeys:`, and F-Droid will publish our signed APK.

Things to watch:
- If F-Droid's build server compiles with a different JDK and its APK stops matching, add a `sudo:` step that
  installs JDK 21, or compare the two with diffoscope.
- The release must keep attaching `GhostKit-<v>-fdroid.apk` (`release.yml` does).
- The key must stay Blindspot's. Changing it later means a new `AllowedAPKSigningKeys`, and every F-Droid user has
  to reinstall.
- If reproducibility ever breaks, deleting `Binaries` and `AllowedAPKSigningKeys` makes F-Droid sign the APK with its
  own key. That also works, but those users then can't switch to the GitHub or Play build without reinstalling.

## MR description (paste into the MR)

```markdown
## Abstract for new app inclusion

### Please introduce the functions and usage of your app in summary, and also attach some screenshots.

Ghost Kit is an open-source privacy kit. It listens over Bluetooth and Wi-Fi for item trackers travelling with you
(AirTag and other Find My accessories, Find Hub tags, Tile, SmartTag, Chipolo, Pebblebee), drones broadcasting
Remote ID, and some police and surveillance gear (body cameras, audio sensors, camera hardware), and explains why
each alert fired and how sure it is. It shows an offline surveillance-camera map (OpenStreetMap/DeFlock data via
the Blindspot engine), keeps your own pins and Real/False marks in an encrypted local database, and has offline
privacy guides with per-layer checklists. No account, no analytics, no server of its own; everything stays on the
phone. Screenshots: fastlane/metadata/android/en-US/images/phoneScreenshots/ in the source repo.

### Please elaborate why you wrote this app. Please highlight the unique functions it provides over other similar apps in F-Droid.

Tracker detectors on F-Droid (e.g. AirGuard) cover item trackers. Ghost Kit also covers Remote ID drones and
surveillance equipment, learns your area (a signal you mark False, or pass harmlessly on three trips, is muted at
that spot), pairs this with an offline ALPR/camera map, and bundles practical privacy guides. Detection signatures are
a public, sourced, CC BY-SA database built clean-room from public documentation.

## Checklist

### Policy

* [x] The app complies with the inclusion policy. Actively maintained in public since 2026-12-17 (<6 months: TODO
  update or declare at submission time).
* [x] The original app author has been notified (I am the author).
* [x] The upstream repo contains Fastlane metadata (en-US: title, short and full description, icon, feature graphic,
  screenshots, changelogs).

### Docs

* [x] Read the contributing guide, templates, Build Metadata Reference and Quick Start Guide.

### Merge Request Setup

* [x] Title "New app: Ghost Kit".
* [x] Fork is public, branch not protected.
* [x] No related fdroiddata or RFP issues.
* [x] One app in this MR.

### Metadata

* [x] metadata/dev.nullsect0r.ghostkit.yml, valid YAML, LF line endings (fdroid lint and rewritemeta clean).
* [x] No summary/description/images in the MR; they come from upstream Fastlane.
* [x] Releases are tagged (vX.Y.Z) and auto update is enabled (UpdateCheckData reads apps/android/release.properties).
* [x] Issue tracker: https://github.com/0xnullsect0r/ghost-kit/issues ; security contact in SECURITY.md.
* [x] AuthorName added.
* [x] External code (the Blindspot engine, AGPL) is a git submodule, built from source.
* [x] Reproducible Builds: Binaries + AllowedAPKSigningKeys; verified locally that the F-Droid-prepared
  tree rebuilds the signed release APK bit for bit.

### Notes for reviewers

* Build: `fdroid` flavour; the Play-only source set, Play dependencies and the Wear OS module are removed in
  `rm`/`prebuild`. `apps/android/engine/pipeline` (the map-pack generator and its fixtures) is removed; it is not part
  of the APK build.
* Network: map packs from blindspot.aricummings.com (static, Ed25519-signed, built from OSM/DeFlock by the open
  pipeline in the submodule) and the signature file from this repo's GitHub releases. No tracking, no other requests.
* The app detects devices from their own broadcasts; it never transmits to them. Police-gear detection is a feature
  of the tracker-safety app, not its headline.
```

## Left to do

- Wait for the 6-month history, or decide to ask for an exception.
- Done 2026-12-25: v0.3.1 (versionCode 301, with `release.properties`) is tagged and the `Builds` entry points at it;
  `fdroid rewritemeta` leaves it unchanged and `fdroid lint` passes. Not re-run for 0.3.x: `fdroid scanner` and the
  reproducible-build comparison (both passed on v0.2.1).
- AuthorName `nullsect0r` confirmed (Ari's public handle).
- Prepared 2026-12-25: fork `gitlab.com/ariplayz/fdroiddata`, branch `dev.nullsect0r.ghostkit` (commit 1615f9c5) adds
  `metadata/dev.nullsect0r.ghostkit.yml` for v0.3.1. **The MR is held until the 6-month mark (about 2027-06-17)**; no
  exception requested. Then: rebase the branch on fdroiddata master, point the build entry at the latest tag, re-run
  `fdroid lint` / `fdroid scanner`, and open the MR with the text below.
