# ghostsensor

ghostsensor is receive-only ESP32 firmware that forwards raw Wi-Fi management
frames (beacons **and probe requests**) and BLE advertisements to the Ghost Kit
app over Bluetooth LE (Settings → Add-ons) or to ghostmap over USB, one JSON
line per observation. The BLE link is specified in `docs/spec/esp32-link.md`.

Why it exists: since late 2025 the reliable Flock signal is a wildcard Wi-Fi
**probe request** carrying a distinctive information-element fingerprint
(see `content/guides/layers/detection.md`). Phones can't see probe
requests, and a laptop needs a second, monitor-mode adapter. A ~$8 ESP32-S3
in promiscuous mode can see them.

The firmware is a dumb sensor. All signature matching happens in the app (or ghostmap)
(`signatures/signatures.yaml`), so updating signatures never means
reflashing.

## Hardware

* Seeed **XIAO ESP32-S3** (recommended, native USB) or any ESP32 dev board
* A USB-C cable. Optionally a USB GPS on the same host for geotagging

## Build and flash

```sh
pip install platformio
cd firmware/ghostsensor
pio run -e xiao_esp32s3 -t upload        # or -e esp32dev
pio device monitor                       # you should see {"ghostsensor":"ready",...}
```

## Use

```sh
ghostmap scan --backend serial --port /dev/ttyACM0 --gpsd --log hits.jsonl --bell
ghostmap sightings hits.jsonl -o scan.geojson
```

## Behavior

* Hops 2.4 GHz channels 1–13 with a 220 ms dwell. Flock radios probe about
  every 125 ms while hopping, so each dwell usually catches one.
* Suppresses repeat (MAC, frame type) observations for 5 s, to keep the serial
  link light.
* BLE is a **passive** scan: no scan requests are sent.
* Wi-Fi runs in `WIFI_MODE_NULL` with promiscuous receive. It never
  associates, probes, deauthenticates or transmits.
* The only thing it transmits is its own BLE advertisement and link for your
  phone (build flag `GK_BLE_LINK`, on by default; set `-DGK_BLE_LINK=0` for a
  USB-only sensor that transmits nothing at all).

## Legal

Receiving unencrypted management frames and advertisements is legal in the
US (see content/guides/legal.md §3). Don't modify the firmware to transmit, jam,
deauthenticate, or connect to devices you don't own.

## Status

The firmware compiles for `seeed_xiao_esp32s3` and `esp32dev`. It has **not
yet been drive-tested** against Flock units; field-validation results will be
published in `docs/status.md`.
