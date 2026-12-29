#!/usr/bin/env bash
# Ghost Kit's durable watcher (systemd user timer ghost-kit-watch.timer, units next to this script; see HANDOFF.md).
# Checks what can change while the project waits on the owner: the latest run of every workflow on main in the app
# and research repos, open security alerts, open issues and PRs, the site and the latest release, the F-Droid
# date, Blindspot's sighting routing (HANDOFF.md "Waiting on Blindspot") and, once a day, the Play tester count. Writes STATUS.md under ~/.local/state/ghost-kit-watch/ and, when anything differs from the last run, appends
# to watch.log and puts up a desktop notification.
set -uo pipefail
app=0xnullsect0r/ghost-kit research=0xnullsect0r/ghost-kit-research
fdroid_date=2027-06-17
blindspot=0xnullsect0r/blindspot
# The last commits to Blindspot's sighting link and route planner when the routing gap was found.
routing_known="8271b93 0c0eeac"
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

last_commit() { gh api "repos/$blindspot/commits?path=$1&per_page=1" -q '.[0].sha[0:7]' 2>/dev/null || echo "?"; }
blindspot_release=$(gh release view -R "$blindspot" --json tagName -q .tagName 2>/dev/null || echo "?")
routing="$(last_commit apps/android/app/src/main/java/dev/nullsect0r/blindspot/ghostkit/GhostKitLink.kt) $(last_commit apps/android/core/src/main/kotlin/dev/nullsect0r/blindspot/core/avoid/AvoidancePlanner.kt)"

# "<date> <count>"; the last good reading is kept when the browser isn't reachable.
play_url=~/.config/ghost-kit-watch/play-dashboard-url
read -r testers_date testers < <(cat "$state/testers" 2>/dev/null || echo "never ?")
if [[ $testers_date != $(date +%F) && -r $play_url ]] && n=$(timeout 60 node "$(dirname "$0")/play-testers.mjs" "$(cat "$play_url")"); then
  testers=$n testers_date=$(date +%F); echo "$testers_date $testers" > "$state/testers"
fi

summary="site=$site release=$release app:[$app_runs] alerts=$app_alerts $app_open research:[$research_runs] alerts=$research_alerts $research_open blindspot=$blindspot_release routing=[$routing] testers=$testers"
alarm=""
[[ $site != 200 ]] && alarm="site down"
[[ "$app_runs $research_runs" == *=failure* ]] && alarm="${alarm:+$alarm, }a workflow is failing on main"
[[ $app_alerts != 0 || $research_alerts != 0 ]] && alarm="${alarm:+$alarm, }open security alerts"
[[ $routing != "$routing_known" && $routing != *\?* ]] && alarm="${alarm:+$alarm, }Blindspot changed its route code: check for the sighting fix"
[[ $testers =~ ^[0-9]+$ && $testers -ge 12 ]] && alarm="${alarm:+$alarm, }12 testers reached: note the date, production access can be requested 14 days later"
[[ $(date +%F) > $fdroid_date || $(date +%F) == "$fdroid_date" ]] && alarm="${alarm:+$alarm, }F-Droid date reached: open the MR"

cat > "$state/STATUS.md" <<MD
# Ghost Kit watch  $(date -Is)
- site: $site, latest release: $release
- app main: $app_runs; security alerts: $app_alerts; $app_open
- research main: $research_runs; security alerts: $research_alerts; $research_open
- Play closed test: $testers of 12 testers (read $testers_date)
- Blindspot: $blindspot_release; sighting link and planner last changed in $routing (no fix while it is $routing_known)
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
