#!/usr/bin/env bash
# Ghost Kit's durable watcher (systemd user timer ghost-kit-watch.timer, units next to this script; see HANDOFF.md).
# Checks what can change while the project waits on the owner: the latest run of every workflow on main in the app
# and research repos, open security alerts, open issues and PRs, the site and the latest release, and the F-Droid
# date. Writes STATUS.md under ~/.local/state/ghost-kit-watch/ and, when anything differs from the last run, appends
# to watch.log and puts up a desktop notification.
set -uo pipefail
app=0xnullsect0r/ghost-kit research=0xnullsect0r/ghost-kit-research
fdroid_date=2027-06-17
state=~/.local/state/ghost-kit-watch; mkdir -p "$state"
code() { curl -s -o /dev/null -m 20 -w '%{http_code}' "$1" || echo 000; }
# Latest conclusion of each workflow that ran on main: "ci=success signature-links=failure ..."
runs() { gh run list -R "$1" --branch main --limit 40 --json workflowName,conclusion,status \
  -q 'group_by(.workflowName) | map(.[0] | "\(.workflowName)=\(.conclusion // .status)") | join(" ")' 2>/dev/null || echo "?"; }
alerts() { gh api "repos/$1/dependabot/alerts?state=open" -q 'length' 2>/dev/null || echo "?"; }
open() { gh "$2" list -R "$1" --state open --json number,title -q '[.[] | "#\(.number) \(.title)"] | join("; ")' 2>/dev/null || echo "?"; }

site=$(code https://ghostkit.aricummings.com/)
release=$(gh release view -R "$app" --json tagName -q .tagName 2>/dev/null || echo "?")
app_runs=$(runs "$app") research_runs=$(runs "$research")
app_alerts=$(alerts "$app") research_alerts=$(alerts "$research")
app_open="issues=[$(open "$app" issue)] prs=[$(open "$app" pr)]"
research_open="issues=[$(open "$research" issue)] prs=[$(open "$research" pr)]"

summary="site=$site release=$release app:[$app_runs] alerts=$app_alerts $app_open research:[$research_runs] alerts=$research_alerts $research_open"
alarm=""
[[ $site != 200 ]] && alarm="site down"
[[ "$app_runs $research_runs" == *=failure* ]] && alarm="${alarm:+$alarm, }a workflow is failing on main"
[[ $app_alerts != 0 || $research_alerts != 0 ]] && alarm="${alarm:+$alarm, }open security alerts"
[[ $(date +%F) > $fdroid_date || $(date +%F) == "$fdroid_date" ]] && alarm="${alarm:+$alarm, }F-Droid date reached: open the MR"

cat > "$state/STATUS.md" <<MD
# Ghost Kit watch  $(date -Is)
- site: $site, latest release: $release
- app main: $app_runs; security alerts: $app_alerts; $app_open
- research main: $research_runs; security alerts: $research_alerts; $research_open
- waiting on the owner: Yukon field test (docs/field-test.md), Play production access (Google, after 12 testers
  for 14 days), F-Droid MR on $fdroid_date (HANDOFF.md)
MD

last=$(cat "$state/last" 2>/dev/null || true)
if [[ $summary != "$last" || -n $alarm ]]; then
  echo "$(date -Is) ${alarm:+ALARM $alarm: }$summary" >> "$state/watch.log"
  printf '%s' "$summary" > "$state/last"
  if [[ -n $last || -n $alarm ]]; then
    notify-send -a "Ghost Kit" "Ghost Kit watch${alarm:+: $alarm}" "$summary" 2>/dev/null || true
  fi
fi
