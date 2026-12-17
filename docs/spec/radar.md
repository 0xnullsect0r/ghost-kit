# Radar plug-in

A phone can't detect radar or lidar. A radar detector can, and Ghost Kit can listen to one (Settings → Add-ons).

## API

`sources-radar`: a `RadarSource` connects to a chosen device and reports whole **alert tables** (band, frequency,
front/rear strength, arrow, priority, junk). Each alert becomes a `RADAR` classification
(`core/addon/RadarClassification`) and goes through the same alert rules, cooldowns, pins and learned spots as
everything else; junk-flagged alerts never alert by themselves. An alert is passed on when it is new or 2+ bars
stronger.

## Valentine One Gen2 / V1connection LE

From Valentine Research's published ESP Specification and Bluetooth Addendum (and their MIT-licensed
AndroidESPLibrary2, used as the reference for the constants; no code copied):

- Service `92A0AFF4-9E05-11E2-AA59-F23C91AEC05E`; notifications on "V1 out, client in (short)"
  `92A0B2CE-9E05-11E2-AA59-F23C91AEC05E`; requests written to "client out, V1 in (short)"
  `92A0B6D4-9E05-11E2-AA59-F23C91AEC05E`.
- Packet: `0xAA`, `0xD0|dest`, `0xE0|origin`, id, length (incl. checksum), payload, [checksum = byte sum], `0xAB`.
  A V1 with origin `0x0A` uses checksums, `0x09` doesn't.
- Ghost Kit sends `reqStartAlertData` (`0x41`) once connected (as the V1connection, `0x06`, like Valentine's
  library) and `reqStopAlertData` (`0x42`) when it disconnects; it reads `respAlertData` (`0x43`): seven bytes per
  alert, `index<<4 | count`, frequency MSB/LSB (MHz), front, rear, band bits (`0x01` laser, `0x02` Ka, `0x04` K,
  `0x08` X, `0x10` Ku) with arrow bits (`0x20` front, `0x40` side, `0x80` rear), aux (`0x80` priority, `0x40`
  junk). Count 0 means no alerts.

Untested on hardware: Ari has no detector yet (PLAN §8: ask before buying). Others (Uniden, Escort, Cobra) only if a
documented link exists.
