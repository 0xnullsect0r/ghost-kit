#!/usr/bin/env bash
# The style guard (PLAN §9 M0): no colour, font family or radius defined in app code outside ui/theme
# (and the generated Tokens.kt); the tokens match the vendored brand. Run from the repo root.
set -euo pipefail
bad=""
for src in apps/android/*/src/main/java apps/android/*/src/main/kotlin; do
  [ -d "$src" ] || continue
  hits=$(grep -rnE 'Color\(0x|Color\.(Red|Blue|Green|Black|White|Gray|Yellow|Cyan|Magenta)\b|"#[0-9A-Fa-f]{6}"|FontFamily\(|RoundedCornerShape\([1-9]|CircleShape|shadow\(' "$src" \
    --include='*.kt' | grep -v "/ui/theme/" || true)
  [ -n "$hits" ] && bad="$bad$hits"$'\n'
done
if [ -n "${bad//$'\n'/}" ]; then
  echo "Colour/font/radius defined outside ui/theme:"; echo "$bad"; exit 1
fi
python3 scripts/gen-tokens.py --check
echo "style guard: ok"
