#!/usr/bin/env python3
"""Validate signatures/signatures.yaml and build its JSON (PLAN §6; schema in docs/spec/signatures.md).

  python3 scripts/build-signatures.py           validate, write signatures/signatures.json + the app's copy
  python3 scripts/build-signatures.py --check   validate, fail if either JSON is stale (CI)

Checks: the schema, unique ids, a public https source on every entry, dates, value formats, which match keys a
radio can use, and regex safety (anchored where it matters, short, no nested quantifiers or back-references, and
quick on a hostile input). Needs PyYAML."""
import datetime
import json
import pathlib
import re
import signal
import sys
import time

import yaml

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "signatures/signatures.yaml"
OUT_PUBLIC = ROOT / "signatures/signatures.json"
OUT_APP = ROOT / "apps/android/core/src/main/resources/signatures.json"

CATEGORIES = {"tracker", "police", "drone", "camera", "alpr", "audio_sensor", "radar", "other"}
RADIOS = {"ble", "wifi", "btc", "rid", "radar", "esp32"}
STATUS = {"active", "reported-dead"}
TOP = {"id", "category", "vendor", "device", "radio", "match", "confidence", "alone", "source", "added",
       "last_verified", "status", "notes"}
REQUIRED = TOP - {"alone", "notes"}
# match key -> radios it applies to
MATCH = {
    "oui": {"ble", "wifi", "btc", "esp32"},
    "name_regex": {"ble", "btc"},
    "service_uuid": {"ble", "rid"},
    "service_data_uuid": {"ble", "rid"},
    "company_id": {"ble"},
    "payload_hex": {"ble", "rid"},
    "payload_mask": {"ble", "rid"},
    "payload_ascii": {"ble"},
    "payload_regex": {"ble"},
    "ssid_regex": {"wifi", "esp32"},
    "wifi_ie": {"wifi"},
    "probe_ie_prefix": {"esp32"},
}
OUI = re.compile(r"^[0-9A-F]{2}(:[0-9A-F]{2}){2}(:[0-9A-F]|:[0-9A-F]{2}:[0-9A-F])?$")  # MA-L, MA-M (28), MA-S (36)
UUID16 = re.compile(r"^[0-9a-f]{4}$")
UUID128 = re.compile(r"^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$")
HEX = re.compile(r"^(?:[0-9A-Fa-f]{2})+$")
DATE = re.compile(r"^\d{4}-\d{2}-\d{2}$")
ID = re.compile(r"^[a-z0-9]+(-[a-z0-9]+)*$")
NESTED = re.compile(r"\((?:[^()\\]|\\.)*[+*}](?:[^()\\]|\\.)*\)[+*{]")


def regex_problems(pat, anchored):
    out = []
    if len(pat) > 200:
        out.append("longer than 200 characters")
    if anchored and not (pat.startswith("^") or pat.startswith("(?i:^") or pat.startswith("^(?i")):
        out.append("must be anchored with ^")
    if re.search(r"\\[1-9]|\(\?P=", pat):
        out.append("uses a back-reference")
    if NESTED.search(pat):
        out.append("has a nested quantifier (catastrophic backtracking)")
    if re.search(r"(?<!\\)\.\*.*(?<!\\)\.\*", pat):
        out.append("has two unbounded .* (use bounded {0,n})")
    try:
        rx = re.compile(pat)
    except re.error as e:
        return out + [f"does not compile: {e}"]
    if out:  # never time a pattern already known to be unsafe: it could hang
        return out
    def too_slow(*_):
        raise TimeoutError
    signal.signal(signal.SIGALRM, too_slow)
    try:
        for probe in ("a" * 5000 + "!", "0" * 5000 + "!", "-" * 5000, "A1" * 2500):
            signal.alarm(1)  # a backtracking blow-up the static checks missed must not hang CI
            t = time.perf_counter()
            rx.search(probe)
            signal.alarm(0)
            if time.perf_counter() - t > 0.05:
                out.append("slow on a long input")
                break
    except TimeoutError:
        out.append("slow on a long input (catastrophic backtracking)")
    finally:
        signal.alarm(0)
    return out


def validate(doc):
    errs = []
    if not isinstance(doc, dict) or doc.get("version") != 1 or not isinstance(doc.get("signatures"), list):
        return ["top level needs version: 1 and a signatures list"]
    if not DATE.match(str(doc.get("updated", ""))):
        errs.append("top level: updated must be YYYY-MM-DD")
    seen = set()
    for i, s in enumerate(doc["signatures"]):
        where = f"signature #{i} ({s.get('id', '?') if isinstance(s, dict) else '?'})"
        if not isinstance(s, dict):
            errs.append(f"{where}: not a mapping"); continue
        e = lambda m: errs.append(f"{where}: {m}")
        for k in REQUIRED - s.keys():
            e(f"missing {k}")
        for k in s.keys() - TOP:
            e(f"unknown key {k}")
        sid = s.get("id", "")
        if not ID.match(str(sid)):
            e("id must be lowercase-kebab-case")
        if sid in seen:
            e("duplicate id")
        seen.add(sid)
        if s.get("category") not in CATEGORIES:
            e(f"category must be one of {sorted(CATEGORIES)}")
        radio = s.get("radio")
        if radio not in RADIOS:
            e(f"radio must be one of {sorted(RADIOS)}")
        for k in ("vendor", "device"):
            if not isinstance(s.get(k), str) or not s.get(k).strip():
                e(f"{k} must be a non-empty string")
        c = s.get("confidence")
        if not isinstance(c, (int, float)) or not 0 < c <= 1:
            e("confidence must be in (0, 1]")
        src = s.get("source")
        if not isinstance(src, str) or not re.match(r"^https://[^\s]+$", src):
            e("source must be an https URL (every signature needs a public source)")
        for k in ("added", "last_verified"):
            v = str(s.get(k, ""))
            if not DATE.match(v):
                e(f"{k} must be YYYY-MM-DD")
            else:
                try:
                    datetime.date.fromisoformat(v)
                except ValueError:
                    e(f"{k} is not a real date")
        if s.get("status") not in STATUS:
            e(f"status must be one of {sorted(STATUS)}")
        if "alone" in s and not isinstance(s["alone"], bool):
            e("alone must be true or false")
        m = s.get("match")
        if not isinstance(m, dict) or not m:
            e("match must be a non-empty mapping"); continue
        for k, v in m.items():
            if k not in MATCH:
                e(f"unknown match key {k}"); continue
            if radio in RADIOS and radio not in MATCH[k]:
                e(f"match key {k} does not apply to radio {radio}")
            if k == "oui":
                if not isinstance(v, list) or not v:
                    e("oui must be a non-empty list")
                for o in v or []:
                    if not isinstance(o, str) or not OUI.match(o):
                        e(f"bad OUI {o!r} (want AA:BB:CC, upper case)")
                    elif int(o[1], 16) & 0x2:
                        e(f"OUI {o} is locally administered (a random address, not a vendor block)")
            elif k in ("service_uuid", "service_data_uuid"):
                if not isinstance(v, list) or not v:
                    e(f"{k} must be a non-empty list")
                for u in v or []:
                    if not isinstance(u, str) or not (UUID16.match(u) or UUID128.match(u)):
                        e(f"bad UUID {u!r} (16-bit 'fd5a' or full lower-case 128-bit)")
            elif k == "company_id":
                if not isinstance(v, int) or not 0 <= v <= 0xFFFF:
                    e("company_id must be an integer 0x0000-0xFFFF")
            elif k in ("payload_hex", "payload_mask", "wifi_ie"):
                if not isinstance(v, str) or not HEX.match(v):
                    e(f"{k} must be hex bytes")
            elif k in ("name_regex", "ssid_regex", "payload_regex"):
                if not isinstance(v, str):
                    e(f"{k} must be a string"); continue
                for p in regex_problems(v, anchored=k != "payload_regex"):
                    e(f"{k} {p}")
            elif k == "payload_ascii":
                if not isinstance(v, str) or not v.isascii() or len(v) < 4:
                    e("payload_ascii must be ASCII, at least 4 characters")
            elif k == "probe_ie_prefix":
                if not isinstance(v, str) or not re.match(r"^\d+(,\d+)*(,221:[0-9a-f]+)?", v):
                    e("probe_ie_prefix must look like 2,12,127,221:506f9a16")
        if "payload_mask" in m and len(m.get("payload_mask", "")) != len(m.get("payload_hex", "")):
            e("payload_mask must be as long as payload_hex")
        if "payload_hex" in m and "company_id" not in m and "service_data_uuid" not in m:
            e("payload_hex needs company_id (manufacturer data) or service_data_uuid (service data)")
    return errs


def build(doc):
    sigs = []
    for s in doc["signatures"]:
        o = dict(s)
        o.setdefault("alone", True)
        o.setdefault("notes", "")
        o["added"], o["last_verified"] = str(o["added"]), str(o["last_verified"])
        o["notes"] = " ".join(str(o["notes"]).split())
        sigs.append(o)
    return {"version": doc["version"], "updated": str(doc["updated"]), "license": "CC-BY-SA-4.0",
            "signatures": sigs}


def main():
    doc = yaml.safe_load(SRC.read_text())
    errs = validate(doc)
    if errs:
        print("signatures.yaml is invalid:", *errs, sep="\n  ", file=sys.stderr)
        sys.exit(1)
    data = build(doc)
    public = json.dumps(data, indent=2, ensure_ascii=False) + "\n"
    app = json.dumps(data, separators=(",", ":"), ensure_ascii=False) + "\n"
    if "--check" in sys.argv:
        stale = [p for p, t in ((OUT_PUBLIC, public), (OUT_APP, app)) if not p.exists() or p.read_text() != t]
        if stale:
            print("stale:", *map(str, stale), "run scripts/build-signatures.py", file=sys.stderr)
            sys.exit(1)
    else:
        OUT_APP.parent.mkdir(parents=True, exist_ok=True)
        OUT_PUBLIC.write_text(public)
        OUT_APP.write_text(app)
    print(f"signatures: {len(data['signatures'])} valid")


if __name__ == "__main__":
    main()
