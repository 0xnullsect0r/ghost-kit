# Ghost Kit guides

The "system of living", shared by the app (bundled, offline) and ghostkit.aricummings.com. Licence: CC BY-SA 4.0
(`../../LICENSE-content`). Legal only; no tampering, jammers or plate covers ([legal.md](legal.md)).

```
living.md          the system: two profiles, setup, daily, sensitive trips, if you're tracked, maintenance
ratings.md         every measure rated 0-5 against mass collection, with cost and legality
legal.md           the legal lines (US federal and California)
threat-model.md    what Ghost Kit protects against, and what it can't
layers/<layer>.md  the sourced research behind each layer (phone, vehicle, face, money, home) and detection
checklists/*.yaml  one checklist per layer: setup / habit / trip / maintenance items with rating, cost, legality
```

Each layer's **ghost score** is the rating-weighted share of its items you've done: an item rated 5 counts five
times as much as one rated 1. The overall score is the same over all five layers. `scripts/build-guides.py`
validates the checklists and bundles everything for the app.
