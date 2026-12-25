#!/usr/bin/env python3
"""Send Ghost Kit's draft closed-test releases on Google Play for review.

Turns the draft named NAME on the phone track and the draft named "NAME (Wear OS)" on the Wear OS track into
full rollouts and commits the edit. With managed publishing off, committing sends the changes to Google for review.
Needs PLAY_SERVICE_ACCOUNT_JSON (the release service account) in the environment.
"""
import json, os, sys

import requests
from google.oauth2 import service_account
from google.auth.transport.requests import Request

PKG = "dev.nullsect0r.ghostkit"
API = f"https://androidpublisher.googleapis.com/androidpublisher/v3/applications/{PKG}"


def main(name: str, tracks: list[str]) -> int:
    creds = service_account.Credentials.from_service_account_info(
        json.loads(os.environ["PLAY_SERVICE_ACCOUNT_JSON"]), scopes=["https://www.googleapis.com/auth/androidpublisher"])
    creds.refresh(Request())
    s = requests.Session()
    s.headers["Authorization"] = f"Bearer {creds.token}"

    edit = s.post(f"{API}/edits").json()["id"]
    changed = 0
    for track in tracks:
        t = s.get(f"{API}/edits/{edit}/tracks/{track}")
        t.raise_for_status()
        body = t.json()
        for r in body.get("releases", []):
            print(f"{track}: {r.get('name')} {r.get('versionCodes')} {r.get('status')}")
            if r.get("name", "").split(" (")[0] != name:
                continue
            if r.get("status") == "draft":  # saved in the console already means completed and waiting to be sent
                r["status"] = "completed"
                r.pop("userFraction", None)
                print(f"  -> completed")
            changed += 1
        # A completed release replaces the older completed one on the track.
        body["releases"] = [r for r in body.get("releases", []) if r.get("status") != "completed" or r.get("name", "").split(" (")[0] == name]
        s.put(f"{API}/edits/{edit}/tracks/{track}", json=body).raise_for_status()
    if not changed:
        print(f"no release named {name} on {tracks}", file=sys.stderr)
        s.delete(f"{API}/edits/{edit}")
        return 1
    c = s.post(f"{API}/edits/{edit}:commit")
    print("commit", c.status_code, c.text[:300])
    return 0 if c.ok else 1


if __name__ == "__main__":
    sys.exit(main(sys.argv[1], sys.argv[2:] or ["alpha", "wear:alpha"]))
