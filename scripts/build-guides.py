#!/usr/bin/env python3
"""Validate content/guides/checklists/*.yaml and bundle the guides for the app (PLAN §5.3).

  python3 scripts/build-guides.py           write apps/android/guides/src/main/resources/guides.json
  python3 scripts/build-guides.py --check   fail if it is stale (CI)

Checks: unique item ids, known sections, ratings 0-5, every article and link target exists."""
import json, pathlib, re, sys
import yaml

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "content/guides"
OUT = ROOT / "apps/android/guides/src/main/resources/guides.json"
SECTIONS = ["setup", "habit", "trip", "maintenance"]
ACTIONS = {"tracker_sweep", "camera_sweep", "call_hotline"}


def main():
    errs, layers, ids = [], [], set()
    for f in sorted((SRC / "checklists").glob("*.yaml")):
        d = yaml.safe_load(f.read_text())
        where = f.name
        for k in ("layer", "order", "title", "article", "summary", "items"):
            if k not in d: errs.append(f"{where}: missing {k}")
        art = str(d.get("article", "")).split("#")[0]
        if not (SRC / art).exists(): errs.append(f"{where}: article {art} not found")
        for it in d.get("items", []):
            iid = it.get("id", "")
            if not re.match(r"^[a-z0-9]+(-[a-z0-9]+)*$", iid): errs.append(f"{where}: bad id {iid!r}")
            if iid in ids: errs.append(f"{where}: duplicate id {iid}")
            ids.add(iid)
            if it.get("section") not in SECTIONS: errs.append(f"{where}/{iid}: section must be one of {SECTIONS}")
            if not isinstance(it.get("rating"), int) or not 0 <= it["rating"] <= 5: errs.append(f"{where}/{iid}: rating 0-5")
            if not it.get("text"): errs.append(f"{where}/{iid}: text")
            if "action" in it and it["action"] not in ACTIONS: errs.append(f"{where}/{iid}: unknown action")
            it.setdefault("cost", ""); it.setdefault("legal", "L")
        d.setdefault("scored", True)
        layers.append(d)
    docs = {}
    for p in sorted(SRC.rglob("*.md")):
        rel = p.relative_to(SRC).as_posix()
        if rel == "README.md": continue
        text = p.read_text()
        for m in re.finditer(r"\]\(([^)#\s]+\.md)", text):
            target = (p.parent / m.group(1)).resolve()
            if not target.exists(): errs.append(f"{rel}: link to missing {m.group(1)}")
        docs[rel] = text
    if errs:
        print("guides invalid:", *errs, sep="\n  ", file=sys.stderr); sys.exit(1)
    layers.sort(key=lambda d: d["order"])
    out = json.dumps({"version": 1, "license": "CC-BY-SA-4.0", "layers": layers, "docs": docs}, ensure_ascii=False, separators=(",", ":")) + "\n"
    if "--check" in sys.argv:
        if not OUT.exists() or OUT.read_text() != out:
            print(f"{OUT} is stale: run scripts/build-guides.py", file=sys.stderr); sys.exit(1)
    else:
        OUT.parent.mkdir(parents=True, exist_ok=True); OUT.write_text(out)
    print(f"guides: {len(layers)} checklists, {len(ids)} items, {len(docs)} articles")


if __name__ == "__main__":
    main()
