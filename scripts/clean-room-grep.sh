#!/usr/bin/env bash
# Clean-room token check (PLAN §10), run by the maintainer before each release: greps the whole tree and
# history for the distinctive tokens on the local "do not use" list. The list itself names the original app,
# so it is kept outside git: re/DO-NOT-USE.txt (one fixed string per line, # for comments).
set -euo pipefail
list=${1:-re/DO-NOT-USE.txt}
[ -f "$list" ] || { echo "no list at $list (it is local only; see PLAN §10)"; exit 2; }
status=0
while IFS= read -r tok; do
  [[ -z "$tok" || "$tok" == \#* ]] && continue
  if git grep -n -i -F -e "$tok" -- . ':!re' >/dev/null 2>&1; then
    echo "FOUND in tree: (token on line of $list)"; git grep -n -i -F -l -e "$tok" -- . ':!re'; status=1
  fi
  if [ -n "$(git log --all -i -S"$tok" --format=%h -- . ':!re' 2>/dev/null)" ] || git log --all -i --grep="$tok" --format=%h | grep -q .; then
    echo "FOUND in history"; status=1
  fi
done < "$list"
[ $status -eq 0 ] && echo "clean-room token check: ok"
exit $status
