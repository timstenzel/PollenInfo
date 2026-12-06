#!/usr/bin/env bash
# PostToolUse hook for Edit/Write: runs the CLAUDE.md greps on the one file just changed and reports
# findings back to Claude (exit 2). Never blocks a file from being written; it only flags.
set -uo pipefail

file="$(jq -r '.tool_input.file_path // empty')"
[[ -z "$file" || ! -f "$file" ]] && exit 0
rel="${file#"${CLAUDE_PROJECT_DIR:-$PWD}/"}"

problems=""
add() { problems+="$1"$'\n'; }

case "$rel" in
  composeApp/src/commonMain/*.kt | composeApp/src/androidMain/*.kt | composeApp/src/iosMain/*.kt)
    if [[ "$rel" != */feature/example/* && "$rel" != */SwissLakes.kt ]]; then
      # "No hard-coded text": skip comments, exception messages and log lines (the allowed hits).
      hits="$(grep -nE '"[A-Z][a-z]+( [a-z]+)+' "$file" \
        | grep -vE '^[0-9]+:\s*(\*|//|/\*)' \
        | grep -vE 'Exception\(|error\(|Log\.[a-z]\(|requireNotNull|throw ' || true)"
      [[ -n "$hits" ]] && add "Possible hard-coded UI text in $rel (move it to strings.xml in all four languages):"$'\n'"$hits"
    fi
    hits="$(grep -nE 'setCustomKey|setUserId|recordException|Crashlytics.*\.log\(' "$file" || true)"
    [[ -n "$hits" ]] && add "Crashlytics may report fatal crashes and ANRs only — remove from $rel:"$'\n'"$hits"
    ;;
  androidApp/src/*)
    hits="$(grep -nE 'setCustomKey|setUserId|recordException|Crashlytics.*\.log\(' "$file" || true)"
    [[ -n "$hits" ]] && add "Crashlytics may report fatal crashes and ANRs only — remove from $rel:"$'\n'"$hits"
    ;;
  composeApp/src/commonMain/composeResources/values-de/*)
    hits="$(grep -n 'ß' "$file" | grep -v '<!--' || true)"
    [[ -n "$hits" ]] && add "Swiss Standard German uses \"ss\", never \"ß\" ($rel):"$'\n'"$hits"
    ;;
  server/src/main/kotlin/ch/stenzel/tim/polleninfo/server/alarm/*)
    hits="$(grep -nE '"[^"]*(Pollen in|No current reading|yesterday|No pollen of)' "$file" || true)"
    [[ -n "$hits" ]] && add "alarm/ sends what happened, never text — the app words it ($rel):"$'\n'"$hits"
    ;;
esac

if [[ -n "$problems" ]]; then
  printf '%s' "$problems" >&2
  exit 2
fi
exit 0
