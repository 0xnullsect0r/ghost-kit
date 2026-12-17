# ghostsensor ESP32 link

The optional ESP32 add-on (`firmware/ghostsensor`) sees Wi-Fi **probe requests**, which no stock phone can: the main
signal left from Flock cameras since their late-2025 firmware. Ghost Kit works fully without it.

## Firmware

Wi-Fi in promiscuous mode (management frames, channels 1-13, 220 ms dwell) and a passive BLE scan; nothing is sent to
other devices. Every observation is one JSON line on USB serial (as before, for `ghostmap`) and, when the phone is
connected, Wi-Fi lines also go over BLE:

| | |
|---|---|
| Advertised name | `ghostsensor` |
| Service | `8a16b63c-a42c-4d60-9122-dcee056d2233` |
| Lines characteristic (notify) | `4e97afdf-95ec-49c2-9755-c8867bf210f2` |
| MTU | requested 247; each line ends in `\n` and is split into MTU-3 chunks |

Only Wi-Fi lines are sent over BLE (the phone scans BLE itself). A line:

```json
{"radio":"wifi","frame":"probe","mac":"70:c9:4e:01:02:03","ssid":null,"ie":"2,12,127,221:506f9a16030103,45,191","rssi":-61,"chan":6}
```

`frame` is `probe` or `beacon`. `ie` is the element fingerprint: element ids in order, the SSID skipped, vendor
elements as `221:` plus their first 8 bytes in hex.

## App

`sources-esp32` connects (auto-reconnect with back-off) to the sensor chosen in Settings → Add-ons. Probes become
`esp32` adverts carrying the fingerprint (matched by `probe_ie_prefix` signatures, e.g. `flock-probe-fingerprint`);
beacons become ordinary Wi-Fi adverts. Everything else (alerts, pins, learned spots) is the same as for the phone's
own radios. `core/addon/Ghostsensor.kt` parses lines; tests in `AddOnTest`.
