#!/usr/bin/env bash
# Seeds the demo account for the store screenshots (store/README.md, "Capturing the screenshots").
# Development only: it talks to the local backend and the dev database of deploy/compose.dev.yaml,
# and deploy/deploy.sh never copies it.
#
#   deploy/demo/seed-demo.sh
#
# Needs the dev database (docker compose -f deploy/compose.dev.yaml up -d) and the backend on
# localhost:8080 (POLLENINFO_DEMO=true ./gradlew :server:run). It
#
#   1. registers demo@polleninfo.invalid with the password polleninfo-demo through POST /users,
#      so the stored hash is a real Argon2id one (an account that exists already is kept),
#   2. inserts one diary answer per Swiss day for the 365 days ending yesterday — today stays open —
#      worse in the birch and grass seasons of the demo pollen curve (DemoPollenService), better
#      outside them, varied by week (a little by day) but the same on every run.
#
# Safe to run twice: existing answers are kept (ON CONFLICT DO NOTHING). Run on a later day, it
# adds the days since.
#
#   POLLENINFO_LOCAL_URL   the local backend (default http://localhost:8080)
set -euo pipefail

die() { echo "seed-demo: $*" >&2; exit 1; }

here="$(cd "$(dirname "$0")" && pwd)"
url="${POLLENINFO_LOCAL_URL:-http://localhost:8080}"
compose_file="$here/../compose.dev.yaml"
email=demo@polleninfo.invalid
password=polleninfo-demo

case "$url" in
    http://localhost:* | http://127.0.0.1:*) ;;
    *) die "$url is not a local backend; the demo account belongs on the development stack only" ;;
esac

echo "Registering $email at $url"
status="$(curl -sS -o /dev/null -w '%{http_code}' -X POST "$url/users" \
    -H 'Content-Type: application/json' \
    --data "{\"email\":\"$email\",\"password\":\"$password\",\"consent\":true}")" \
    || die "$url does not answer; start it with: POLLENINFO_DEMO=true ./gradlew :server:run"
case "$status" in
    201) echo "Registered." ;;
    409) echo "Registered already; kept." ;;
    *) die "POST /users answered $status" ;;
esac

echo "Writing a year of diary answers"
owner_password="$(tr -d '[:space:]' <"$here/../dev-secrets/db_owner_password")"
docker compose -f "$compose_file" exec -T -e PGPASSWORD="$owner_password" postgres \
    psql -v ON_ERROR_STOP=1 -q -h localhost -U polleninfo_owner -d polleninfo <<'SQL'
WITH yesterday AS (
    SELECT (now() AT TIME ZONE 'Europe/Zurich')::date - 1 AS day
),
days AS (
    SELECT (yesterday.day - n)::date AS date FROM yesterday, generate_series(0, 364) AS n
),
-- The demo curves' birch (peak day 102) and grasses (peak day 156), in multiples of "High".
load AS (
    SELECT date,
           900 * exp(-power((extract(doy FROM date) - 102) / 12.0, 2)) / 90
         + 120 * exp(-power((extract(doy FROM date) - 156) / 28.0, 2)) / 20
         + (abs(hashtext(date_trunc('week', date)::date::text)) % 100) / 125.0
         + (abs(hashtext(date::text)) % 100) / 1000.0 AS score
    FROM days
)
INSERT INTO diary_entries (user_id, date, feeling, created_at)
SELECT users.id,
       load.date,
       CASE
           WHEN load.score >= 4 THEN 'VERY_BAD'
           WHEN load.score >= 1.2 THEN 'BAD'
           WHEN load.score >= 0.4 THEN 'GOOD'
           ELSE 'VERY_GOOD'
       END,
       now()
FROM load, users
WHERE users.email = 'demo@polleninfo.invalid'
ON CONFLICT DO NOTHING;
SQL

count="$(docker compose -f "$compose_file" exec -T -e PGPASSWORD="$owner_password" postgres \
    psql -tA -h localhost -U polleninfo_owner -d polleninfo \
    -c "SELECT count(*) FROM diary_entries JOIN users ON users.id = diary_entries.user_id WHERE users.email = '$email'")"
echo "OK — $email has $count diary answers. Log in with the password $password."
