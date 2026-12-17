# Updates

- **GitHub build:** on launch, Ghost Kit asks `api.github.com/repos/0xnullsect0r/ghost-kit/releases/latest` (the only
  request it makes besides map packs). A newer plain `vX.Y.Z` tag (versionCode X·10000 + Y·100 + Z) shows "Update
  available" on the Detector tab and in Settings. The universal `GhostKit-<version>.apk` streams into a
  PackageInstaller session, checked against the release's `SHA256SUMS`; Android itself refuses an APK signed with
  another key. Local builds (versionCode 1) never update. Pre-release tags (`-rc.1`) are never offered.
- **Play build:** Play updates it; "Check for updates" opens the listing.
- **F-Droid build:** F-Droid updates it; "Check for updates" opens its page.
- **Releases** come from `.github/workflows/release.yml` on a `v*` tag: tests, then the signed universal and per-ABI
  APKs, the F-Droid-style APK, the Play bundle, the watch bundle, R8 mappings and `SHA256SUMS`. Signed with
  Blindspot's release key (Ari, 2026-12-17) from repository secrets only, so the two apps can share their on-phone link.
