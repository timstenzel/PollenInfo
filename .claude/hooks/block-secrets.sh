#!/usr/bin/env bash
# PreToolUse hook for Bash: refuses any shell command that names a secret file, whatever program it
# uses (cat, cp, python, …). Read/Edit are covered by the deny rules in .claude/settings.json; keep
# the two lists in step. git commands are exempt: the secrets are git-ignored, so git cannot show
# their content, and commit messages may name them.
set -uo pipefail

cmd="$(jq -r '.tool_input.command // empty')"
[[ -z "$cmd" || "$cmd" =~ ^[[:space:]]*git[[:space:]] ]] && exit 0

secret='\.env([^[:alnum:]_.]|$)'                                       # .env, x.env
secret+='|(^|[/[:space:]"'"'"'=])\.env\.[[:alnum:]]'                    # .env.local (not process.env.X)
secret+='|\.(keystore|jks|p12|pfx|pem)([^[:alnum:]_]|$)'
secret+='|(keystore|secrets)\.properties'
secret+='|fcm_credentials|postgres_superuser_password|local-secrets|/opt/polleninfo/secrets'

if grep -qE "$secret" <<< "$cmd"; then
  echo "Blocked: this command names a secret file (.env, keystore, credentials). Agents may not read," \
    "copy or change secrets; ask the maintainer to do it by hand." >&2
  exit 2
fi
exit 0
