#!/usr/bin/env bash
# Clean-room path guard (PLAN §2, §9 M0), run by CI on every push: fails if any app package, DEX, bundle
# or anything under re/ is tracked, now or anywhere in history.
set -euo pipefail
pat='(\.(apk|apks|xapk|aab|dex)$|^re/)'
now=$(git ls-files | grep -E "$pat" || true)
ever=$(git log --all --name-only --format= | sort -u | grep -E "$pat" || true)
if [ -n "$now$ever" ]; then
  echo "FAIL: forbidden paths tracked (clean-room rule, CONTRIBUTING.md):"
  printf '%s\n' $now $ever | sort -u
  exit 1
fi
echo "clean-room path guard: ok"
