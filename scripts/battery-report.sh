#!/usr/bin/env bash
# Ghost Kit battery measurement over adb (PLAN §10 Battery, §11 "Walk <= ~4%/h").
#
#   scripts/battery-report.sh start  [--mode walk|drive|low_power]   reset batterystats, note the level; then unplug
#   scripts/battery-report.sh finish [--label TEXT]                  after the run: dump, save, report
#   scripts/battery-report.sh run MINUTES [--mode M] [--label TEXT]  start, wait, finish (wireless adb or --fake-unplug)
#   scripts/battery-report.sh analyse FILE [--mode M]                a saved batterystats .txt or a bugreport .zip
#   scripts/battery-report.sh snapshot [--mode M]                    report on what batterystats has now, no reset
#
# Options: -s SERIAL (or $ANDROID_SERIAL), -o OUTDIR (default ./battery-runs), --fake-unplug (batterystats counts
# while the USB cable stays in: power estimates are right, the % drop is not), --full-history (record every
# wakelock in the history; costs a little battery).
#
# Batterystats only counts time on battery, and a USB cable charges the phone. So either: `start` at the desk,
# unplug, do the run (walk / drive) for about an hour, plug back in, `finish`; or connect with wireless debugging
# and use `run`. Nothing on the phone is changed except the battery statistics, which `start` resets.
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
pkg=${GK_PACKAGE:-dev.nullsect0r.ghostkit}
outdir=${GK_BATTERY_DIR:-./battery-runs}
mode=""
label=""
fake=0
fullhist=0
serial=${ANDROID_SERIAL:-}

die() { echo "battery-report: $*" >&2; exit 2; }
usage() { sed -n '2,17p' "$0" | sed 's/^# \{0,1\}//'; exit "${1:-0}"; }

cmd=${1:-}; [ -n "$cmd" ] || usage 2; shift
arg=""
case "$cmd" in run|analyse|analyze) arg=${1:-}; [ -n "$arg" ] || usage 2; shift ;; -h|--help|help) usage 0 ;; esac
while [ $# -gt 0 ]; do
  case "$1" in
    -s) serial=$2; shift 2 ;;
    -o) outdir=$2; shift 2 ;;
    --mode) mode=$2; shift 2 ;;
    --label) label=$2; shift 2 ;;
    --fake-unplug) fake=1; shift ;;
    --full-history) fullhist=1; shift ;;
    -h|--help) usage 0 ;;
    *) die "unknown option $1" ;;
  esac
done
case "$mode" in ""|walk|drive|low_power|always_on) ;; *) die "--mode is walk, drive, low_power or always_on" ;; esac

py() { python3 "$here/battery-report.py" --package "$pkg" "$@"; }

if [ "$cmd" = analyse ] || [ "$cmd" = analyze ]; then
  [ -f "$arg" ] || die "no such file: $arg"
  py "$arg" ${mode:+--mode "$mode"} ${label:+--label "$label"}
  exit $?
fi

# ---- adb ---------------------------------------------------------------------------------------------------------
ADB=${ADB:-$(command -v adb || true)}
[ -n "$ADB" ] || { [ -x "$HOME/Android/Sdk/platform-tools/adb" ] && ADB="$HOME/Android/Sdk/platform-tools/adb"; } || true
[ -n "$ADB" ] || die "adb not found (install platform-tools or set ADB=/path/to/adb)"
if [ -z "$serial" ]; then
  mapfile -t devs < <("$ADB" devices | awk 'NR>1 && $2=="device" {print $1}')
  [ ${#devs[@]} -gt 0 ] || die "no phone connected (adb devices is empty; is USB debugging on and authorised?)"
  [ ${#devs[@]} -eq 1 ] || die "several devices connected (${devs[*]}): pick one with -s SERIAL"
  serial=${devs[0]}
fi
adb() { "$ADB" -s "$serial" "$@"; }
ashell() { adb shell "$@" | tr -d '\r'; }

adb get-state >/dev/null 2>&1 || die "$serial is not reachable"
ashell pm path "$pkg" | grep -q '^package:' || die "$pkg is not installed on $serial"

safe_serial=$(printf '%s' "$serial" | tr -c 'A-Za-z0-9._-' '_')
mkdir -p "$outdir"
state="$outdir/.start-$safe_serial"

level() { ashell dumpsys battery | awk -F': ' '/^ *level:/ {print $2; exit}'; }
plugged() { ashell dumpsys battery | grep -Eq '^ *(AC|USB|Wireless|Dock) powered: true'; }
wireless() { case "$serial" in *:*|*._adb-tls-connect._tcp*) return 0 ;; *) return 1 ;; esac; }

do_start() {
  local lvl; lvl=$(level)
  [ -n "$lvl" ] || die "could not read the battery level"
  if [ "$lvl" -lt 30 ]; then echo "warning: battery at $lvl%; charge to 80%+ first so low-battery saver doesn't kick in" >&2; fi
  ashell pidof "$pkg" >/dev/null || echo "warning: Ghost Kit isn't running; open it and check scanning is on" >&2
  ashell dumpsys batterystats --reset >/dev/null
  [ "$fullhist" = 1 ] && ashell dumpsys batterystats --enable full-wake-history >/dev/null
  [ "$fake" = 1 ] && ashell dumpsys battery unplug >/dev/null
  printf 'serial=%s\nstart_epoch=%s\nstart_level=%s\nmode=%s\nfake=%s\nfullhist=%s\n' \
    "$serial" "$(date +%s)" "$lvl" "$mode" "$fake" "$fullhist" > "$state"
  echo "Reset battery stats on $serial at $lvl% ($(date '+%H:%M'))${mode:+, mode $mode}."
}

do_finish() {
  [ -f "$state" ] || die "no 'start' recorded for $serial in $outdir (run 'start' first, or use 'snapshot')"
  # shellcheck disable=SC1090
  . "$state"
  local now end_level minutes stamp base
  now=$(date +%s)
  end_level=$(level)
  minutes=$(( (now - start_epoch) / 60 ))
  [ "$fake" = 1 ] && ashell dumpsys battery reset >/dev/null
  stamp=$(date -d "@$start_epoch" '+%Y%m%d-%H%M' 2>/dev/null || date '+%Y%m%d-%H%M')
  base="$outdir/$stamp-${mode:-run}"
  ashell dumpsys batterystats --charged "$pkg" > "$base-batterystats.txt"
  ashell dumpsys battery > "$base-battery.txt"
  { ashell dumpsys alarm | grep -A3 -i "$pkg" || true; } > "$base-alarms.txt"
  { ashell dumpsys jobscheduler "$pkg" || true; } > "$base-jobs.txt"
  [ "$fullhist" = 1 ] && ashell dumpsys batterystats --disable full-wake-history >/dev/null
  local lv=()
  # With a fake unplug the phone kept charging, so the level says nothing.
  if [ "$fake" != 1 ] && [ "$minutes" -gt 0 ]; then lv=(--minutes "$minutes" --start-level "$start_level" --end-level "$end_level"); fi
  set +e
  py "$base-batterystats.txt" ${mode:+--mode "$mode"} --label "${label:-${mode:-run}, $minutes min}" "${lv[@]}" | tee "$base-report.txt"
  local rc=${PIPESTATUS[0]}
  set -e
  rm -f "$state"
  echo
  echo "Saved: $base-{report,batterystats,battery,alarms,jobs}.txt"
  return "$rc"
}

case "$cmd" in
  start)
    do_start
    if [ "$fake" = 1 ] || wireless; then
      echo "Do the run, then: scripts/battery-report.sh finish -s $serial"
    else
      echo "Now unplug the USB cable (batterystats doesn't count while charging), do the run for about 60 min,"
      echo "plug back in and run: scripts/battery-report.sh finish -s $serial"
    fi
    ;;
  finish)
    do_finish
    ;;
  run)
    [[ "$arg" =~ ^[0-9]+$ ]] && [ "$arg" -gt 0 ] || die "run needs whole minutes, e.g. run 60"
    do_start
    if [ "$fake" = 1 ] || wireless; then
      echo "Waiting $arg min. Leave the phone alone (screen off) unless the test says otherwise. Ctrl-C to stop; 'finish' still works."
      for ((i = arg; i > 0; i--)); do printf '\r  %3d min left ' "$i"; sleep 60; done; printf '\r%20s\r' ''
    else
      echo "Unplug the USB cable now. After $arg min, plug it back in; this waits for the phone."
      sleep 20
      for ((i = 0; i < 60; i++)); do plugged || break; sleep 5; done
      plugged && die "still charging after 5 min; unplug, or use --fake-unplug / wireless debugging"
      echo "  unplugged at $(date '+%H:%M'); plug back in after $arg min"
      sleep $((arg * 60))
      "$ADB" -s "$serial" wait-for-device
    fi
    do_finish
    ;;
  snapshot)
    stamp=$(date '+%Y%m%d-%H%M')
    f="$outdir/$stamp-snapshot-batterystats.txt"
    ashell dumpsys batterystats --charged "$pkg" > "$f"
    py "$f" ${mode:+--mode "$mode"} ${label:+--label "$label"} | tee "${f%-batterystats.txt}-report.txt"
    ;;
  *) usage 2 ;;
esac
