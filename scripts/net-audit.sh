#!/usr/bin/env bash
# The runtime privacy check (PLAN §10 Privacy, §11 "Zero telemetry verified; DB encrypted; wipe works").
# Installs the debug github build, exercises it (launch + updater check, injected detections of every kind, a map-pack
# download, the signature-update job), records every connection the app's uid opens and every name in the emulator's
# traffic capture, and compares them with scripts/network-allowlist.txt. Then checks the database file is encrypted
# and that "Wipe everything" leaves none of the old files behind.
#
#   scripts/net-audit.sh                       # boots a headless emulator (AVD "ghostkit", GMS-free), audits, shuts it down
#   scripts/net-audit.sh --avd NAME            # another AVD (prefer a GMS-free "default" image: less system noise)
#   scripts/net-audit.sh --serial SERIAL       # an attached phone or running emulator: app connections by IP only
#                                              # (no capture, so names come from reverse DNS), e.g. for Ari's field phone
# Options: --apk PATH (default: the github debug APK, built if missing), --pack REGION (default district-of-columbia;
# "none" to skip), --seconds N (traffic window after exercising, default 60), --no-wipe, --out DIR.
# Exit 1 if the app contacted anything but an allowed fetch host, the DB looks like plain SQLite, or the wipe left files.
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/.." && pwd)
SDK=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}
ADB="$SDK/platform-tools/adb"
EMU="$SDK/emulator/emulator"
PKG=dev.nullsect0r.ghostkit
AVD=ghostkit SERIAL="" APK="" PACK=district-of-columbia SECONDS_WAIT=60 WIPE=1
OUT=$(mktemp -d /tmp/ghostkit-net-audit.XXXXXX)
while [ $# -gt 0 ]; do
  case "$1" in
    --avd) AVD=$2; shift ;;
    --serial) SERIAL=$2; shift ;;
    --apk) APK=$2; shift ;;
    --pack) PACK=$2; shift ;;
    --seconds) SECONDS_WAIT=$2; shift ;;
    --no-wipe) WIPE=0 ;;
    --out) OUT=$2; mkdir -p "$OUT"; shift ;;
    -h|--help) sed -n '2,16p' "$0"; exit 0 ;;
    *) echo "unknown option $1"; exit 2 ;;
  esac
  shift
done

APK=${APK:-$ROOT/apps/android/app/build/outputs/apk/github/debug/app-github-debug.apk}
if [ ! -f "$APK" ]; then
  echo "== building the github debug APK"
  (cd "$ROOT/apps/android" && ./gradlew --max-workers=2 -Dorg.gradle.jvmargs=-Xmx1536m --console=plain :app:assembleGithubDebug)
fi

EMU_PID=""
POLL_PID=""
cleanup() {
  [ -n "$POLL_PID" ] && kill "$POLL_PID" 2>/dev/null || true
  if [ -n "$EMU_PID" ]; then
    "$ADB" -s "$SERIAL" emu kill >/dev/null 2>&1 || true
    for _ in $(seq 30); do kill -0 "$EMU_PID" 2>/dev/null || break; sleep 1; done
    kill "$EMU_PID" 2>/dev/null || true
  fi
}
trap cleanup EXIT

PCAP=""
if [ -z "$SERIAL" ]; then
  # A free even console port, so other emulators on this machine are left alone.
  port=5600
  while "$ADB" devices | grep -q "emulator-$port\b"; do port=$((port + 2)); done
  SERIAL=emulator-$port
  PCAP="$OUT/traffic.pcap"
  echo "== booting $AVD headless on $SERIAL (capture: $PCAP)"
  # -read-only: a throwaway overlay, so the AVD itself is untouched and can be running elsewhere.
  "$EMU" -avd "$AVD" -port "$port" -no-window -no-audio -no-boot-anim -no-snapshot -read-only -memory 2048 \
    -tcpdump "$PCAP" >"$OUT/emulator.log" 2>&1 &
  EMU_PID=$!
  "$ADB" -s "$SERIAL" wait-for-device
  for _ in $(seq 180); do
    [ "$("$ADB" -s "$SERIAL" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && break; sleep 2
  done
  sleep 10
fi
A() { "$ADB" -s "$SERIAL" "$@"; }

echo "== installing $(basename "$APK")"
A uninstall "$PKG" >/dev/null 2>&1 || true
A install -r -g "$APK" >/dev/null
UID_APP=$(A shell pm list packages -U "$PKG" | tr -d '\r' | grep -o "uid:[0-9]*" | head -1 | cut -d: -f2)
echo "   uid $UID_APP"

# Poll the socket tables twice a second for the whole run (connections are attributed to the app by uid).
A shell 'while true; do cat /proc/net/tcp /proc/net/tcp6 /proc/net/udp /proc/net/udp6; sleep 0.5; done' >"$OUT/sockets.txt" 2>/dev/null &
POLL_PID=$!

tap_text() { # tap the first node whose text is $1, ignoring case (buttons render upper case); returns 1 if not on screen
  A shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || return 1
  A shell cat /sdcard/ui.xml | tr -d '\r' | python3 -c '
import re,sys
x=sys.stdin.read(); t=sys.argv[1]
for m in re.finditer(r"<node [^>]*>", x):
  n=m.group(0)
  if re.search(r"(text|content-desc)=\"%s\"" % re.escape(t), n, re.I):
      a,b,c,d=map(int,re.search(r"bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"",n).groups()); print((a+c)//2,(b+d)//2); sys.exit(0)
sys.exit(1)' "$1" >"$OUT/xy" || return 1
  A shell input tap $(cat "$OUT/xy")
}

echo "== exercising the app"
A shell am start -W -n "$PKG/.MainActivity" >/dev/null
sleep 5
# First run: get past onboarding (permissions were granted at install, so "Allow scanning" just starts the scan).
# The button sits below the fold on a phone-sized screen, so scroll until it shows.
for _ in $(seq 8); do
  tap_text "Allow scanning" && break
  A shell input swipe 540 1800 540 600 300; sleep 1
done
sleep 5
A shell input keyevent KEYCODE_BACK >/dev/null 2>&1 || true  # a leftover system dialog, if any
A shell am start -n "$PKG/.MainActivity" >/dev/null; sleep 3
for k in airtag drone bodycam flock unknown personal; do
  A shell am broadcast -n "$PKG/.DebugInject" --es kind "$k" >/dev/null; sleep 2
done
if [ "$PACK" != none ]; then
  echo "   map pack: $PACK"
  A shell am broadcast -n "$PKG/.DebugInject" --es pack "$PACK" >/dev/null
fi
sleep 5
# Force-run every job the app has scheduled (WorkManager: the signature update, retention, the pack download).
for id in $(A shell dumpsys jobscheduler "$PKG" 2>/dev/null | tr -d '\r' | grep -oE "JOB #u0a[0-9]+/[0-9]+" | cut -d/ -f2 | sort -u); do
  A shell cmd jobscheduler run -f "$PKG" "$id" >/dev/null 2>&1 || true
done
echo "   waiting ${SECONDS_WAIT}s for traffic"
sleep "$SECONDS_WAIT"

status=0
echo "== privacy checks"
db_head=$(A shell run-as "$PKG" head -c 16 databases/ghostkit.db 2>/dev/null | head -c 15 || true)
if [ -z "$db_head" ]; then
  echo "   FAIL no database at databases/ghostkit.db"; status=1
elif [ "$db_head" = "SQLite format 3" ]; then
  echo "   FAIL databases/ghostkit.db is plain SQLite"; status=1
else
  echo "   ok   databases/ghostkit.db is not plain SQLite (encrypted: first bytes $(A shell run-as "$PKG" head -c 8 databases/ghostkit.db | od -An -tx1 | tr -d ' \n'))"
fi

listing() { A shell run-as "$PKG" sh -c "'find . -type f ! -path \"./code_cache/*\" ! -path \"./lib/*\" -exec sha256sum {} +'" 2>/dev/null | tr -d '\r' | sort -k2; }
if [ "$WIPE" = 1 ]; then
  listing >"$OUT/before-wipe.txt"
  # Drive Settings -> "Wipe everything" -> "Wipe" through the UI, as a user would.
  A shell am start -n "$PKG/.MainActivity" >/dev/null; sleep 3
  wiped=0
  if tap_text Settings; then
    sleep 2
    for _ in $(seq 25); do
      if tap_text "Wipe everything"; then sleep 2; tap_text Wipe && wiped=1; break; fi
      A shell input swipe 540 1800 540 600 300; sleep 1
    done
  fi
  if [ "$wiped" = 1 ]; then
    sleep 6
    listing >"$OUT/after-wipe.txt"
    # Empty files (sha256 e3b0c442…, e.g. WorkManager's lock file) hold no data, so they don't count.
    survivors=$(awk 'NR==FNR{after[$1" "$2]=1; next} (($1" "$2) in after) && $1 !~ /^e3b0c442/ {print $2}' "$OUT/after-wipe.txt" "$OUT/before-wipe.txt" \
      | grep -vE '^\./(shared_prefs/WebViewChromiumPrefs|files/profileinstaller)' || true)
    if [ -n "$survivors" ]; then
      echo "   FAIL these files are unchanged after the wipe:"; echo "$survivors" | sed 's/^/        /'; status=1
    else
      echo "   ok   wipe: none of the $(wc -l <"$OUT/before-wipe.txt") files from before survived unchanged (the restarted app made $(wc -l <"$OUT/after-wipe.txt") fresh ones)"
    fi
  else
    A shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 && A shell cat /sdcard/ui.xml >"$OUT/wipe-skip-ui.xml" 2>/dev/null
    echo "   SKIP wipe: couldn't reach Settings -> Wipe everything on screen (screen at that point: $OUT/wipe-skip-ui.xml)"
  fi
fi

kill "$POLL_PID" 2>/dev/null || true; POLL_PID=""
if [ -n "$EMU_PID" ]; then
  A emu kill >/dev/null 2>&1 || true
  for _ in $(seq 30); do kill -0 "$EMU_PID" 2>/dev/null || break; sleep 1; done
  EMU_PID=""
fi

echo "== network"
python3 "$ROOT/scripts/net_audit_report.py" --uid "$UID_APP" --sockets "$OUT/sockets.txt" ${PCAP:+--pcap "$PCAP"} || status=1
echo "(raw files in $OUT)"
exit $status
