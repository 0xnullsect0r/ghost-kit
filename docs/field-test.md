# Field test sheet (M13, PLAN §10)

For the GMC Yukon run with the Pixel phone and the Pixel Watch 4. Print this, keep it on a clipboard, fill in the
blanks. One sheet per day; the battery runs and the 7-day pin re-check need more than one day anyway.

**Safety first.** The driver never handles the phone while moving. While driving, only Android Auto (Blindspot on
the head unit) and glances at the watch. Anything on this sheet that needs the phone, or writing, is done parked or
by a passenger. Public roads only; never stop to follow, film or approach police or anyone else.

Date: ____________  Phone / Android version: ________________  Ghost Kit version (Settings → About): __________

Watch: Pixel Watch 4, Wear OS ________  Blindspot version: __________  Weather / temperature: ______________

---

## A. Before leaving (at home, 20 minutes)

- [ ] Phone charged to 90 %+. Ghost Kit and Blindspot updated to the builds being tested.
- [ ] Ghost Kit onboarding done; Bluetooth, Wi-Fi scanning, notifications and location allowed. Location "all the
      time" if you want Drive to start after a restart without opening the app (Settings, "Your car's Bluetooth").
- [ ] Settings → Your car's Bluetooth: the Yukon is picked.
- [ ] Settings → Always-on full scanning is **off** (otherwise the battery numbers mean nothing).
- [ ] Optional: Developer options → "Wi-Fi scan throttling" off for faster Wi-Fi in Drive (note it here:
      throttling on / off ______). Leave it the same for the whole test.
- [ ] Watch paired; the Ghost Kit tile is added; the watch is charged.
- [ ] Tracker for check 2 in the bag (AirTag / Tile / SmartTag): which one ______________. If it is your own and is
      on the Watchlist as "ignore", take it off the Watchlist for the test.
- [ ] Look up on the Map tab (or deflock.me) 2-3 mapped Flock cameras on a route you can drive normally:
      1 ____________________  2 ____________________  3 ____________________
- [ ] Pick a likely false-positive spot for check 5 (a shop or office you pass often): ____________________
- [ ] Battery baseline for check 7 (laptop, phone on USB): `scripts/battery-report.sh start --mode drive`, then
      unplug. See section C. Start time ______  level ______ %

## B. The 10 checks

Write what you saw, not what you expected. "Nothing" is a result too.

### 1. Drive auto-start and Android Auto
Phone mounted and charging. Start the Yukon.
- Ghost Kit notification switched to Drive by itself within ~30 s of the car connecting: yes / no  (seconds: ____)
- Blindspot navigating on the head unit; Ghost Kit alert row shows there: yes / no / no alert happened
- Ghost Kit pins drawn on the Blindspot car map: yes / no
- After parking and switching off: Drive ended about 5 min later (check the notification when back): yes / no  (min: ____)

### 2. Follower alert with a known tracker
Tracker in the cabin for 20+ min across 3 places (stops at least a few hundred metres apart).
- Places / times: 1 ____________ ____  2 ____________ ____  3 ____________ ____
- Follower alert fired: yes / no  at ______ (minutes after the start: ____)
- Watch vibrated with the tracker pattern (3 short): yes / no
- Parked: marked it Real or False on the **watch**; the phone shows the same mark: yes / no
- Marked on the **phone**: works: yes / no

### 3. Flock cameras from the map
Drive past the cameras listed in A.
| Camera | Shown on the map | Approach alert from the map | Any RF hit (what) |
|---|---|---|---|
| 1 | yes / no | yes / no | |
| 2 | yes / no | yes / no | |
| 3 | yes / no | yes / no | |

(Few RF hits are expected without the ESP32.)

### 4. Patrol presence (no stopping, no following)
| Time | Place (rough) | What alerted (kind / name) | Pin appeared | Re-check after 7 days (date, expired / renewed) |
|---|---|---|---|---|
| | | | yes / no | |
| | | | yes / no | |

### 5. Learned spot after 3 trips
Pass the same harmless spot on 3 separate trips (separate drives, not 3 passes on one drive).
- Trip 1 date/time ________ alerted: yes / no   Trip 2 ________ yes / no   Trip 3 ________ yes / no
- After trip 3: Settings shows it as "Learned after 3 trips": yes / no
- Undo the mute (parked): works, and it alerts again next pass: yes / no

### 6. Drone (Remote ID)
Only if a drone is legally flying nearby (park, field).
- Seen in Ghost Kit: yes / no / no drone around   What it showed: ______________________   Distance (rough): ____ m

### 7. Battery
See section C for the laptop part. Fill in:
| Mode | Start time / % | End time / % | Minutes | %/h | Report file |
|---|---|---|---|---|---|
| Drive (phone charging in the car: note the charger) | | | | | |
| Walk (phone in pocket, screen mostly off, ~1 h) | | | | | |
| Low power (optional) | | | | | |

Target: Walk ≤ ~4 %/h. Drive is measured with the phone on the car charger, so look at Ghost Kit's estimated share
in the report rather than the % drop.

### 8. Watch
Judge from the real alerts during the day; a passenger (or you, parked) notes on the phone which kind each one was.
- The four haptic patterns (tracker 3 short, police gear long-short-long, drone 2 rising, radar rapid 5) can be told
  apart without looking: yes / no   Which ones get confused: ______________
- Tile mode switch changes the phone's mode (check the notification): yes / no
- Complication shows today's count: yes / no

### 9. Screen off for 30 minutes
Start ______ end ______. Phone screen off the whole time (mounted, Drive mode).
- Detections kept arriving during that time (look at the Detector tab / times afterwards): yes / no
- Roughly how many while screen off: ____   (compare with a similar 30 min screen on: ____)

### 10. Field capture of an unknown device
When something suspicious shows up that Ghost Kit doesn't recognise: **park first**, then within ~5 minutes (the
capture only holds what was heard in the last few minutes, in memory):
Settings → Your data → **Export a field capture** → share it (email to yourself, or save to Files).
- Captures exported: ____   Times / places (rough, kept by you, not in the file): ______________________
- Before sharing, open the file and check: vendor prefixes only, no full addresses, no location, no time of day.

---

## C. Battery report (laptop with adb)

Needs `adb` (Android platform tools) and Python 3 on the laptop, USB debugging on the phone, and this repo.

USB cable (the usual way; batterystats only counts while the phone is **not** charging):

```sh
scripts/battery-report.sh start --mode walk     # at home: resets the battery statistics, notes the level
# unplug, do the run (about an hour), come back, plug in
scripts/battery-report.sh finish                # saves the dump and prints the report
```

Wireless debugging (phone and laptop on the same Wi-Fi, `adb connect` done) can do it in one go:
`scripts/battery-report.sh run 60 --mode walk`.

For Drive the phone charges in the car, so use `start --mode drive --fake-unplug` before leaving and `finish` when
back: the power estimates (Ghost Kit's share, BLE/Wi-Fi/GPS time, wakelocks) are right even though the % drop isn't.

Already have a bug report (Developer options → Take bug report)? `scripts/battery-report.sh analyse bugreport-….zip --mode walk`.

The report prints %/h, Ghost Kit's estimated share, BLE scan time and starts, Wi-Fi scans, GPS time, wakelocks,
wakeup alarms and jobs, and a verdict. Files go to `./battery-runs/` (`…-report.txt` plus the raw dumps).

## D. Sending the results back

Put these in one folder and send it (or attach them to a GitHub issue titled "M13 field test, <date>"):

- A photo or scan of this sheet.
- `battery-runs/*-report.txt` and `*-batterystats.txt` for each run.
- The field capture JSON files from check 10 (already stripped of addresses and location; still read them first).
- Screenshots if something looked wrong (Android Auto screen photos: only taken parked).

Don't send: a full export of your Ghost Kit data, bug report zips (they contain much more than Ghost Kit), or
anything with your home location.
