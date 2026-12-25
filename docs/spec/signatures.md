# Signature database

`signatures/signatures.yaml` is the source; `scripts/build-signatures.py` validates it and writes
`signatures/signatures.json` (published, for the website) and the app's bundled copy
(`apps/android/core/src/main/resources/signatures.json`). CI fails if either is stale or the YAML is invalid.
`scripts/check-signature-links.py [--claims]` fetches every source (and checks OUIs, service UUIDs and company IDs
against the IEEE and Bluetooth SIG registries); it needs the network, so it runs weekly
(`.github/workflows/signature-links.yml`), not in CI. A dead source gets a better primary or an archive.org snapshot.
Licence: CC BY-SA 4.0. The first entries were seeded from the ghost-kit-research `signatures.json` (Ari's own,
sourced work) and extended from public sources only.

## Entry

| Key | Required | Meaning |
|---|---|---|
| `id` | yes | lowercase-kebab-case, unique, never reused |
| `category` | yes | `tracker`, `police`, `drone`, `camera`, `alpr`, `audio_sensor`, `radar`, `other` |
| `vendor`, `device` | yes | shown on the alert ("Axon", "Body camera / TASER") |
| `radio` | yes | `ble`, `wifi`, `btc` (Bluetooth Classic), `rid` (Remote ID over Bluetooth), `radar`, `esp32` |
| `match` | yes | see below; every key must hold, a list matches if any item does |
| `confidence` | yes | 0-1 (see the scale at the top of the YAML) |
| `alone` | no (true) | `false`: supporting evidence only, never alerts by itself (generic chip makers, radios, printers) |
| `source` | yes | a public https URL: IEEE registry, Bluetooth SIG assigned numbers, FCC filing, spec, paper, open-source project |
| `added`, `last_verified` | yes | YYYY-MM-DD |
| `status` | yes | `active` or `reported-dead` (still matched for old units, at 0.8x confidence) |
| `notes` | no | caveats, false-positive sources |

## Match keys

| Key | Radios | Matches when |
|---|---|---|
| `oui` | ble, wifi, btc, esp32 | the address is **public** (not random / locally administered) and starts with one of the prefixes (24-, 28- or 36-bit) |
| `name_regex` | ble, btc | the advertised name matches (anchored `^`) |
| `service_uuid` | ble, rid | one of the UUIDs is advertised (16-bit short form or full 128-bit) |
| `service_data_uuid` | ble, rid | the advert carries service data for one of the UUIDs |
| `company_id` | ble | the advert carries manufacturer data for this Bluetooth SIG company ID |
| `payload_hex` (+ `payload_mask`) | ble, rid | the manufacturer data (with `company_id`) or service data (with `service_data_uuid`) starts with these bytes, under the mask |
| `payload_ascii` | ble | this ASCII text appears in any manufacturer or service data |
| `payload_regex` | ble | the manufacturer data, read as Latin-1, contains a match |
| `ssid_regex` | wifi, esp32 | the network name matches (anchored `^`) |
| `wifi_ie` | wifi | a vendor-specific information element starts with these bytes (OUI + type + ...); Remote ID heard over Wi-Fi Aware (NaN) arrives wrapped in the beacon's FA:0B:BC 0x0D element, so `remote-id-wifi` covers both (see below) |
| `probe_ie_prefix` | esp32 | the probe-request element fingerprint starts with this (`2,12,127,221:506f9a16...`) |

Regexes must be anchored where noted, at most 200 characters, with no nested quantifiers, no back-references and
no two unbounded `.*`; the validator also times each one on long hostile inputs.

## Scoring

The classifier (`core/detect/Classifier.kt`) takes the strongest standalone hit as the lead (its category, vendor
and device are shown). Other hits for the same category raise the confidence by noisy-OR, except standalone hits
from the same vendor, which are the same evidence twice. If only `alone: false` signatures match, the advert is
logged and can support a patrol-vehicle inference, but it never alerts.

## Camera SSID hints

`camera-ssid-hint` matches setup hotspots of cheap Wi-Fi cameras by the app or model name they broadcast (V380,
LookCam, Yoosee, CamHi, "ipcam", "spycam", ...). These names come from the cameras' own manuals and app listings.
It is used by the hidden-camera sweep only (cameras don't alert by default) and is never proof.

## Remote ID over Wi-Fi Aware (NaN)

ASTM F3411 / ASD-STAN Remote ID has a third Wi-Fi transport besides the beacon: a drone publishes the Wi-Fi Aware
(NAN) service `org.opendroneid.remoteid` (service ID = the first 6 bytes of its SHA-256, `88:69:19:9D:92:09`) and
puts `[message counter][message or message pack]` in the service-specific info (public sources: opendroneid-core-c
`odid_wifi.h`, opendroneid receiver-android `WiFiNaNScanner`). On phones with Wi-Fi Aware, `scan/WifiAwareSource`
holds a passive subscription (never transmits) in Drive, and in Walk with the screen on. `core/detect/RemoteIdNan`
turns each discovery into a Wi-Fi advert carrying `FA:0B:BC 0D` + the service info, so the `remote-id-wifi` signature
and the Remote ID decoder handle it unchanged. Android hides the peer's MAC, so the advert's address is a locally
administered stand-in (`02:4E:` + the peer handle) and there is no signal strength.

## Contributing a signature

See CONTRIBUTING.md. Field captures exported from the app contain the vendor prefix only, never a full address or
a location.

A field capture (Settings → "Export a field capture") lists the devices heard in the last five minutes that matched
no signature, as JSON (`"format": "ghostkit-capture/1"`). Per device: `radio`, `oui` (public addresses only),
`name` and `ssid` (left out when they look personal, such as "Ari's iPhone" or a home network), `serviceUuids`,
`serviceData` and `manufacturer` (UUID or company ID → the first 4 bytes, hex), `wifiVendorElements` (OUI + type),
`probeFingerprint` (ESP32), and `heard`, `rssiMin`, `rssiMax`. The capture carries the date but no time of day, the app
and signature versions, and nothing else. The app keeps these devices in memory only, for five minutes, up to 200.

## Updates between releases

`.github/workflows/signatures.yml` publishes `signatures.json` and `signatures.json.sig` (SHA256withRSA, made with the
app's release key) to the `signatures-latest` release whenever `signatures/` changes on main. The app fetches them
weekly on Wi-Fi (Settings → Signature updates, on by default), verifies the signature against its own signing
certificate, and uses the download from the next start if its `updated` date is newer than the bundled database.

## Remote ID maker codes

The device sheet names a drone's maker from the first four characters of a serial-number UAS ID (ANSI/CTA-2063-A
manufacturer codes): 1581 DJI, 1748 Autel Robotics, 1701 Percepto, 1587 AgEagle. Source: FAA, "Remote ID Talking
Points" v2.1, https://www.faasafety.gov/files/gslac/library/documents/2023/Aug/388879/Remote%20ID%20Talking%20Points%20FINAL%20v2.1.pdf
