#!/usr/bin/env python3
"""Check that every signature's source still answers, and that registry claims still hold (docs/spec/signatures.md).

  python3 scripts/check-signature-links.py            fetch every source URL once (and URLs quoted in notes)
  python3 scripts/check-signature-links.py --claims   also check OUIs against the IEEE registry and service UUIDs /
                                                      company IDs against the Bluetooth SIG assigned numbers

Needs the network, so it is not part of normal CI; .github/workflows/signature-links.yml runs it weekly. Polite:
one request at a time, at least 2 s apart per host, User-Agent GhostKit-linkcheck. Exits 1 if any link is dead
(4xx/5xx after a retry, or unreachable) or a claim no longer matches its registry. Redirects are reported, not
fatal. Needs PyYAML."""
import pathlib
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

import yaml

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "signatures/signatures.yaml"
UA = "GhostKit-linkcheck (+https://github.com/0xnullsect0r/ghost-kit)"
GAP = 2.0  # seconds between requests to the same host
TIMEOUT = 30
IEEE_OUI = "https://standards-oui.ieee.org/oui/oui.txt"
SIG = "https://bitbucket.org/bluetooth-SIG/public/raw/main/assigned_numbers/"
SIG_PAGE = "https://www.bluetooth.com/specifications/assigned-numbers/"

_last = {}


def fetch(url, want_body=False):
    """(status, final_url, body or None). status 0 = unreachable. GET with a retry; some hosts refuse HEAD."""
    host = urllib.parse.urlsplit(url).netloc
    for attempt in range(2):
        wait = _last.get(host, 0) + GAP - time.monotonic()
        if wait > 0:
            time.sleep(wait)
        _last[host] = time.monotonic()
        req = urllib.request.Request(url, headers={"User-Agent": UA, "Accept": "*/*"})
        try:
            with urllib.request.urlopen(req, timeout=TIMEOUT) as r:
                body = r.read() if want_body else r.read(1)
                return r.status, r.geturl(), (body.decode("utf-8", "replace") if want_body else None)
        except urllib.error.HTTPError as e:
            status, final = e.code, url
            if status not in (429, 500, 502, 503, 504):
                return status, final, None
        except (urllib.error.URLError, TimeoutError, OSError):
            status, final = 0, url
        time.sleep(10 * (attempt + 1))
    return status, final, None


def urls_of(sig):
    out = []
    for key in ("source", "sources"):
        v = sig.get(key)
        out += v if isinstance(v, list) else [v] if v else []
    out += re.findall(r"https://[^\s)>\]]+", str(sig.get("notes", "")))
    return [u.rstrip(".,;") for u in out]


def check_links(sigs):
    by_url = {}
    for s in sigs:
        for u in urls_of(s):
            by_url.setdefault(u, []).append(s["id"])
    bad = 0
    for url, ids in sorted(by_url.items()):
        status, final, _ = fetch(url.split("#")[0])
        if status == 0 or status >= 400:
            bad += 1
            print(f"DEAD  {status or 'unreachable'}  {url}  ({', '.join(ids)})")
        elif final.rstrip("/") != url.split("#")[0].rstrip("/"):
            print(f"MOVED {status}  {url} -> {final}")
        else:
            print(f"ok    {status}  {url}")
    return bad


def check_claims(sigs):
    bad = 0
    oui_users = [s for s in sigs if s.get("source") == IEEE_OUI]
    if oui_users:
        status, _, text = fetch(IEEE_OUI, want_body=True)
        if not text:
            print(f"CLAIM could not download the IEEE registry ({status})")
            return 1
        reg = {m[0].replace("-", ":"): m[1].strip()
               for m in re.findall(r"^([0-9A-F]{2}-[0-9A-F]{2}-[0-9A-F]{2})\s+\(hex\)\s+(.+)$", text, re.M)}
        for s in oui_users:
            for o in s["match"].get("oui", []):
                if o[:8] not in reg:
                    bad += 1
                    print(f"CLAIM {s['id']}: {o} is not in the IEEE MA-L registry")
                else:
                    print(f"ok    {s['id']}: {o} = {reg[o[:8]]}")
    sig_users = [s for s in sigs if s.get("source") == SIG_PAGE]
    if sig_users:
        tables = {}
        for name, path in (("member", "uuids/member_uuids.yaml"), ("sdo", "uuids/sdo_uuids.yaml"),
                           ("service", "uuids/service_uuids.yaml"),
                           ("company", "company_identifiers/company_identifiers.yaml")):
            status, _, text = fetch(SIG + path, want_body=True)
            if not text:
                print(f"CLAIM could not download Bluetooth SIG {path} ({status})")
                return bad + 1
            doc = yaml.safe_load(text)
            rows = doc.get("uuids") or doc.get("company_identifiers") or []
            tables[name] = {int(r.get("uuid", r.get("value"))): r["name"] for r in rows}
        uuids = {**tables["service"], **tables["sdo"], **tables["member"]}
        for s in sig_users:
            m = s["match"]
            for u in m.get("service_uuid", []) + m.get("service_data_uuid", []):
                if len(u) == 4:
                    name = uuids.get(int(u, 16))
                    bad += name is None
                    print(f"{'ok   ' if name else 'CLAIM'} {s['id']}: UUID 0x{u.upper()} = {name or 'NOT ASSIGNED'}")
            if "company_id" in m:
                name = tables["company"].get(m["company_id"])
                bad += name is None
                print(f"{'ok   ' if name else 'CLAIM'} {s['id']}: company 0x{m['company_id']:04X} = "
                      f"{name or 'NOT ASSIGNED'}")
    return bad


def main():
    sigs = yaml.safe_load(SRC.read_text())["signatures"]
    bad = check_links(sigs)
    if "--claims" in sys.argv:
        bad += check_claims(sigs)
    print(f"{bad} problem(s)" if bad else "all sources answer")
    sys.exit(1 if bad else 0)


if __name__ == "__main__":
    main()
