# Handoff

Where Ghost Kit stands and what it is waiting on. The plan is `PLAN.md`; the milestone log is `docs/status.md`.

## State (2026-12-28)

- Released: v0.3.1 (GitHub release with updater, Play closed test, site ghostkit.aricummings.com).
- Every PLAN §11 check that tests or audits can prove is ticked; the rest need hardware in the field.
- Research repo: github.com/0xnullsect0r/ghost-kit-research (its own CI runs the ghostmap tests).
- GitLab mirrors: `0xnullsect0r/ghost-kit` (this app) and `0xnullsect0r/ghost-kit-research`. The archived
  `ghost-kit-research-old` (project 169) is the pre-split research history; don't unarchive it.

## Waiting on Blindspot

- Routes don't go around mobile sightings (evidence, cause and suggested fix: `docs/status.md`, 2026-12-28). The app's
  "Route around with Blindspot" button and the site's "feed its avoidance" both promise it. Once Blindspot ships a
  fix, repeat the K St test, then remove the known-gap note in `docs/spec/app-link.md`.

## Waiting on the owner

- **Yukon field test (M13):** `docs/field-test.md`. Covers trackers, Remote ID drones, pins in the field,
  Blindspot and Android Auto in the car, the Pixel Watch 4 and Walk-mode battery (`scripts/battery-report.sh`).
  Reports and field captures turn into signature or tuning fixes.
- **Play production access:** needs 12 testers opted in to the closed test for 14 days, then an application.
  **1 of 12 on 2026-12-28**, so the 14 days haven't started. Needs 11 more people to join at
  https://play.google.com/apps/testing/dev.nullsect0r.ghostkit (their accounts must be on a tester list first).
  The count is on the app's Play Console dashboard; the watcher reads it once
  a day.
- **F-Droid:** the MR waits for six months of public history. Open it on or after **2027-06-17** from
  gitlab.com/ariplayz/fdroiddata branch `dev.nullsect0r.ghostkit`, with the text in `store/fdroid/`.

## Watcher

`scripts/watch/ghost-kit-watch.sh`, run every 6 hours by the systemd user timer `ghost-kit-watch.timer` (units in
`scripts/watch/`, copied to `~/.config/systemd/user/`). It checks the latest run of every workflow on main in both
repos, open Dependabot alerts (security alerts and automated security fixes are on for both), open issues and PRs,
the site, the latest release and the F-Droid date. It also flags any change to Blindspot's sighting link or route planner
(the fix above), and reads the Play tester count once a day through a background tab in the owner's signed-in browser
(only if it is already running with its DevTools port; the page address is in
`~/.config/ghost-kit-watch/play-dashboard-url`). Output: `~/.local/state/ghost-kit-watch/STATUS.md`, changes in
`watch.log` plus a desktop notification.

## Rules that bite

- A push to main that touches `signatures/**` or `scripts/build-signatures.py` publishes a new signed signature
  database to installed apps (`signatures.yml`). Ask before doing that.
- Builds on this machine run under a 12 GB memory cap: use the `gk-gradle` wrapper (2 slots, no daemon).
- Commits here use `git commit -s` (DCO).
- `signature-links.yml` checks every signature source weekly. When a source dies, swap in an archived copy or a new
  source that still supports the claim, then rebuild with `scripts/build-signatures.py`.
