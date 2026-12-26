# OpenStreetMap submission

Per-item submission of confirmed fixed cameras to OpenStreetMap (PLAN §1 Sharing, §7). Off by default. Nothing is
sent until the user opens the review sheet for one camera and taps Upload. What is sent is that one node and its
changeset tags; never location history, trips, scan data or anything about the phone.

Code: `core/osm/` (PKCE, OAuth URLs and parsing, tags, XML, duplicate check; pure JVM), `app/osm/OsmApi.kt` (HTTP,
OkHttp), `app/osm/Osm.kt` (sign-in, token, submit), `data/OsmToken.kt` (encrypted token), `app/ui/map/OsmSheet.kt`
(review sheet). Tests: `core/.../OsmTest.kt`, `app/.../osm/OsmApiTest.kt` (mock server).

## Registering the OAuth 2 application (Ari, once)

**Done 2026-12-25:** registered on openstreetmap.org as application 15450 ("Ghost Kit", owned by Ari's OSM account),
public client, `write_api` only, redirect `dev.nullsect0r.ghostkit://osm-callback`. Client ID
`VNT2axrhGEYQJm4rU8WZ82cUTEdnRJf1R60J1uAk23I` (public: it ships in every APK) is the repository variable `OSM_CLIENT_ID`;
OSM also shows a client secret, which PKCE doesn't use; it is kept in the Aetheris Pass vault, not in the repo.

On openstreetmap.org, signed in as the account that will own the app: My Settings → OAuth 2 applications → Register
new application.

| Field | Value |
|---|---|
| Name | `Ghost Kit` |
| Redirect URIs | `dev.nullsect0r.ghostkit://osm-callback` (exactly this, one line) |
| Confidential application? | **No** (unchecked): a phone app can't keep a secret; PKCE replaces it |
| Permissions (scopes) | **Modify the map** (`write_api`) only. Nothing else |

Copy the **Client ID** (there is no secret to keep). It is not secret: it ships in every APK.

- CI / release: set the repository **variable** `OSM_CLIENT_ID` (Settings → Secrets and variables → Actions →
  Variables); `release.yml` passes it to the build step.
- Local: `ghostkit.osmClientId=<id>` in `~/.gradle/gradle.properties`, or `OSM_CLIENT_ID=<id>` in the environment.
- Without it, `BuildConfig.OSM_CLIENT_ID` is empty and Settings shows "Not available in this build" (no crash).
- Testing against the dev server: register the same values on `master.apis.dev.openstreetmap.org` and build with
  `ghostkit.osmWeb=https://master.apis.dev.openstreetmap.org`, `ghostkit.osmApi=https://master.apis.dev.openstreetmap.org`
  and that server's client id.

## Sign-in

OAuth 2 authorization code with PKCE (RFC 7636, S256), public client, as openstreetmap.org supports for native apps.

1. Settings → "Submit cameras to OpenStreetMap" on → "Sign in to OpenStreetMap" (or Sign in on the review sheet).
2. The app makes a 64-character verifier, its S256 challenge and a random `state`, stores verifier and state
   encrypted (`osm.pending`), and opens in a Custom Tab (the user's browser; no web view, no Google services):
   `https://www.openstreetmap.org/oauth2/authorize?response_type=code&client_id=…&redirect_uri=dev.nullsect0r.ghostkit://osm-callback&scope=write_api&code_challenge=…&code_challenge_method=S256&state=…`
3. OSM redirects to `dev.nullsect0r.ghostkit://osm-callback?code=…&state=…`; MainActivity (an intent filter for that
   scheme and host) receives it. The pending verifier/state are consumed once; a missing or different `state` is
   refused; `error=…` is reported as cancelled.
4. `POST https://www.openstreetmap.org/oauth2/token` (form: `grant_type=authorization_code`, `code`, `redirect_uri`,
   `client_id`, `code_verifier`; no secret). A response without `access_token`, or whose `scope` lacks `write_api`,
   is refused.

Why a custom scheme: openstreetmap.org (Doorkeeper) only forces HTTPS on non-native redirect URIs, and Blindspot's
registered client already uses `blindspot://osm-callback` the same way. An App Link would need a verified HTTPS host
and a redirect page. Another app claiming the same scheme could see the code, but without the verifier (never leaves
Ghost Kit) it can't redeem it.

**Token storage**: AES-GCM under a Keystore key (`ghostkit-osm`) in `noBackupFilesDir/osm.token`; not backed up, not
in the `.gkx` export. OSM tokens don't expire. "Sign out of OpenStreetMap" deletes the file and the key (and tells the
user they can revoke the app on openstreetmap.org); "Wipe everything" does too. A 401/403 from the API signs out.

## Which pins can be submitted

`OsmTags.canSubmit`: kind fixed, confirmed by the user, category ALPR or Camera, and not already submitted
(`Pin.osmNodeId == null`). Mobile sightings, unconfirmed pins, shared pins not confirmed, and audio sensors (no settled
tagging) are never offered. After upload the node id is kept on the pin ("View on OpenStreetMap").

## Tags (DeFlock-compatible)

Proposed by `OsmTags.forPin`, following the OSM wiki pages `Tag:man_made=surveillance` and
`Tag:surveillance:type=ALPR`, which is what DeFlock and Blindspot's pack pipeline read:

| Key | ALPR | Camera |
|---|---|---|
| `man_made` | `surveillance` | `surveillance` |
| `surveillance` | `public` | `public` |
| `surveillance:type` | `ALPR` | `camera` |
| `surveillance:zone` | `traffic` | (none) |
| `camera:type` | `fixed` | `fixed` |
| `manufacturer` | the signature's vendor (note in parentheses dropped) | same |
| `manufacturer:wikidata` | `Q108485435` for Flock Safety, `Q2347731` for Axis Communications | same |

The user can change, remove or add any tag (direction, mount, operator, `surveillance=outdoor` for a car park…). Not
proposed: `name` (the wiki says not to name an ALPR after its model), direction (Ghost Kit can't know it). Checks
before Upload (`OsmTags.problems`): no empty key or value, nothing over 255 characters, no key twice,
`man_made=surveillance` kept, a valid position, a non-empty comment.

**Position**: the pin's centre, 7 decimals. The sheet says it may be a few metres off and to check the map.

**Changeset**: `comment` (default "Add ALPR camera (Flock Safety) #deflock", editable), `created_by=Ghost Kit
<version>`, `source=survey`, and `hashtags=#deflock` when the comment has it.

## Duplicate check

When the review sheet opens: `GET https://api.openstreetmap.org/api/0.6/map?bbox=<left,bottom,right,top>` for a box
30 m around the pin (no token; no Overpass). Nodes with `man_made=surveillance` or any `surveillance:type` within
30 m are listed nearest first; the sheet warns, links the nearest, and the button becomes "It's a different camera:
upload". If the check fails the sheet says so and Upload stays available.

## Upload

All with `Authorization: Bearer <token>` and `User-Agent: GhostKit/<version>` (OSMF API usage policy: an identifying
User-Agent; one changeset per user action, three small requests, no bulk or automated edits):

1. `PUT /api/0.6/changeset/create` with `<osm><changeset><tag …/></changeset></osm>` → changeset id (text).
2. `PUT /api/0.6/node/create` with `<osm><node changeset="ID" lat="…" lon="…"><tag …/></node></osm>` → node id.
3. `PUT /api/0.6/changeset/ID/close`, also when step 2 failed.

XML is escaped (`& < > " '`, newlines and tabs as character references, other control characters dropped). Map
responses are parsed with DOCTYPE declarations refused.

## Privacy and Play data safety

User-initiated, item-by-item public contribution to OpenStreetMap under the user's own OSM account, reviewed first.
See `PRIVACY.md` and `store/play-data-safety.md` for the reasoning on the "data shared" answer.
