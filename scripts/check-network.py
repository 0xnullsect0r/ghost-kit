#!/usr/bin/env python3
"""The zero-telemetry guard (PLAN §7, §10 Privacy, §11): every network endpoint Ghost Kit can reach is on
scripts/network-allowlist.txt, and every host the app fetches from is named in PRIVACY.md.

  python3 scripts/check-network.py                      # source only (no build needed)
  python3 scripts/check-network.py ARTIFACT.apk|.aab... # source plus the built APKs / bundles

Source: URL literals in the app, wear, module and engine sources and build files (tests excluded), and which files
use a network API at all. Artifacts: URL strings in every dex, manifest, resource table, asset and native library
of the release builds (so libraries that would phone home show up), plus known analytics / crash-reporting /
ads SDK packages in the dex. Fails on anything not on the allow-list. Run from the repo root.
"""
import fnmatch
import re
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ALLOW = ROOT / "scripts" / "network-allowlist.txt"
PRIVACY = ROOT / "PRIVACY.md"
ANDROID = ROOT / "apps" / "android"
MODULES = ["app", "core", "scan", "data", "guides", "wear", "sources-radar", "sources-esp32", "engine/apps/android/engine"]
SRC_EXT = {".kt", ".java", ".xml", ".kts", ".json", ".properties", ".pro", ".txt"}

URL_RE = re.compile(rb"\b(?:https?|wss?|ftp)://([A-Za-z0-9.-]+)")
# Anything that opens a connection. A new file using one of these must be added to the allow-list on purpose.
NET_API_RE = re.compile(r"\bokhttp3\.|\bjava\.net\.(?:URL\b|HttpURLConnection|Socket|DatagramSocket|ServerSocket)|"
                        r"HttpsURLConnection|android\.webkit\.WebView|android\.app\.DownloadManager|\bio\.ktor\.|"
                        r"\bretrofit2\.|\bcom\.android\.volley\.|\bopenConnection\(|\bopenStream\(|\bjavax\.net\.")
# Analytics, crash reporting, ads, attribution and remote-config SDKs: none may be in any build.
SDK_RE = re.compile(rb"L(com/google/firebase|com/google/android/gms/(?:analytics|measurement|ads|tagmanager|clearcut|"
                    rb"phenotype)|com/google/android/datatransport|com/google/android/play/core/analytics|com/crashlytics|"
                    rb"io/fabric|io/sentry|com/bugsnag|com/facebook|com/amplitude|com/mixpanel|com/appsflyer|com/adjust/sdk|"
                    rb"com/segment|com/flurry|com/microsoft/appcenter|io/branch|com/onesignal|com/datadog|com/newrelic|"
                    rb"ly/count|org/acra|com/instabug|com/posthog|io/embrace|com/uxcam|com/heapanalytics|com/yandex/metrica|"
                    rb"com/umeng|com/huawei/hms/analytics|com/applovin|com/unity3d/ads|com/smartlook|com/launchdarkly|"
                    rb"io/opentelemetry|com/mapbox/android/telemetry|org/maplibre/android/telemetry|com/google/android/gms/common/stats)/")


def load_allow():
    allow = {}
    for raw in ALLOW.read_text().splitlines():
        line = raw.strip()
        if not line or line.startswith("#"):
            continue
        parts = line.split(None, 2)
        allow.setdefault(parts[0], []).append(parts[1])
    return allow


def matches(host, patterns):
    return any(fnmatch.fnmatchcase(host, p) for p in patterns)


def hosts_in(data):
    out = set()
    for blob in (data, data.decode("utf-16-le", "ignore").encode("ascii", "ignore"),
                 data[1:].decode("utf-16-le", "ignore").encode("ascii", "ignore")):
        for m in URL_RE.finditer(blob):
            h = m.group(1).decode().strip(".-").lower()
            if "." in h or h == "localhost":
                out.add(h)
    return out


def source_files():
    for mod in MODULES:
        base = ANDROID / mod
        if not base.is_dir():
            continue
        for f in base.glob("*.kts"):
            yield f
        for f in (base / "src").rglob("*") if (base / "src").is_dir() else []:
            rel = f.relative_to(base / "src").parts
            if f.is_file() and f.suffix in SRC_EXT and not rel[0].lower().startswith(("test", "androidtest")):
                yield f


def main(artifacts):
    allow = load_allow()
    fetch, link, ns = allow.get("fetch", []), allow.get("link", []), allow.get("ns", [])
    inert = allow.get("inert", [])
    citations, io = set(allow.get("citations", [])), set(allow.get("io", []))
    problems, seen = [], set()

    # Every fetch host is documented in PRIVACY.md.
    privacy = PRIVACY.read_text()
    for h in fetch:
        if h not in privacy:
            problems.append(f"{h} is a fetch host but PRIVACY.md doesn't name it")

    # Source: URL literals and network-API users.
    for f in source_files():
        rel = f.relative_to(ROOT).as_posix()
        text = f.read_bytes()
        if f.name not in citations:
            for h in hosts_in(text):
                seen.add(h)
                if not matches(h, fetch + link + ns):
                    problems.append(f"{rel}: {h} is not an allowed fetch/link host")
        # MapLibre resolves these schemes to api.mapbox.com / api.maptiler.com; Ghost Kit's styles are offline only.
        if f.suffix in {".kt", ".java", ".json", ".xml"} and re.search(rb"\b(?:mapbox|maptiler)://", text):
            problems.append(f"{rel}: uses a mapbox:// or maptiler:// URL (MapLibre would fetch it online)")
        if f.suffix in {".kt", ".java"} and NET_API_RE.search(text.decode("utf-8", "ignore")) and rel not in io:
            problems.append(f"{rel}: uses a network API but isn't an allowed io file")
    for p in io:
        if not (ROOT / p).is_file():
            problems.append(f"allow-list io file {p} doesn't exist")

    # Artifacts: every string in every entry, and known telemetry SDKs.
    for a in artifacts:
        path = Path(a)
        if not path.is_file():
            problems.append(f"{a}: no such file (was the build skipped?)")
            continue
        found = {}
        with zipfile.ZipFile(path) as z:
            for info in z.infolist():
                name = info.filename
                # BUNDLE-METADATA is build information for Play (dependency list), never installed on a device.
                if (name.endswith("/") or Path(name).name in citations or name.startswith("BUNDLE-METADATA/")
                        or name.startswith("META-INF/") and name.endswith((".SF", ".RSA", ".EC", ".MF"))):
                    continue
                data = z.read(info)
                if name.endswith(".dex"):
                    for m in sorted(set(SDK_RE.findall(data))):
                        problems.append(f"{path.name}: {name} contains the telemetry/ads SDK package {m.decode()}")
                for h in hosts_in(data):
                    found.setdefault(h, set()).add(name)
        for h, where in sorted(found.items()):
            seen.add(h)
            if not matches(h, fetch + link + ns + inert):
                problems.append(f"{path.name}: {h} not on the allow-list (in {', '.join(sorted(where)[:3])})")
        print(f"scanned {path.name}: {len(found)} hosts")

    unused = [h for h in fetch + link + ns + inert if not any(fnmatch.fnmatchcase(s, h) for s in seen)]
    if unused and artifacts:
        print("note: allow-listed but not found (fine for planned features like OSM): " + ", ".join(sorted(set(unused))))
    if problems:
        print("network guard: FAIL")
        for p in problems:
            print("  " + p)
        print("Allowed endpoints live in scripts/network-allowlist.txt; a new fetch host also needs a line in PRIVACY.md.")
        return 1
    print("network guard: ok")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
