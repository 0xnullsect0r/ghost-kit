# Contributing

Thanks for helping. Ghost Kit is AGPL-3.0-or-later (code) and CC BY-SA 4.0 (guides, signatures).

## Sign-off (DCO)

Every commit needs a `Signed-off-by:` line (`git commit -s`). By signing off you certify the
[Developer Certificate of Origin](https://developercertificate.org/), **and** that your change follows the clean-room
rule below.

## Clean-room rule

Ghost Kit exists as an open alternative to closed-source detector apps. To keep it legally clean:

- Never copy code, database contents, strings, artwork, icons, layouts, names or branding from any closed-source
  detector app, and never paste decompiled output from one, even "just for reference".
- Don't commit APKs, DEX files, app bundles or decompiled sources. CI fails if any `*.apk`, `*.dex`, `*.aab` or
  anything under `re/` is tracked.
- Open-source projects are fine to learn from and reuse **with a compatible licence and credit** in
  `THIRD_PARTY.md`.

## New signatures

A signature is one way of recognising a kind of device (see [`docs/spec/signatures.md`](docs/spec/signatures.md)).
To add or fix one, open a **New signature** issue or a pull request against `signatures/signatures.yaml`:

- **Every entry needs a public `source` URL**: an IEEE OUI record, an FCC ID filing, a vendor manual, a published
  paper or write-up, or a field capture exported from the app.
- Field captures are exported by the app with MAC addresses cut to the vendor prefix and **no location**. Don't add
  locations, full MACs, or anything that identifies a person.
- Regexes must be anchored and simple (CI rejects patterns that can backtrack badly).
- Generic chip-maker prefixes (Espressif, Realtek, ...) are never enough on their own; combine them with a name,
  UUID or payload match and keep the confidence low.
- A maintainer reviews every signature; CI validates the schema.

## Code

- Kotlin, Jetpack Compose. Pure logic goes in `apps/android/core` with JVM unit tests.
- Colours, fonts and radii only come from the generated brand tokens (`scripts/check-style.sh`).
- The `github` flavour must contain no Google Play services (`scripts/check-no-gms.sh`).
- Run `./gradlew :core:test :app:testGithubDebugUnitTest` before opening a PR.

## Guides

Guides live in `content/guides/` as Markdown with checklist YAML. They are shared with the website. Keep them
legal, sourced and honest about what each step really does.
