#!/usr/bin/env bash
# Deploys a published server image to production, or rolls back to an earlier one
# (deploy/README.md, "Deploying and rolling back").
#
#   deploy/deploy.sh <tag>
#
# <tag> is a commit SHA that .github/workflows/server.yml published to GHCR. Run from a clean
# checkout on your own machine. Over SSH it:
#
#   1. copies the stack files of this checkout — compose.yaml, caddy/, postgres/,
#      install-secrets.sh, .env.example — to /opt/polleninfo/deploy, and the website (web/src/site)
#      to /opt/polleninfo/deploy/site, replacing what was there, so a deleted page disappears,
#   2. sets SERVER_TAG=<tag> in /opt/polleninfo/deploy/.env (created from .env.example once),
#   3. runs `docker compose pull server && docker compose up -d --wait`,
#
# then waits for https://api.polleninfo.ch/health and checks that https://polleninfo.ch/en/ answers.
# It prints the tag it replaced: a rollback is the same command with that tag. A change to the
# website alone goes live with the tag that is running already.
#
#   POLLENINFO_SSH       the SSH login (default tim@api.polleninfo.ch)
#   POLLENINFO_URL       the API's address checked afterwards (default https://api.polleninfo.ch)
#   POLLENINFO_WEB_URL   the website's address checked afterwards (default https://polleninfo.ch)
set -euo pipefail

die() { echo "deploy: $*" >&2; exit 1; }

[[ $# -eq 1 ]] || die "usage: deploy/deploy.sh <tag>"
tag="$1"
[[ "$tag" =~ ^[A-Za-z0-9_][A-Za-z0-9_.-]{0,127}$ ]] || die "'$tag' is not a valid image tag"

ssh_target="${POLLENINFO_SSH:-tim@api.polleninfo.ch}"
url="${POLLENINFO_URL:-https://api.polleninfo.ch}"
web_url="${POLLENINFO_WEB_URL:-https://polleninfo.ch}"
remote=/opt/polleninfo/deploy
here="$(cd "$(dirname "$0")" && pwd)"
files=(compose.yaml caddy postgres install-secrets.sh .env.example)
# The website: the folder `site` in web/src (relative to $here); it arrives on the server as site/.
web_src=../web/src

# What runs in production must be what is committed.
if [[ -n "$(git -C "$here" status --porcelain -- "${files[@]}" "$web_src/site")" ]]; then
    die "uncommitted changes in deploy/ or web/src/site/; commit or stash them first"
fi

# One archive: the stack files at its top, the website under site/.
pack() {
    if grep -q bsdtar <<<"$(tar --version 2>/dev/null)"; then
        # macOS: keep its extended attributes out of the archive.
        COPYFILE_DISABLE=1 tar --no-mac-metadata -cf - -C "$here" "${files[@]}" -C "$here/$web_src" site
    else
        tar -cf - -C "$here" "${files[@]}" -C "$here/$web_src" site
    fi
}

echo "Copying the stack files and the website to $ssh_target:$remote"
# Unpacked into a scratch folder first. The website then replaces the content of site/, not the
# folder itself: Caddy's bind mount holds on to the folder and would go on serving a deleted one.
# shellcheck disable=SC2029 # $remote is a fixed path, meant to expand here; the rest is escaped.
pack | ssh "$ssh_target" "set -eu
incoming=\$(mktemp -d)
trap 'rm -rf \"\$incoming\"' EXIT
tar -C \"\$incoming\" --warning=no-unknown-keyword -xf -
cd $remote
mkdir -p site
find site -mindepth 1 -delete
cp -a \"\$incoming/site/.\" site/
rm -rf \"\$incoming/site\"
cp -a \"\$incoming/.\" ."

# shellcheck disable=SC2087 # $remote is meant to expand here; everything else is quoted.
ssh "$ssh_target" bash -s -- "$tag" <<REMOTE
set -euo pipefail
cd $remote
tag="\$1"
[[ -f .env ]] || cp .env.example .env
previous="\$(sed -n 's/^SERVER_TAG=//p' .env)"
if grep -q '^SERVER_TAG=' .env; then
    sed -i "s/^SERVER_TAG=.*/SERVER_TAG=\$tag/" .env
else
    echo "SERVER_TAG=\$tag" >>.env
fi
docker compose pull server
docker compose up -d --wait
echo "Running \$tag (was: \${previous:-none})."
REMOTE

echo "Waiting for $url/health"
healthy=false
for _ in $(seq 1 30); do
    if [[ "$(curl -fsS --max-time 5 "$url/health" 2>/dev/null)" == OK ]]; then
        healthy=true
        break
    fi
    sleep 2
done
$healthy || die "$url/health did not answer OK within a minute; see: ssh $ssh_target 'cd $remote && docker compose logs server'"
echo "OK — $tag is live."

# A recreated Caddy may still be obtaining the website's certificate: up to half a minute.
echo "Checking $web_url/en/"
for _ in $(seq 1 15); do
    if curl -fsS --max-time 5 -o /dev/null "$web_url/en/" 2>/dev/null; then
        echo "OK — the website answers."
        exit 0
    fi
    sleep 2
done
die "$web_url/en/ did not answer within half a minute; see: ssh $ssh_target 'cd $remote && docker compose logs caddy'"
