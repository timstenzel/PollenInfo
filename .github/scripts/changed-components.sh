#!/usr/bin/env bash
# Decides which CI gates a change needs: the single place for the path -> component mapping.
#
# Usage: changed-components.sh <base> <head>
#
# Lists the files changed between the merge base of <base> and <head> and <head>
# (`git diff <base>...<head>`), and prints `server=`, `android=`, `ios=`, `web=` and `store=` as
# `true`/`false`,
# appended to $GITHUB_OUTPUT when it is set, otherwise to stdout. A missing or all-zero base (first
# push, rewritten history) or one git cannot resolve means "everything changed".
#
# Mapping (anything not listed, e.g. *.md, .sdd/, .claude/, .github/dependabot.yml, runs no gate;
# agent instruction files `*/CLAUDE.md` inside a module run none either):
#   server/**, deploy/**, .github/workflows/server.yml          -> server
#   androidApp/**, .github/workflows/android.yml                 -> android
#   iosApp/**, .github/workflows/ios.yml                          -> ios
#   web/**, .github/workflows/web.yml                             -> web
#   store/**, .github/workflows/store.yml                         -> store
#   composeApp/**                                                 -> android, ios
#   theme/** (the website's fonts are copies of :theme's)         -> android, ios, web
#   gradle/**, root Gradle files, gradlew(.bat), buildSrc/**,
#   .github/actions/**, .github/scripts/**                        -> server, android, ios, web, store
#
# Every case is pinned by changed-components-test.sh, which each workflow runs first.
set -euo pipefail

if [[ $# -lt 1 || $# -gt 2 ]]; then
  echo "usage: $0 <base> <head>" >&2
  exit 2
fi

base="${1:-}"
head="${2:-HEAD}"

server=false
android=false
ios=false
web=false
store=false

all() {
  server=true
  android=true
  ios=true
  web=true
  store=true
}

if [[ -z "$base" || "$base" =~ ^0+$ ]]; then
  echo "No usable base, treating every component as changed." >&2
  all
elif ! files="$(git diff --name-only "$base...$head")"; then
  echo "Cannot diff $base...$head, treating every component as changed." >&2
  all
else
  while IFS= read -r file; do
    [[ -z "$file" ]] && continue
    case "$file" in
      */CLAUDE.md)
        ;;
      server/* | deploy/* | .github/workflows/server.yml)
        server=true ;;
      androidApp/* | .github/workflows/android.yml)
        android=true ;;
      iosApp/* | .github/workflows/ios.yml)
        ios=true ;;
      web/* | .github/workflows/web.yml)
        web=true ;;
      store/* | .github/workflows/store.yml)
        store=true ;;
      composeApp/*)
        android=true
        ios=true ;;
      theme/*)
        android=true
        ios=true
        web=true ;;
      gradle/* | build.gradle.kts | settings.gradle.kts | gradle.properties | gradlew | gradlew.bat \
        | buildSrc/* | .github/actions/* | .github/scripts/*)
        all ;;
    esac
  done <<< "$files"
fi

out="${GITHUB_OUTPUT:-/dev/stdout}"
{
  echo "server=$server"
  echo "android=$android"
  echo "ios=$ios"
  echo "web=$web"
  echo "store=$store"
} >> "$out"
