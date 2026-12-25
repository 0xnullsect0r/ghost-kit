#!/usr/bin/env python3
"""Ghost Kit battery report (PLAN §10 Battery, §11 "Walk <= ~4%/h").

Reads `adb shell dumpsys batterystats --charged dev.nullsect0r.ghostkit` text (or a bugreport .zip / .txt, which
holds the full batterystats dump) and prints what matters for Ghost Kit: battery %/h, Ghost Kit's estimated share,
wakelocks, BLE scan time and starts, Wi-Fi scans, GPS time, wakeup alarms and jobs, with verdicts per mode.

  python3 scripts/battery-report.py FILE [--mode walk|drive|low_power] [--minutes N]
                                         [--start-level P --end-level P] [--json]

scripts/battery-report.sh drives the phone over adb and calls this. Standard library only.
"""
from __future__ import annotations

import argparse
import io
import json
import re
import sys
import zipfile

PACKAGE = "dev.nullsect0r.ghostkit"

# Budgets the verdicts check against. Per hour of battery time.
WALK_TARGET_PCT_H = 4.0                     # PLAN §5.4, §11
WIFI_SCANS_DRIVE_MAX_H = 120                # Android: 4 per 2 minutes for a foreground app
WIFI_SCANS_WALK_MAX_H = 60                  # Walk scans every 60 s, and only with the screen on
BLE_STARTS_MAX_H = 60                       # one long-running scan, restarted on mode / screen changes only
WAKEUP_ALARMS_MAX_H = 12                    # WorkManager jobs are daily/weekly; we set no alarms of our own
WAKELOCK_MAX_FRACTION = 0.01                # partial wakelocks held for more than 1% of battery time


# ---------------------------------------------------------------------------------------------------------------
# Durations

_DUR = re.compile(r"(?:(\d+)d\s*)?(?:(\d+)h\s*)?(?:(\d+)m(?!s)\s*)?(?:(\d+)s\s*)?(?:(\d+)ms)?")


def parse_duration_ms(text: str) -> int | None:
    """'1h 0m 4s 211ms' -> 3604211. '0ms' -> 0. Returns None when nothing looks like a duration."""
    text = text.strip()
    m = _DUR.match(text)
    if not m or not any(m.groups()):
        return None
    d, h, mi, s, ms = (int(g) if g else 0 for g in m.groups())
    return (((d * 24 + h) * 60 + mi) * 60 + s) * 1000 + ms


_DUR_TOKEN = r"((?:\d+d\s*)?(?:\d+h\s*)?(?:\d+m\s+)?(?:\d+s\s*)?\d+ms|0)"


def fmt_ms(ms: int | None) -> str:
    if ms is None:
        return "-"
    s = ms // 1000
    h, rem = divmod(s, 3600)
    m, sec = divmod(rem, 60)
    if h:
        return f"{h}h {m:02d}m"
    if m:
        return f"{m}m {sec:02d}s"
    return f"{ms / 1000:.1f}s"


# ---------------------------------------------------------------------------------------------------------------
# Input


def read_input(path: str) -> str:
    """Batterystats text from a .txt dump, a bugreport .txt, or a bugreport .zip."""
    if path == "-":
        return sys.stdin.read()
    with open(path, "rb") as f:
        head = f.read(4)
    if head.startswith(b"PK"):
        with zipfile.ZipFile(path) as z:
            names = [n for n in z.namelist() if re.search(r"bugreport.*\.txt$", n) and "/" not in n.strip("/")]
            names = names or [n for n in z.namelist() if n.endswith(".txt")]
            if not names:
                raise SystemExit(f"{path}: no bugreport text inside the zip")
            names.sort(key=lambda n: z.getinfo(n).file_size, reverse=True)
            with z.open(names[0]) as f:
                text = io.TextIOWrapper(f, encoding="utf-8", errors="replace").read()
    else:
        with open(path, encoding="utf-8", errors="replace") as f:
            text = f.read()
    return extract_batterystats(text)


def extract_batterystats(text: str) -> str:
    """A bugreport holds many services: keep the batterystats section. Plain dumps pass through."""
    start = text.find("DUMP OF SERVICE batterystats:")
    if start < 0:
        return text
    end = text.find("\nDUMP OF SERVICE ", start + 10)
    # bugreports print the section as "---- ... DUMP OF SERVICE batterystats:" and end with a "was the duration" line
    return text[start:end if end > 0 else len(text)]


# ---------------------------------------------------------------------------------------------------------------
# Parsing


def _first(pattern: str, text: str, flags=0):
    m = re.search(pattern, text, flags)
    return m


def parse_header(text: str) -> dict:
    """Device-wide numbers from the "Statistics since last charge" block."""
    h: dict = {}
    # Only the "since last charge" part: bugreports also print "since unplugged" etc. further down.
    sec = text
    i = text.find("Statistics since last charge:")
    if i >= 0:
        sec = text[i:]
    if m := _first(r"Time on battery:\s*(.+?)\s*\(", sec):
        h["battery_ms"] = parse_duration_ms(m.group(1))
    if m := _first(r"Time on battery screen off:\s*(.+?)\s*\(", sec):
        h["screen_off_ms"] = parse_duration_ms(m.group(1))
    if m := _first(r"Screen on:\s*(.+?)\s*\(", sec):
        h["screen_on_ms"] = parse_duration_ms(m.group(1))
    if m := _first(r"Estimated battery capacity:\s*(\d+)\s*mAh", sec):
        h["capacity_mah"] = int(m.group(1))
    if m := _first(r"Last learned battery capacity:\s*(\d+)\s*mAh", sec):
        h["learned_capacity_mah"] = int(m.group(1))
    if m := _first(r"^\s*Discharge:\s*([\d.]+)\s*mAh", sec, re.M):
        h["discharge_mah"] = float(m.group(1))
    if m := _first(r"currently on battery:\s*(true|false)", sec):
        h["on_battery_now"] = m.group(1) == "true"
    if m := _first(r"Amount discharged \(lower bound\):\s*(\d+)", sec):
        h["discharged_lower_pct"] = int(m.group(1))
    if m := _first(r"Amount discharged \(upper bound\):\s*(\d+)", sec):
        h["discharged_upper_pct"] = int(m.group(1))
    if m := _first(r"Total partial wakelock time:\s*(.+)", sec):
        h["device_partial_wakelock_ms"] = parse_duration_ms(m.group(1))
    if m := _first(r"Bluetooth scan time:\s*(.+)", sec):
        h["device_bt_scan_ms"] = parse_duration_ms(m.group(1))
    if m := _first(r"Capacity:\s*([\d.]+),\s*Computed drain:\s*([\d.]+)(?:,\s*actual drain:\s*([\d.]+)(?:-([\d.]+))?)?", sec):
        h["computed_drain_mah"] = float(m.group(2))
        if m.group(3):
            lo = float(m.group(3))
            hi = float(m.group(4)) if m.group(4) else lo
            h["actual_drain_mah"] = (lo, hi)
    return h


def find_uid(text: str, package: str = PACKAGE) -> str | None:
    """The uid label ("u0a245") whose block lists the package's Apk or Proc."""
    for m in re.finditer(r"^  (u\d+a\d+|u\d+i\d+|\d+):\s*$", text, re.M):
        start = m.end()
        nxt = re.search(r"^  (?:u\d+[ai]\d+|\d+):\s*$|^\S", text[start:], re.M)
        block = text[start:start + nxt.start()] if nxt else text[start:]
        if re.search(rf"^\s+(?:Apk|Proc) {re.escape(package)}:", block, re.M):
            return m.group(1)
    return None


def uid_block(text: str, uid: str) -> str:
    m = re.search(rf"^  {re.escape(uid)}:\s*$", text, re.M)
    if not m:
        return ""
    start = m.end()
    nxt = re.search(r"^  (?:u\d+[ai]\d+|\d+):\s*$|^\S", text[start:], re.M)
    return text[start:start + nxt.start()] if nxt else text[start:]


def parse_power(text: str, uid: str) -> dict:
    """The app's line in "Estimated power use (mAh)": total and per-component mAh."""
    p: dict = {}
    m = re.search(rf"^\s*UID {re.escape(uid)}:\s*([\d.]+)(.*)$", text, re.M)
    if not m:
        return p
    p["total_mah"] = float(m.group(1))
    for part in ("fg", "bg", "fgs", "cached"):
        if pm := re.search(rf"\b{part}:\s*([\d.]+)", m.group(2)):
            p[part + "_mah"] = float(pm.group(1))
    # The next indented line: "cpu=9.12 bluetooth=20.1 ..." (Android 14+); older builds list "Wake: x" etc.
    rest = text[m.end():].split("\n")
    comps: dict = {}
    for line in rest[1:4]:
        if not line.startswith("      ") or line.strip().startswith("("):
            break
        for k, v in re.findall(r"([a-z_]+)=([\d.]+)", line):
            comps[k] = comps.get(k, 0.0) + float(v)
    if comps:
        p["components_mah"] = comps
    return p


_WL = re.compile(r"^\s+Wake lock (.+?):\s+" + _DUR_TOKEN + r"\s+partial\s+\((\d+) times\)(?:\s+max=(\d+))?", re.M)


def parse_uid(block: str, package: str = PACKAGE) -> dict:
    u: dict = {}
    # Wakelocks: "Wake lock NAME: 1s 812ms partial (1 times) max=1812 actual=1812, ... realtime"
    wls = []
    for m in _WL.finditer(block):
        wls.append({"name": m.group(1), "ms": parse_duration_ms(m.group(2)) or 0, "count": int(m.group(3)),
                    "max_ms": int(m.group(4)) if m.group(4) else None})
    wls.sort(key=lambda w: w["ms"], reverse=True)
    u["wakelocks"] = wls
    if m := re.search(r"TOTAL wake:\s*" + _DUR_TOKEN + r"\s+blamed partial", block):
        u["wakelock_total_ms"] = parse_duration_ms(m.group(1))
    elif wls:
        u["wakelock_total_ms"] = sum(w["ms"] for w in wls)
    else:
        u["wakelock_total_ms"] = 0

    # Bluetooth LE scans
    if m := re.search(r"Bluetooth Scan \(total (?:blamed )?realtime\):\s*" + _DUR_TOKEN + r"\s*\((\d+) times\)", block):
        u["ble_scan_ms"] = parse_duration_ms(m.group(1))
        u["ble_scan_starts"] = int(m.group(2))
    if m := re.search(r"Bluetooth Scan \(background realtime\):\s*" + _DUR_TOKEN + r"\s*\((\d+) times\)", block):
        u["ble_scan_bg_ms"] = parse_duration_ms(m.group(1))
    if m := re.search(r"Bluetooth Scan Results:\s*(\d+)(?:\s*\((\d+) in background\))?", block):
        u["ble_results"] = int(m.group(1))
    if m := re.search(r"Unoptimized Bluetooth Scan \(realtime\):\s*" + _DUR_TOKEN + r"\s*\((\d+) times\)", block):
        u["ble_unfiltered_ms"] = parse_duration_ms(m.group(1))
    u["ble_running_now"] = bool(re.search(r"Bluetooth Scan .*currently running", block))

    # Wi-Fi scans: "Wifi Scan (blamed): 9s 112ms (0.3%) 9x" (older builds: "Wifi Scan: ... 9x")
    if m := re.search(r"Wifi Scan(?: \(blamed\))?:\s*" + _DUR_TOKEN + r".*?(\d+)x", block):
        u["wifi_scan_ms"] = parse_duration_ms(m.group(1))
        u["wifi_scans"] = int(m.group(2))
    if m := re.search(r"Background Wifi Scan:\s*" + _DUR_TOKEN + r".*?(\d+)x", block):
        u["wifi_scans_bg"] = int(m.group(2))

    # GPS: "Sensor GPS: 3m 0s 12ms realtime (3 times)"
    if m := re.search(r"Sensor GPS:\s*" + _DUR_TOKEN + r"\s+realtime(?:\s*\((\d+) times\))?", block):
        u["gps_ms"] = parse_duration_ms(m.group(1))
        u["gps_requests"] = int(m.group(2)) if m.group(2) else None
    else:
        u["gps_ms"] = 0

    # Alarms and jobs
    if m := re.search(r"^\s+(\d+) wakeup alarms", block, re.M):
        u["wakeup_alarms"] = int(m.group(1))
    u["alarms"] = [{"tag": t, "count": int(c)} for t, c in re.findall(r"Wakeup alarm (.+?):\s*(\d+) times", block)]
    if "wakeup_alarms" not in u:
        u["wakeup_alarms"] = sum(a["count"] for a in u["alarms"])
    jobs = []
    for m in re.finditer(r"^\s+Job (?!Completions)(.+?):\s+" + _DUR_TOKEN + r"\s+realtime\s*\((\d+) times\)", block, re.M):
        jobs.append({"name": m.group(1), "ms": parse_duration_ms(m.group(2)) or 0, "count": int(m.group(3))})
    u["jobs"] = jobs

    # Time and CPU
    if m := re.search(r"Fg Service for:\s*(.+)", block):
        u["fgs_ms"] = parse_duration_ms(m.group(1))
    if m := re.search(r"Top for:\s*(.+)", block):
        u["top_ms"] = parse_duration_ms(m.group(1))
    if m := re.search(r"Total cpu time:\s*u=(.+?)\s+s=(.+)", block):
        u["cpu_ms"] = (parse_duration_ms(m.group(1)) or 0) + (parse_duration_ms(m.group(2)) or 0)
    if m := re.search(r"Proc " + re.escape(package) + r":\s*\n\s*CPU:\s*(.+?)\s+usr\s*\+\s*(.+?)\s+krn", block):
        u["proc_cpu_ms"] = (parse_duration_ms(m.group(1)) or 0) + (parse_duration_ms(m.group(2)) or 0)
    if m := re.search(r"Service " + re.escape(package) + r"\.service\.ScanService:\s*\n\s*Created for:\s*(.+?)\s+uptime", block):
        u["service_uptime_ms"] = parse_duration_ms(m.group(1))
    return u


def parse(text: str, package: str = PACKAGE) -> dict:
    text = extract_batterystats(text)
    r: dict = {"header": parse_header(text), "package": package}
    uid = find_uid(text, package)
    r["uid"] = uid
    if uid:
        r["power"] = parse_power(text, uid)
        r["app"] = parse_uid(uid_block(text, uid), package)
    return r


# ---------------------------------------------------------------------------------------------------------------
# Verdicts


def analyse(r: dict, mode: str | None = None, minutes: float | None = None,
            start_level: int | None = None, end_level: int | None = None) -> dict:
    h, app, power = r["header"], r.get("app") or {}, r.get("power") or {}
    hours = (h.get("battery_ms") or 0) / 3_600_000
    if hours <= 0 and minutes:
        hours = minutes / 60
    a: dict = {"hours": hours, "mode": mode, "notes": [], "fails": [], "warns": []}

    if h.get("on_battery_now") is False and (h.get("battery_ms") or 0) == 0:
        a["fails"].append("No time on battery recorded: the phone was charging (USB counts). Unplug for the run, "
                          "use wireless debugging, or pass --fake-unplug to battery-report.sh.")
    if hours <= 0:
        return a

    # %/h, best source first: the level change the script recorded, then batterystats' own bounds, then mAh.
    pct = None
    if start_level is not None and end_level is not None and minutes:
        pct = (start_level - end_level) / (minutes / 60)
        a["pct_source"] = f"battery level {start_level}% -> {end_level}% over {minutes:g} min"
    elif "discharged_lower_pct" in h and "discharged_upper_pct" in h and (h["discharged_upper_pct"] > 0):
        mid = (h["discharged_lower_pct"] + h["discharged_upper_pct"]) / 2
        pct = mid / hours
        a["pct_source"] = f"batterystats: {h['discharged_lower_pct']}-{h['discharged_upper_pct']}% over {fmt_ms(h['battery_ms'])}"
        a["pct_range"] = (h["discharged_lower_pct"] / hours, h["discharged_upper_pct"] / hours)
    elif h.get("discharge_mah") and h.get("capacity_mah"):
        pct = h["discharge_mah"] / h["capacity_mah"] * 100 / hours
        a["pct_source"] = f"{h['discharge_mah']:g} mAh of {h['capacity_mah']} mAh"
    a["pct_per_hour"] = pct

    cap = h.get("learned_capacity_mah") or h.get("capacity_mah")
    if power.get("total_mah") is not None:
        a["app_mah"] = power["total_mah"]
        if cap:
            a["app_pct_per_hour"] = power["total_mah"] / cap * 100 / hours
        drain = h.get("computed_drain_mah") or h.get("discharge_mah")
        if drain:
            a["app_share"] = power["total_mah"] / drain

    if not r.get("uid"):
        a["fails"].append(f"{r['package']} isn't in this dump: was it installed and running? "
                          "(The dump must be taken with the package name or be a full dump.)")
        return a

    per_h = lambda n: (n or 0) / hours  # noqa: E731
    a["ble_starts_per_hour"] = per_h(app.get("ble_scan_starts"))
    a["wifi_scans_per_hour"] = per_h(app.get("wifi_scans"))
    a["wakeup_alarms_per_hour"] = per_h(app.get("wakeup_alarms"))
    a["gps_fraction"] = (app.get("gps_ms") or 0) / (hours * 3_600_000)
    a["wakelock_fraction"] = (app.get("wakelock_total_ms") or 0) / (hours * 3_600_000)
    a["ble_fraction"] = (app.get("ble_scan_ms") or 0) / (hours * 3_600_000)

    if hours < 0.25:
        a["warns"].append(f"Only {fmt_ms(h['battery_ms'])} on battery: %/h is rough below 15 min (aim for 60 min).")

    m = (mode or "").lower().replace("-", "_")
    if m == "walk" and pct is not None:
        (a["fails"] if pct > WALK_TARGET_PCT_H else a["notes"]).append(
            f"Walk target <= {WALK_TARGET_PCT_H:g}%/h: measured {pct:.1f}%/h (whole phone).")
    if a["wakelock_fraction"] > WAKELOCK_MAX_FRACTION:
        top = app["wakelocks"][0]["name"] if app.get("wakelocks") else "?"
        a["warns"].append(f"Ghost Kit held partial wakelocks {a['wakelock_fraction'] * 100:.1f}% of the time (top: {top}).")
    for w in app.get("wakelocks", []):
        if w.get("max_ms") and w["max_ms"] > 60_000:
            a["warns"].append(f"Wakelock {w['name']} was held up to {fmt_ms(w['max_ms'])} at once.")
    if a["ble_starts_per_hour"] > BLE_STARTS_MAX_H:
        a["warns"].append(f"{a['ble_starts_per_hour']:.0f} BLE scan starts/h: expected one long scan restarted on "
                          f"mode or screen changes (Android throttles >5 starts in 30 s).")
    if app.get("ble_scan_starts") is not None and app.get("ble_scan_ms") == 0 and m in ("walk", "drive", "low_power"):
        a["fails"].append("No BLE scanning at all: check Bluetooth permission and that the service ran.")
    wifi_max = WIFI_SCANS_DRIVE_MAX_H if m == "drive" else WIFI_SCANS_WALK_MAX_H if m == "walk" else 0 if m == "low_power" else None
    if wifi_max is not None and a["wifi_scans_per_hour"] > wifi_max + 2:
        a["warns"].append(f"{a['wifi_scans_per_hour']:.0f} Wi-Fi scans/h is above the {m} budget ({wifi_max}/h).")
    if m in ("walk", "low_power") and a["gps_fraction"] > 0.05:
        a["warns"].append(f"GPS on {a['gps_fraction'] * 100:.0f}% of the time in {m} mode: it should use the network "
                          f"provider (GPS only on phones without one).")
    if a["wakeup_alarms_per_hour"] > WAKEUP_ALARMS_MAX_H:
        a["warns"].append(f"{a['wakeup_alarms_per_hour']:.0f} wakeup alarms/h attributed to Ghost Kit.")
    for j in app.get("jobs", []):
        if j["count"] / hours > 4:
            a["warns"].append(f"Job {j['name']} ran {j['count']} times ({j['count'] / hours:.0f}/h).")
    if app.get("fgs_ms") is not None and app["fgs_ms"] < 0.9 * hours * 3_600_000:
        a["warns"].append(f"The foreground service ran {fmt_ms(app['fgs_ms'])} of {fmt_ms(h['battery_ms'])}: "
                          f"was scanning paused or the service killed?")
    return a


# ---------------------------------------------------------------------------------------------------------------
# Output


def render(r: dict, a: dict, label: str | None = None) -> str:
    h, app, power = r["header"], r.get("app") or {}, r.get("power") or {}
    out = []
    w = out.append
    w(f"Ghost Kit battery report{(' - ' + label) if label else ''}")
    w("=" * 60)
    w(f"Mode:                 {a.get('mode') or '(not given)'}")
    w(f"Time on battery:      {fmt_ms(h.get('battery_ms'))} (screen on {fmt_ms(h.get('screen_on_ms'))}, "
      f"off {fmt_ms(h.get('screen_off_ms'))})")
    if a.get("pct_per_hour") is not None:
        rng = a.get("pct_range")
        extra = f" (range {rng[0]:.1f}-{rng[1]:.1f})" if rng else ""
        w(f"Battery used:         {a['pct_per_hour']:.1f} %/h{extra}  [{a.get('pct_source')}]")
    if h.get("discharge_mah") is not None:
        w(f"Phone discharge:      {h['discharge_mah']:g} mAh (capacity {h.get('capacity_mah', '?')} mAh)")
    if a.get("app_mah") is not None:
        share = f", {a['app_share'] * 100:.0f}% of the phone's use" if a.get("app_share") else ""
        pph = f" = {a['app_pct_per_hour']:.2f} %/h" if a.get("app_pct_per_hour") is not None else ""
        w(f"Ghost Kit estimate:   {a['app_mah']:.1f} mAh{pph}{share}")
        if power.get("components_mah"):
            comps = ", ".join(f"{k} {v:.1f}" for k, v in sorted(power["components_mah"].items(), key=lambda kv: -kv[1]) if v > 0)
            w(f"  by part (mAh):      {comps}")
    if r.get("uid"):
        w(f"App uid:              {r['uid']}")
        w("")
        w("Radios")
        w(f"  BLE scanning:       {fmt_ms(app.get('ble_scan_ms'))} ({a.get('ble_fraction', 0) * 100:.0f}% of the time), "
          f"{app.get('ble_scan_starts', '-')} starts ({a.get('ble_starts_per_hour', 0):.1f}/h), "
          f"{app.get('ble_results', '-')} results")
        if app.get("ble_unfiltered_ms") is not None:
            w(f"  BLE unfiltered:     {fmt_ms(app['ble_unfiltered_ms'])} (screen-on full scans)")
        w(f"  Wi-Fi scans:        {app.get('wifi_scans', 0)} ({a.get('wifi_scans_per_hour', 0):.1f}/h), "
          f"{app.get('wifi_scans_bg', 0)} in background")
        w(f"  GPS:                {fmt_ms(app.get('gps_ms'))} ({a.get('gps_fraction', 0) * 100:.0f}% of the time)"
          + (f", {app['gps_requests']} requests" if app.get("gps_requests") is not None else ""))
        w("")
        w("CPU and wake")
        w(f"  Foreground service: {fmt_ms(app.get('fgs_ms'))}; app on screen {fmt_ms(app.get('top_ms'))}")
        w(f"  CPU time:           {fmt_ms(app.get('cpu_ms'))}")
        w(f"  Partial wakelocks:  {fmt_ms(app.get('wakelock_total_ms'))} ({a.get('wakelock_fraction', 0) * 100:.2f}%)")
        for wl in app.get("wakelocks", [])[:8]:
            w(f"    {fmt_ms(wl['ms']):>8}  {wl['count']:>4}x  {wl['name']}")
        w(f"  Wakeup alarms:      {app.get('wakeup_alarms', 0)} ({a.get('wakeup_alarms_per_hour', 0):.1f}/h)")
        for al in app.get("alarms", [])[:6]:
            w(f"    {al['count']:>4}x  {al['tag']}")
        w(f"  Jobs:               {sum(j['count'] for j in app.get('jobs', []))}")
        for j in app.get("jobs", [])[:6]:
            w(f"    {fmt_ms(j['ms']):>8}  {j['count']:>4}x  {j['name']}")
    w("")
    w("Verdict")
    if not (a["fails"] or a["warns"]):
        w("  OK: nothing out of budget.")
    for x in a["fails"]:
        w(f"  FAIL  {x}")
    for x in a["warns"]:
        w(f"  WARN  {x}")
    for x in a["notes"]:
        w(f"  ok    {x}")
    return "\n".join(out) + "\n"


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n\n")[0])
    ap.add_argument("file", help="batterystats text, bugreport .txt or .zip, or - for stdin")
    ap.add_argument("--mode", choices=["walk", "drive", "low_power", "always_on"], help="mode that was running")
    ap.add_argument("--minutes", type=float, help="length of the run (when levels are given)")
    ap.add_argument("--start-level", type=int)
    ap.add_argument("--end-level", type=int)
    ap.add_argument("--label", help="a title for the report, e.g. 'Walk, pocket, city'")
    ap.add_argument("--package", default=PACKAGE)
    ap.add_argument("--json", action="store_true", help="print JSON instead of text")
    args = ap.parse_args(argv)
    text = read_input(args.file)
    r = parse(text, args.package)
    a = analyse(r, args.mode, args.minutes, args.start_level, args.end_level)
    if args.json:
        print(json.dumps({"parsed": r, "analysis": a}, indent=2, default=list))
    else:
        sys.stdout.write(render(r, a, args.label))
    return 1 if a["fails"] else 0


if __name__ == "__main__":
    sys.exit(main())
