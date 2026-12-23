# Deploying the PollenInfo backend

The runbook for the server's container image, the production stack and the VPS it runs on.

## Build and run the server image locally

The image holds only a JRE and the server distribution; Gradle builds the distribution outside
Docker, because the project cannot be configured without an Android SDK (`settings.gradle.kts`
includes the Android modules).

```sh
./gradlew :server:installDist
docker build -t polleninfo-server:local server
```

Run it against the development database (`compose.dev.yaml` puts Postgres on the network
`polleninfo-dev`, under the host name `postgres`):

```sh
docker compose -f deploy/compose.dev.yaml up -d --wait
docker run --rm --network polleninfo-dev -p 127.0.0.1:8080:8080 \
  -e POLLENINFO_ENV=development \
  -e DB_URL=jdbc:postgresql://postgres:5432/polleninfo \
  polleninfo-server:local
curl http://localhost:8080/health   # OK
```

The development passwords are `ServerConfig`'s defaults, so nothing else is needed. If the server
stops at a Flyway checksum mismatch, the development database was migrated by an earlier version of
a migration (`server/src/main/resources/db/migration/`): reset it with `docker compose -f deploy/compose.dev.yaml down -v`.

What the image is:

- `eclipse-temurin` 21 JRE on Ubuntu, pinned by tag and digest (Dependabot proposes updates).
- Runs as the fixed non-root uid/gid **10001** — production secret files are owned by this uid with
  mode `0400`.
- `JAVA_OPTS="-Xmx512m -XX:+ExitOnOutOfMemoryError"`; override it with `-e JAVA_OPTS=…`.
- Listens on `8080`. Configuration comes from the environment (see "Configuration" in `server/CLAUDE.md`);
  the image contains no secrets and no test classes (`server/.dockerignore` admits only
  `build/install/server`).

## The production stack

`deploy/compose.yaml` is the whole production setup, three services:

| Service | Image | Published ports | Memory | Notes |
| --- | --- | --- | --- | --- |
| `caddy` | `caddy:2.11.9` | `80`, `443/tcp`, `443/udp` | 128 MB | HTTPS for `SITE_ADDRESS` (the API, default `api.polleninfo.ch`) and `WEB_SITE_ADDRESS` (the website, default `polleninfo.ch`, plus `www.`), certificates obtained and renewed automatically; the website's files mounted read-only from `./site` |
| `server` | `ghcr.io/timstenzel/polleninfo-server:${SERVER_TAG}` | none | 700 MB | Read-only root, `/tmp` a tmpfs, the image's uid 10001, `POLLENINFO_ENV=production`, reset emails through `smtp-relay.brevo.com:587` |
| `postgres` | `postgres:19.0` (= `TestPostgres.IMAGE`) | none | 512 MB | Volume `pgdata`, `shared_buffers` 128 MB, `max_connections` 20, SCRAM only |

- **Only `caddy` publishes ports — never add a `ports:` to another service.** The database and the
  server's `8080` are reachable only on the stack's networks: `edge` (Caddy and the server, with a
  route out for certificates, MeteoSwiss, FCM and Brevo's SMTP on TCP 587) and `db` (the server and Postgres, `internal`, no
  route out). `postgres/pg_hba.conf` lets the two PollenInfo roles in by password from those
  networks only, and the superuser only over the container's socket as the OS user `postgres`.
- Every service: `restart: unless-stopped`, `no-new-privileges`, a memory limit and `json-file`
  logs capped at 3 × 10 MB.
- **`caddy/Caddyfile`:** reverse proxy to `server:8080`; `Strict-Transport-Security
  "max-age=31536000; includeSubDomains"`, `X-Content-Type-Options: nosniff`,
  `Referrer-Policy: no-referrer`; no `Server` or `Via` header; bodies over 16 KB refused; header,
  body, write and idle timeouts; no access log (the server's call log covers requests); plain HTTP
  redirected to HTTPS. Caddy sets `X-Forwarded-For` itself and drops what a client sent, which is
  why the server may trust it (`TRUSTED_PROXY`, `true` in production). The website's blocks are
  described in "The website" below; the API's block does not change for them.
- **Stopping** (`docker compose stop`, a deploy) sends `SIGTERM`: Netty refuses new requests and
  gives running ones 2 s (at most 5 s), then the alarm scheduler lets a running tick finish (at
  most 45 s, `TICK_STOP_TIMEOUT`) and logs "Alarm scheduler: the running tick finished, stopped",
  then the database pool closes. `stop_grace_period: 75s` covers all of it; `DeployFilesTest`
  keeps the two in step. Usually no tick is running and the server is gone in about 2 s.
- `deploy/.env` (from `.env.example`, never committed) sets `SERVER_TAG`, `SECRETS_DIR` and
  `SMTP_USER` (the Brevo SMTP login, see "Brevo setup"). `compose.yaml` requires `SMTP_USER`, so a
  `.env` without it stops `deploy.sh` before anything is pulled or replaced. `APPLE_TEAM_ID` is
  optional (see "iPhone: saving passwords").

### Secrets

Every password and key is a file under `SECRETS_DIR` (default `/opt/polleninfo/secrets`), mounted
into `/run/secrets/` — never an environment variable, never in the repository
(`secrets.example/` holds placeholders of the layout). Compose without Swarm bind-mounts a secret
file as it is and ignores `uid` / `mode`, so **each file is owned by the uid of the container that
reads it, mode `0400`**: the `postgres/` files by 999 (`postgres` in the Postgres image), the
`server/` files by 10001 (the server image). The two database passwords are needed by both
containers, so each exists twice. `install-secrets.sh` creates all of it:

```sh
sudo deploy/install-secrets.sh --fcm-key ~/polleninfo-firebase-adminsdk.json \
  --smtp-key ~/brevo-smtp-key.txt                                              # /opt/polleninfo/secrets
```

| File | Owner | Read by |
| --- | --- | --- |
| `postgres/postgres_superuser_password`, `postgres/db_owner_password`, `postgres/db_app_password` | 999 | Postgres |
| `server/db_owner_password`, `server/db_app_password` | 10001 | The server's database logins |
| `server/fcm_credentials.json` | 10001 | The server (`FCM_CREDENTIALS`) |
| `server/smtp_password` | 10001 | The server (`SMTP_PASSWORD_FILE`, the Brevo SMTP key) |

It generates each missing password (`openssl rand -base64 32`), keeps existing ones — Postgres reads
them only when its volume is created, so a new one would lock the server out — and installs or
replaces the FCM key (`--fcm-key`) and the SMTP key (`--smtp-key`, a file holding only the key;
surrounding whitespace is dropped). Run again without them, it only re-asserts ownership and modes.
The server refuses to start in production without either key.

### Pulling the image

The image's package on GHCR is private, so the VPS has to log in before `docker compose pull` (or
the first `up`) can fetch `ghcr.io/timstenzel/polleninfo-server`. Create a **classic** personal
access token with the scope **`read:packages` only** (GitHub Packages does not accept fine-grained
tokens) and an expiry, then, as the user that runs compose:

```sh
echo <token> | docker login ghcr.io -u timstenzel --password-stdin
```

Docker keeps it in that user's `~/.docker/config.json`, base64-encoded rather than encrypted, so the
token can do nothing but read packages. When it expires, pulls fail with `denied`: create a new one
and log in again. The running stack is unaffected until the next pull.

### Looking into the database

Postgres publishes no port, so there is no connection from outside the VPS: SSH in and run `psql`
inside the container (`postgres/pg_hba.conf` allows exactly that). A GUI client would need a
published port, which this stack forbids on purpose.

```sh
cd /opt/polleninfo/deploy

# As the app login (preferred): DML only, it cannot create, alter, drop or truncate a table.
# The password comes from the secret file mounted in the container; it is never typed or shown.
docker compose exec -u postgres postgres sh -c \
  'PGPASSWORD=$(cat /run/secrets/db_app_password) psql -U polleninfo_app -d polleninfo'

# As the superuser (peer authentication over the socket, no password) — for structural repairs only.
docker compose exec -u postgres postgres psql -d polleninfo
```

To only look, start the session with `SET default_transaction_read_only = on;`. Useful queries:

```sql
\dt                                    -- the tables
SELECT id, fcm_token IS NOT NULL AS deliverable, created_at, last_seen_at
  FROM devices ORDER BY last_seen_at DESC;
SELECT id, device_id, enabled, station_abbr, type, at_time, from_time, until_time, species, days
  FROM alarms ORDER BY created_at;
SELECT * FROM notification_log ORDER BY local_date DESC;
SELECT * FROM scheduler_state;         -- the last minute the alarm scheduler finished
SELECT id, email, consented_at, created_at FROM users ORDER BY created_at;   -- never the password_hash
SELECT user_id, created_at, last_used_at FROM sessions ORDER BY last_used_at DESC;
SELECT user_id, count(*) AS answers, max(date) AS latest
  FROM diary_entries GROUP BY user_id;  -- counts only; the answers themselves are health data
```

The account tables hold personal data — emails, and in `diary_entries` how a person felt on each
day — so look only at what a task needs, and prefer counts to rows.

What it cannot tell you: which phone a device is (only the token's SHA-256 is stored, and devices
are anonymous and not linked to accounts), a password or a session token (only Argon2id and SHA-256
hashes are stored), or whether a push arrived — for what was sent and FCM's answer, see
`docker compose logs server`.

## Running it on the VPS

Production is one Infomaniak VPS (Ubuntu 26.04, 1 vCPU, 2 GB RAM, 20 GB disk) at
`179.237.126.96` / `2001:1600:18:20b::24c`, answering as `https://api.polleninfo.ch`. The operator
logs in as `tim` (key only); the stack lives in `/opt/polleninfo/deploy`, its secrets in
`/opt/polleninfo/secrets`.

### DNS at Hostpoint

`polleninfo.ch`'s DNS is at Hostpoint, whose wildcard `*.polleninfo.ch` points at its own hosting
(`217.26.48.101`). `api` needs records of its own, which win over the wildcard:

| Name | Type | Value | TTL |
| --- | --- | --- | --- |
| `api.polleninfo.ch` | `A` | `179.237.126.96` | 300 |
| `api.polleninfo.ch` | `AAAA` | `2001:1600:18:20b::24c` | 300 |
| `polleninfo.ch` | `A` | `179.237.126.96` | 300 |
| `polleninfo.ch` | `AAAA` | `2001:1600:18:20b::24c` | 300 |
| `www.polleninfo.ch` | `A` | `179.237.126.96` | 300 |
| `www.polleninfo.ch` | `AAAA` | `2001:1600:18:20b::24c` | 300 |

The website's four records (see "The website" below) **replace** any `A`/`AAAA` record the apex
`polleninfo.ch` has at Hostpoint (its own hosting); `www` gets records of its own, which win over the
wildcard. Every other record of the apex stays — in particular Brevo's verification and SPF `TXT`
records and any `MX` ("Brevo setup").

Add the `AAAA` record only while the server really answers on that address
(`ip -6 addr show scope global` lists it, and the firewall below admits IPv6): clients prefer IPv6,
and an address that does not answer breaks them and certificate validation. Leave the other records
alone. Nothing in Infomaniak's panel affects this — at most reverse DNS, which nothing here needs.

**Before the first start, every Hostpoint name server must give the new address.** Caddy asks Let's
Encrypt for a certificate as soon as it starts; validation against the old address fails, and
repeated failures are rate-limited for hours:

```sh
for name in api.polleninfo.ch polleninfo.ch www.polleninfo.ch; do
  for ns in ns.hostpoint.ch ns2.hostpoint.ch ns3.hostpoint.ch 1.1.1.1; do
    echo "$name @ $ns: $(dig @$ns +short A $name) $(dig @$ns +short AAAA $name)"
  done
done
```

The same holds for the website: **set its records and wait for them before the first deploy of a
Caddyfile with the website's blocks** — Caddy asks for the website's certificates at its next start,
whatever was deployed.

### Infomaniak's firewall

The panel's firewall sits in front of the VPS; `ufw` on the server enforces the same set again.
Allow, from everywhere (IPv4 and IPv6), and nothing else: TCP 22, TCP 80 (certificate validation
and the redirect to HTTPS), TCP 443, UDP 443 (HTTP/3) and ICMP (IPv6 needs it for path-MTU
discovery). Never 5432 or 8080 — see "Only Caddy publishes ports" below. Outbound, the server needs
TCP 443 (certificates, MeteoSwiss, FCM) and **TCP 587** (Brevo's SMTP relay). `ufw` allows all
outbound traffic by default; should the panel's firewall ever filter outbound, allow both.

### Brevo setup (password-reset emails)

The server sends one kind of email, the password-reset code, as plain text from
`PollenInfo <noreply@polleninfo.ch>` through Brevo's SMTP relay (`smtp-relay.brevo.com:587`, STARTTLS
required — the server never falls back to plaintext). It is plain SMTP, no Brevo SDK: another
provider is a matter of `SMTP_HOST`, `SMTP_USER` and the key. The free tier (300 emails a day at the
time of writing) is far above the expected volume; over the quota a reset email fails, the app
still says "code sent", and the server logs `A password-reset email could not be sent` with the
exception's class only.

1. **Account.** Create a Brevo account (free plan) for the project, with two-factor login.
2. **Sender domain.** In Brevo, Senders, domains & dedicated IPs → Domains → add `polleninfo.ch`, and
   add the sender `noreply@polleninfo.ch` (name `PollenInfo`). Brevo then lists the DNS records that
   authenticate the domain.
3. **DNS records at Hostpoint** (`polleninfo.ch` zone, next to the `api` records above). Copy each
   value exactly as Brevo shows it:
   - Brevo's **verification** `TXT` record (`brevo-code:…`) on `polleninfo.ch`.
   - **DKIM**: the records Brevo names (`…._domainkey.polleninfo.ch`, `CNAME` or `TXT`).
   - **SPF**: `include:spf.brevo.com` in the domain's SPF `TXT` record. A domain has **one** SPF
     record: if Hostpoint already publishes one (for its own mail), add the `include:` to it rather
     than creating a second.
   - **DMARC**: a `TXT` record on `_dmarc.polleninfo.ch`, e.g. `v=DMARC1; p=none; rua=mailto:<an
     address you read>`; tighten `p=` to `quarantine` once the reports show only passing mail.

   Leave the wildcard and the `api` records alone. Then press "Authenticate" in Brevo until every
   record shows as verified (Hostpoint's TTLs may take a while).
4. **Tracking off.** In the transactional email settings, switch open and click tracking off — the
   email has no links, and nothing about its reader is to be collected.
5. **SMTP key.** SMTP & API → SMTP → generate a new SMTP key named `polleninfo-server`. The same page
   shows the **SMTP login** (not the account's email address). Save the key in a file on your machine,
   install it, and delete the copies:

   ```sh
   scp deploy/install-secrets.sh ~/brevo-smtp-key.txt tim@api.polleninfo.ch:
   ssh -t tim@api.polleninfo.ch 'sudo ./install-secrets.sh --smtp-key brevo-smtp-key.txt \
     && rm install-secrets.sh brevo-smtp-key.txt'
   rm ~/brevo-smtp-key.txt
   ```

   It lands in `/opt/polleninfo/secrets/server/smtp_password` (uid 10001, `0400`); the existing
   passwords and the FCM key are kept.
6. **Login in `.env`.** Set `SMTP_USER=<the SMTP login>` in `/opt/polleninfo/deploy/.env`
   (`.env.example` has the line), then deploy or `docker compose up -d server` there. The server's
   log names the relay at start (`Emails go out through smtp-relay.brevo.com:587 …`).
7. **Check one real reset.** In the app, Account → Forgot password? with an address of yours that has
   an account. The email arrives within a minute, in the app's language, with the code in subject and
   body and no link. In the received message's headers, `Authentication-Results` shows `spf=pass`,
   `dkim=pass` and `dmarc=pass` for `polleninfo.ch`; Brevo's transactional log lists it as delivered.
   **Brevo accepts every email over SMTP first and checks the sender afterwards**, so a refusal
   ("Sending has been rejected because the sender you used is not valid") appears only in Brevo's
   log, never in the server's. If the log entry's "Sender (From)" is empty or not
   `noreply@polleninfo.ch`, the server sent a wrong From; if it is right, verify the sender and the
   domain in Brevo.

To rotate the key: generate a new one in Brevo, install it with `--smtp-key`, recreate the server
(`docker compose up -d --force-recreate server` — the script replaces the file, and a restart would
keep the old one mounted), then delete the old key in Brevo.

### Provisioning

Once, on the fresh server, as root over SSH with your key in `/root/.ssh/authorized_keys`:

```sh
scp deploy/provision.sh root@179.237.126.96:
ssh -t root@179.237.126.96 bash provision.sh          # --user <name> for another operator than tim
```

`provision.sh` creates the operator (sudo and docker groups, root's authorized key, a password that
it asks for — sudo needs it, SSH never accepts it), switches off root and password login over SSH,
enables `ufw` (OpenSSH, 80/tcp, 443/tcp, 443/udp), fail2ban's sshd jail and unattended security
upgrades (rebooting at 04:00 when one needs it), sets the time zone to `Europe/Zurich` (so 04:00 is
Swiss night, away from the alarms), installs Docker Engine and the Compose plugin from Docker's apt
repository with capped `json-file` logs, adds a 2 GB swap file and creates `/opt/polleninfo/`. Its
header lists every step.

**Keep the root session open** until `ssh tim@179.237.126.96` works in a second terminal and
`ssh root@179.237.126.96` is refused. Run again, the script re-checks everything and ends with "No
change: the server was already provisioned." Docker publishes a `resolute` (26.04) suite; on a
release it does not support yet the script stops before touching apt — use Ubuntu's own `docker.io`
and `docker-compose-v2` packages until it does.

### First start

1. **Secrets.** Download a service-account key in the Firebase console (Project settings → Service
   accounts → Generate new private key), copy it and the secrets script over, install, and delete
   the copies:

   ```sh
   scp deploy/install-secrets.sh ~/Downloads/polleninfo-firebase-adminsdk-*.json tim@api.polleninfo.ch:
   ssh -t tim@api.polleninfo.ch 'sudo ./install-secrets.sh --fcm-key polleninfo-firebase-adminsdk-*.json \
     && rm install-secrets.sh polleninfo-firebase-adminsdk-*.json'
   ```

   The database passwords are generated on the server (`openssl rand -base64 32`) and never leave
   it. **Never re-create them once Postgres has started** — it read them into its volume. Install
   the Brevo SMTP key the same way with `--smtp-key` (see "Brevo setup" below), and put
   `SMTP_USER=<Brevo SMTP login>` into `/opt/polleninfo/deploy/.env`.
2. **Registry login** as `tim` (see "Pulling the image"): `ssh tim@api.polleninfo.ch`, then
   `docker login ghcr.io -u timstenzel --password-stdin`.
3. **DNS** resolves on every name server (above).
4. **Deploy** a tag CI published (below). The first start creates the database, runs the Flyway
   migrations (`V1__init.sql`, `V2__accounts.sql`, …) and obtains the certificate; then `https://api.polleninfo.ch/health` answers `OK`.

**Every migration production has run is frozen** — `V1__init.sql` from the first start on,
`V2__accounts.sql` since the accounts went live. Every schema change is a new migration, applied
automatically when the new server starts; editing an applied one makes Flyway refuse to start.

### Deploying and rolling back

From a clean checkout on your machine, with the full commit SHA of a green `server.yml` run on
`main` (its package `polleninfo-server` on GitHub lists them):

```sh
deploy/deploy.sh <sha>
```

It copies `compose.yaml`, `caddy/`, `postgres/`, `install-secrets.sh` and `.env.example` to
`/opt/polleninfo/deploy` and the website (`web/src/site`) to `/opt/polleninfo/deploy/site` (see
"The website" below), sets `SERVER_TAG` in `.env` there (created from `.env.example` the first
time), runs `docker compose pull server && docker compose up -d --wait`, waits up to a minute for
`/health`, checks that `https://polleninfo.ch/en/` answers (`POLLENINFO_WEB_URL` overrides) and
prints the tag it replaced. Uncommitted changes in `deploy/` or `web/src/site/` stop it first. **Rollback is the same command with that tag** — mind that
it also copies this checkout's stack files, so roll those back in git first if they changed. Only the
server is replaced; Postgres and Caddy are recreated only when their entry in `compose.yaml`
changes — **a new major Postgres version needs "Upgrading Postgres to a new major version" below
first**, or the deploy leaves the API down. A changed `caddy/Caddyfile` or `postgres/pg_hba.conf` is a mounted file compose does not
compare, so restart that service afterwards:
`ssh tim@api.polleninfo.ch 'cd /opt/polleninfo/deploy && docker compose restart caddy'`. `POLLENINFO_SSH`
overrides the login (default `tim@api.polleninfo.ch`).

After a reboot (unattended upgrades, or `sudo reboot`) Docker starts on boot and every service is
`restart: unless-stopped`, so the API comes back without anything to do.

### The website

`https://polleninfo.ch` is the website: the static files of `web/src/site` (rules in
`web/CLAUDE.md`), served by the same Caddy as the API from its second site block
(`{$WEB_SITE_ADDRESS:polleninfo.ch}`), mounted read-only at `/srv/site`.

- **Headers:** the API's (`Strict-Transport-Security` with `includeSubDomains`, `nosniff`,
  `Referrer-Policy: no-referrer`, no `Server`/`Via`) plus a `Content-Security-Policy` that allows
  only this site's own stylesheet, fonts and images and no script at all, also on error pages.
  `includeSubDomains` on the apex means a browser that visited the website reaches **every**
  `*.polleninfo.ch` name only over HTTPS for a year — fine while every name in use (`api`, the
  website) has a certificate; mind it before pointing a new name at something without one.
- **No cookies, no access log, no script:** Caddy sets no cookie and has no `log` directive; the
  pages are plain HTML and CSS (checked by `:web:check`).
- **`/`** redirects (`302`, `Vary: Accept-Language`) to `/de/`, `/fr/`, `/it/` or `/en/` by the
  first language the browser lists, `/en/` when that is none of the four. An unknown path answers
  `404` with `404.html`.
- **`/.well-known/apple-app-site-association`** answers the iPhone app ids allowed to save logins for
  the website, or `404` while `APPLE_TEAM_ID` is not set (see "iPhone: saving passwords").
- **`www.polleninfo.ch`** redirects permanently to `https://polleninfo.ch` (same path), and plain
  HTTP of both names to HTTPS, written out like the API's.
- **DNS:** the apex and `www` records in "DNS at Hostpoint" above — set and propagated before the
  first deploy of this Caddyfile.
- **Pages:** per language the landing page, the privacy policy (`/<lang>/privacy/`, linked from
  the app and from both store listings — keep the address), how to delete an account
  (`/<lang>/delete-account/`, the deletion URL for Google Play) and support (`/<lang>/support/`).
  A change to the privacy policy raises its version and date in all four languages
  (`web/CLAUDE.md`).

**Deploying the website:** `deploy/deploy.sh` copies `web/src/site` with every deploy, replacing the
remote `site/`'s content (Caddy's mount holds on to the folder itself), so a deleted page
disappears. A website-only change goes live with the tag that is running already:

```sh
ssh tim@api.polleninfo.ch 'sed -n s/^SERVER_TAG=//p /opt/polleninfo/deploy/.env'   # the running tag
deploy/deploy.sh <that tag>
```

The server is not restarted (its image did not change). Files are read on each request, so no
Caddy restart is needed for pages — only for a changed `caddy/Caddyfile`, as above.

#### Putting the website live

Once, before the first console step of "Publishing to Google Play" or "Publishing to the App
Store" — both consoles ask for the privacy-policy and deletion URLs. The apex and `www` records must
already resolve on every name server (the `dig` loop in "DNS at Hostpoint").

1. From a clean checkout of the commit that brings the website, find the running tag and deploy
   it, which copies the website and the new Caddyfile (the server is not replaced):

   ```sh
   ssh tim@api.polleninfo.ch 'sed -n s/^SERVER_TAG=//p /opt/polleninfo/deploy/.env'   # the running tag
   deploy/deploy.sh <that tag>
   ```

2. The Caddyfile changed, so restart Caddy (compose does not compare mounted files); it then obtains
   the certificates of `polleninfo.ch` and `www.polleninfo.ch`:
   `ssh tim@api.polleninfo.ch 'cd /opt/polleninfo/deploy && docker compose restart caddy'`. If
   `deploy.sh` reported that the website does not answer, this is the fix; Caddy's log
   (`docker compose logs caddy` there) shows a failed certificate order.
3. Check:

   ```sh
   curl -sI https://polleninfo.ch/en/ | head -1                              # HTTP/2 200
   curl -sI https://polleninfo.ch/en/privacy/ | head -1                      # HTTP/2 200
   curl -sI https://www.polleninfo.ch/en/ | grep -i -E '^HTTP|^location'     # 301 → https://polleninfo.ch/en/
   curl -sI http://polleninfo.ch/en/ | grep -i -E '^HTTP|^location'          # 301 → https://polleninfo.ch/en/
   curl -s https://api.polleninfo.ch/health                                  # OK
   ```

   `curl` refuses an invalid certificate, so a `200` also proves the certificate.

#### Switching a store badge to live

When a store listing is public (step 14 of "Publishing to Google Play", step 11 of "Publishing to
the App Store"), its badge on the landing page becomes a link — in **all four** languages at once
(`:web:check` refuses languages that differ). In each of `web/src/site/{en,de,fr,it}/index.html`,
replace the badge's `div` (with its "Coming soon" line) by a link holding the same image:

```html
<a class="badge badge-play" data-store="play" data-state="live"
   href="https://play.google.com/store/apps/details?id=ch.stenzel.tim.polleninfo">
  <img src="/img/badge-play-en.png" alt="Get it on Google Play" width="646" height="250">
</a>
```

The App Store badge likewise, with `data-store="apple"` and
`href="https://apps.apple.com/ch/app/id<Apple ID>"`. Keep each language's own image and `alt`
text. Run `./gradlew :web:check`, bring the change into `develop` with a feature pull request and
out with the next release — or, without waiting for one, deploy the website alone from the merged
commit with the running tag ("Deploying the website" above). Then check that each badge opens the
store listing.

### Backups

There are no automatic backups yet. Dump by hand, in Postgres's custom format, and copy the file off
the server:

```sh
ssh tim@api.polleninfo.ch 'cd /opt/polleninfo/deploy && docker compose exec -T -u postgres postgres \
  pg_dump -Fc -d polleninfo' > polleninfo-$(date +%F).dump
```

Restore into an empty database with `pg_restore -d polleninfo` (as the superuser, inside the
container). The file holds the device table (token hashes and push addresses) and the accounts
(emails, password hashes and every diary answer), so keep it private and encrypted at rest.

To look into the database from your machine, open an SSH session into the container's `psql` —
Postgres publishes no port, so there is nothing to forward a port to (see "Looking into the
database" for the logins):

```sh
ssh -t tim@api.polleninfo.ch 'cd /opt/polleninfo/deploy && docker compose exec -u postgres postgres sh -c \
  "PGPASSWORD=\$(cat /run/secrets/db_app_password) psql -U polleninfo_app -d polleninfo"'
```

### Upgrading Postgres to a new major version

**A major bump (`postgres:19.x` → `20.x`) cannot go out with a plain `deploy.sh`.** Since 18 the
image keeps its data in `/var/lib/postgresql/<major>/docker`, and a new major refuses to start while
an older cluster's directory holds data ("there appears to be PostgreSQL data in
/var/lib/postgresql/19/docker … upgrading the Docker image without upgrading the underlying
database"). `deploy.sh` has then already recreated Postgres and the server, and the API is down
(`dependency failed to start: container polleninfo-postgres-1 is unhealthy`) — that happened with
the 18 → 19 bump on 2026-12-11, when production's empty database made it a two-minute outage.

A minor bump (`19.0` → `19.1`) needs nothing: same directory, same data format. A Dependabot pull
request for a major tag changes `compose.yaml`, `compose.dev.yaml` and `TestPostgres.IMAGE`
together (`DeployFilesTest`); merge it only with the steps below planned for the deploy.

Dump and restore (minutes for this database; new major = `<new>`, old = `<old>`, e.g. 20 and 19).
These steps have not been rehearsed yet — try them once on "Try the production stack locally"
first:

1. **Dump** with the running old version (as in "Backups"), so there is a copy before anything
   changes. Then stop the server, so nothing writes, and dump again — this one is restored:

   ```sh
   ssh tim@api.polleninfo.ch 'cd /opt/polleninfo/deploy && docker compose stop server'
   ssh tim@api.polleninfo.ch 'cd /opt/polleninfo/deploy && docker compose exec -T -u postgres postgres \
     pg_dump -Fc -d polleninfo' > polleninfo-pre-<new>.dump
   ```

2. **Park the old cluster** inside the volume, where the new image does not look for it (it checks
   `*/docker` only), and stop Postgres:

   ```sh
   ssh tim@api.polleninfo.ch 'cd /opt/polleninfo/deploy && docker compose stop postgres && \
     docker run --rm -v polleninfo_pgdata:/var/lib/postgresql --entrypoint sh postgres:<old> -c \
     "mv /var/lib/postgresql/<old>/docker /var/lib/postgresql/<old>/docker-pre-<new>"'
   ```

3. **Deploy** the release with the bumped `compose.yaml`: `deploy/deploy.sh <sha>`. The new
   Postgres starts an empty cluster (the role script creates both logins from the existing secret
   files) and the server migrates an empty schema.
4. **Restore** over it, with the server stopped, then start it again:

   ```sh
   ssh tim@api.polleninfo.ch 'cd /opt/polleninfo/deploy && docker compose stop server'
   ssh tim@api.polleninfo.ch 'cd /opt/polleninfo/deploy && docker compose exec -T -u postgres postgres \
     pg_restore --clean --if-exists -d polleninfo' < polleninfo-pre-<new>.dump
   ssh tim@api.polleninfo.ch 'cd /opt/polleninfo/deploy && docker compose start server'
   ```

   `--clean --if-exists` replaces the freshly migrated tables, `flyway_schema_history` included, so
   Flyway finds the schema it left. Check the row counts against the old cluster, and that
   `/health` answers.
5. **Rollback** while the old cluster is parked: stop Postgres, rename `docker-pre-<new>` back to
   `docker`, and deploy the previous tag from a checkout with the old `compose.yaml`. Once the new
   version has run for a while, delete the parked directory (`rm -rf /var/lib/postgresql/<old>`
   through the same `docker run`) and the dump files.

The development database hits the same refusal: after a major bump, reset it with
`docker compose -f deploy/compose.dev.yaml down -v`.

### Only Caddy publishes ports

Never add `ports:` to `server` or `postgres`. Besides exposing them, Docker writes its own iptables
rules for a published port, **ahead of `ufw`** — a published 5432 would be open to the internet
whatever `ufw status` says. Only Infomaniak's firewall would still stand in the way.

### Crash reporting manual check

Crashlytics is configured by Gradle, manifest and a platform class, so it is checked by hand before a release
that touches it. The app has no test-crash button by design; the crash lives in a scratch commit
that never leaves the machine.

1. On a scratch branch, add a temporary crash, for example `error("Crashlytics check")` in a click
   handler (e.g. the Settings version line), and a temporary ANR: `Thread.sleep(10_000)` on the main
   thread in another handler (Android reports an ANR after a > 5 s block on input). Commit it.
2. Build and install a release with network access, so the mapping is uploaded:
   `./gradlew :androidApp:assembleRelease`. The build has no signing config, so sign
   `androidApp/build/outputs/apk/release/androidApp-release-unsigned.apk` with `apksigner` (any local key)
   and `adb install` the result.
3. Tap the crash handler, reopen the app (reports are sent on the next launch). Within a few minutes
   the [Crashlytics console](https://console.firebase.google.com/) shows the crash for
   `ch.stenzel.tim.polleninfo` with real class and method names, the app version, the device model
   and the Android version. Repeat with the ANR handler, tap again while it blocks, choose *Close
   app*, reopen: the ANR appears too.
4. Opt-out: on a fresh install, Settings → Privacy shows "Send crash reports" on. Switch it off,
   provoke the crash, reopen: nothing new appears. Force-stop and reopen the app: the switch is still
   off. With it off, use Home, All stations, Diary, Alarms and Settings: all work as before. Switch it
   on again, provoke the crash, reopen: it is reported again.
5. Install a debug build of the same commit (`./gradlew :androidApp:assembleDebug`), leave the switch
   on, provoke the crash, reopen: nothing new appears for `ch.stenzel.tim.polleninfo.debug`.
6. Delete the scratch branch; nothing of it is pushed.

## Try the production stack locally

The same `compose.yaml`, with `compose.local.yaml` on top: Caddy serves the API as `localhost` and
the website as `polleninfo.localhost` (redirecting `www.polleninfo.localhost`), with certificates
from its own local CA, and the server runs the image built from this checkout. The website is
mounted from `web/src/site` directly, so an edited page shows on the next request. It runs
in production mode, so it needs a full set of secrets, written to the git-ignored
`deploy/local-secrets/`. Without a real Firebase key, `--fake-fcm-key` writes a well-formed one with
a throw-away RSA key: the server starts, and every push fails and is logged. `--fake-smtp-key`
writes a placeholder SMTP key and `SMTP_USER=local` any login: the server starts, and every reset
email is refused by Brevo and logged without its address. `SMTP_USER` goes with the command like
`SERVER_TAG` — `compose.yaml` requires it while it is read, before `compose.local.yaml` is merged.

```sh
# Ports 80 and 443 must be free; the development database does not conflict with the stack, but
# stop it to check that nothing answers on 5432.
./gradlew :server:installDist
docker build -t polleninfo-server:local server

# The secrets, owned and moded as on the server. Run as root in a throw-away container, so no sudo
# is needed on macOS (Docker Desktop shows bind-mounted files to every uid, so the ownership is only
# enforced on Linux).
docker run --rm -u 0 -v "$PWD/deploy:/deploy" -w /deploy --entrypoint bash postgres:19.0 \
  ./install-secrets.sh --fake-fcm-key --fake-smtp-key local-secrets

export SERVER_TAG=local SMTP_USER=local SECRETS_DIR=./local-secrets
docker compose -f deploy/compose.yaml -f deploy/compose.local.yaml up -d --wait

# Trust Caddy's local CA for curl (or pass -k).
docker compose -f deploy/compose.yaml -f deploy/compose.local.yaml \
  cp caddy:/data/caddy/pki/authorities/local/root.crt /tmp/polleninfo-local-ca.crt
curl -i --cacert /tmp/polleninfo-local-ca.crt https://localhost/health   # OK, with the headers above
curl -i http://localhost/health                                         # 301 to https://localhost/health

# The website (curl resolves *.localhost to this machine).
curl -i --cacert /tmp/polleninfo-local-ca.crt -H 'Accept-Language: fr-CH,fr' \
  https://polleninfo.localhost/                                         # 302 to /fr/, Vary: Accept-Language
curl -I --cacert /tmp/polleninfo-local-ca.crt https://polleninfo.localhost/en/
                                                                        # 200, Content-Security-Policy, no Server
curl -I --cacert /tmp/polleninfo-local-ca.crt https://www.polleninfo.localhost/de/
                                                                        # 301 to https://polleninfo.localhost/de/
curl -I --cacert /tmp/polleninfo-local-ca.crt https://polleninfo.localhost/nothing
                                                                        # 404, the error page
```

Things worth checking there:

```sh
c() { docker compose -f deploy/compose.yaml -f deploy/compose.local.yaml "$@"; }
c ps                                          # ports on caddy only
c logs -f server                              # the server's log
c exec -u postgres postgres sh -c \
  'PGPASSWORD=$(cat /run/secrets/db_app_password) psql -U polleninfo_app -d polleninfo'
                                              # the app login: DML yes, DROP TABLE refused
c down                                        # stop; add -v to drop the database and certificates
```

A browser does not trust Caddy's local CA unless it is imported; the HSTS header then pins
`localhost` to HTTPS in that browser, so prefer `curl`.

## Repository setup

A one-time checklist, applied by hand in the GitHub repository settings, in this order. The git
rules it enforces are in `CLAUDE.md`, "Git workflow": features are squashed into `develop`, releases
are merged from `develop` into `main` with a merge commit, nothing else lands on either branch.

1. **Back-merge `main` into `develop` — before any ruleset.** `main` is ahead of `develop` by
   commits `develop` does not contain; a squash merge carries no history, so without this the first
   release pull request would carry them again. Once the ruleset on `develop` exists, a direct push
   is refused, so this must come first:

   ```bash
   git fetch origin
   git switch develop
   git pull --ff-only origin develop
   git merge origin/main
   git push origin develop
   ```

2. **Ruleset `develop`** (Settings → Rules → Rulesets → New branch ruleset, target branch
   `develop`, enforcement active):
   - Restrict deletions: on.
   - Block force pushes: on.
   - Require a pull request before merging: on, **0** required approvals; allowed merge methods:
     **Squash** only.
   - Require status checks to pass: on, with the checks `Test, build and scan`, `android-tests`,
     `ios-tests`, `web-check` and `store-check`; "Require branches to be up to date before merging": **off**.
3. **Ruleset `main`** (target branch `main`): the same as `develop` — deletions restricted, force
   pushes blocked, pull request required with 0 approvals, the same five required checks, branches
   up to date off — but allowed merge methods: **Merge** only.
4. **Automatically delete head branches:** Settings → General → Pull Requests → on.
5. **Environment `android-release`** (Settings → Environments → New environment):
   - Deployment branches and tags: **Selected branches**, only `main`.
   - Required reviewers: **none** (the job publishes nothing outward; see the secrets rule below).
   - Environment secrets, as described in "Android release signing" below:
     `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`,
     `ANDROID_KEY_PASSWORD`.

A skipped gate (its component did not change) reports success, so a documentation-only pull request
is not blocked by the required checks.

## CI

Five workflows, `.github/workflows/server.yml` (backend), `.github/workflows/android.yml` (Android
app), `.github/workflows/ios.yml` (iPhone app), `.github/workflows/web.yml` (website) and
`.github/workflows/store.yml` (store texts). All run on **every** pull request into `develop`
or `main` and on every push to `develop` or `main`, without a path filter, so their gates always
report and can be required checks. In each, a first job, `changes`, runs the self-test
`.github/scripts/changed-components-test.sh` (below) and then `.github/scripts/changed-components.sh`
on the change: for a pull request everything since its base,
for a push everything since the branch's previous tip (a release pull request is therefore checked
for everything changed since the last release). An unknown or all-zero base counts as "everything
changed". The script is the one place that maps paths to components:

| Paths | server | android | ios | web | store |
| --- | --- | --- | --- | --- | --- |
| `server/`, `deploy/` (the Caddyfile's website blocks included), `.github/workflows/server.yml` | yes | | | | |
| `androidApp/`, `.github/workflows/android.yml` | | yes | | | |
| `iosApp/`, `.github/workflows/ios.yml` | | | yes | | |
| `web/`, `.github/workflows/web.yml` | | | | yes | |
| `store/`, `.github/workflows/store.yml` | | | | | yes |
| `composeApp/` | | yes | yes | | |
| `theme/` (the website's fonts are copies of its fonts) | | yes | yes | yes | |
| `gradle/`, `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `gradlew`, `gradlew.bat`, `buildSrc/`, `.github/actions/`, `.github/scripts/` | yes | yes | yes | yes | yes |
| anything else (`*.md` incl. `composeApp/CLAUDE.md`, `server/CLAUDE.md` and `web/CLAUDE.md`, `.sdd/`, `.claude/`, `.github/dependabot.yml`, …) | | | | | |

**The mapping's self-test**, `.github/scripts/changed-components-test.sh`, builds a throwaway git
repository in a temporary directory (fixed throwaway identity, no commit signing, no hooks), commits
one change per case and compares the script's output with the expected components: one case per
row above, documentation-only changes, mixed changes, and an empty, all-zero or unresolvable base.
It stops at the first mismatch, printing expected and actual. It runs first in every workflow's
`changes` job, so a broken mapping fails every pipeline instead of silently skipping a gate; and
since `.github/scripts/` maps to every component, a change to either script runs every gate. Run it
locally with `.github/scripts/changed-components-test.sh` (plain bash 3.2, so macOS's `/bin/bash`
works).

### Server: `.github/workflows/server.yml`

When `server` is false, the gate `Test, build and scan` is skipped — GitHub counts a skipped job as
passed — and nothing is published. Otherwise the gate runs:

1. `./gradlew :server:test :server:installDist` (the database tests use Testcontainers on the
   runner's Docker),
2. `docker build`,
3. a Trivy scan that fails the run on any **critical** vulnerability with a fix available. It runs
   without the Actions cache (`cache: false`) and downloads its databases on each run: cached, they
   take about 1 GiB per day and pull request, fill the repository's 10 GB cache space and evict
   Gradle's caches,
4. on `main` only, a separate job (after a gate that ran and passed) pushes the scanned image as
   `ghcr.io/timstenzel/polleninfo-server:<commit sha>` and `:latest`. The package stays private.

### Android: `.github/workflows/android.yml`

When `android` is false, the gate `android-tests` (Linux) is skipped and counts as passed. Otherwise
it runs:

1. `./gradlew :composeApp:testAndroidHostTest :composeApp:checkTranslations :androidApp:lintRelease
   :androidApp:assembleDebug :androidApp:assembleRelease -Ppolleninfo.uploadCrashlyticsMapping=false`
   — the app tests, the translation check, Android Lint and both builds; the release build is
   unsigned and uploads no R8 mapping. Lint covers `:androidApp`, `:composeApp` and `:theme` and
   fails on any warning (version checks `NewerVersionAvailable` / `GradleDependency` /
   `AndroidGradlePluginVersion` off, no
   baseline); when the job fails, the lint report is uploaded as the artifact `lint-report`,
2. a check of the merged manifests: `usesCleartextTraffic` / `ACCESS_LOCAL_NETWORK` and
   `firebase_crashlytics_collection_enabled` must appear in the **debug** merged manifest only, so a
   release can never talk to a server unencrypted or ship with crash reporting switched off.

On a push to `main` (a merged release) that changed the app, the job `Android release` runs after
`android-tests` passed, in the environment `android-release` (the only place the signing secrets
exist):

1. checks out the full history (the version code is the commit count), writes the keystore from
   `ANDROID_KEYSTORE_BASE64` into the runner's temporary directory and fails with an error naming
   the secret if any of the four is missing or empty,
2. `./gradlew :androidApp:assembleRelease :androidApp:bundleRelease` — signed, with the R8 mapping
   uploaded to Crashlytics,
3. reads `versionName` / `versionCode` from `./gradlew -q :androidApp:printVersion`,
4. creates a GitHub **prerelease** tagged `android-v<versionName>-<versionCode>` on the pushed commit,
   with generated notes and the files `polleninfo-<versionName>-<versionCode>.apk`, `….aab` and
   `mapping.txt`. A build that came out unsigned fails the job before anything is published.

It is the only job with `contents: write`. A release that changed only the backend creates no Android
release.

Concurrency group `android-<ref>`; a newer push cancels a running pull request run, never a run on
`main`.

### iOS: `.github/workflows/ios.yml`

When `ios` is false, the gate `ios-tests` is skipped and counts as passed. Otherwise it runs on the
macOS runner image `macos-26` with **Xcode 26.6** selected by `xcode-select` (both fixed, so a runner
image update cannot change the build unnoticed):

1. `./gradlew :composeApp:iosSimulatorArm64Test` — the whole shared test suite (`commonTest`) on an
   iOS Simulator, so code or tests that fail only on iOS fail the pull request,
2. `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug -destination
   'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO build`, and the same for `Release` —
   the Xcode wrapper unsigned for the Simulator, catching broken project, configuration, Info.plist,
   asset or build-phase files (the build runs Gradle itself through its "Compile Kotlin" phase).

Nothing is signed or published (TestFlight comes later). The build phase "Upload dSYMs" skips
itself (`CI` is set, and the builds are unsigned), so the workflow needs no Firebase access.

**Xcode version** (chosen 2026-10-22): development uses Xcode 27.0, but GitHub offers it only on the
preview image `xcode-27`; the newest stable combination, `macos-26` with Xcode 26.6 (the image's
default), is pinned instead. The project's format (`objectVersion` 77) opens in both. To raise it,
check the image's README (`actions/runner-images`, `images/macos/`) for the installed Xcode
versions, change `runs-on` and `XCODE_APP` in `ios.yml` together, and record the choice here.

Concurrency group `ios-<ref>`, as for Android.

### Web: `.github/workflows/web.yml`

When `web` is false, the gate `web-check` is skipped and counts as passed. Otherwise it runs
`./gradlew :web:check` on Linux: the website's tests (`web/CLAUDE.md`) — the same pages in every
language, every internal link and asset resolving, no script or inline style, only allowed hosts and
the contact address, every page's language, title, description, alternates and language switch,
links staying in their language, the store badges' state, and fonts equal to `:theme`'s (which is
why `theme/` also runs this gate). Nothing is built or published: the site reaches production with
`deploy/deploy.sh` ("The website"). Concurrency group `web-<ref>`.

### Store: `.github/workflows/store.yml`

When `store` is false, the gate `store-check` is skipped and counts as passed. Otherwise it runs
`./gradlew :store:check` on Linux: the store texts' tests (`store/README.md`) — every listing file
present in the four locales and within its console's limit (code points; Apple's keywords in bytes,
comma-separated without spaces, no repeats), the Play titles, the App Store name, the attribution,
independence and no-medical-advice sentences in every full description, every form present, and
no password or address besides the contact and the review login. Nothing is uploaded: the
maintainer pastes the texts into the consoles. Concurrency group `store-<ref>`.

Rules every workflow in `.github/` follows:

- **One workflow per shipped artifact**, always triggered; which gates run is decided by
  `.github/scripts/changed-components.sh`, never by a `paths` filter. Pull requests into
  `develop` and `main` run the gates; a push to `develop` (a merged pull request) runs them again
  to save their Gradle caches (below); a push to `main` (a merged release) runs them again before
  anything is published. No release-tag triggers, no `workflow_dispatch`.
- **Shared setup** through the composite action `.github/actions/setup-jvm` (JDK 21, Gradle with
  caching and wrapper validation). `gradle/wrapper/gradle-wrapper.jar` is committed for it.
- **One Gradle cache per gate, saved only from `develop`.** `setup-jvm` restores the gate's own
  entry (`cache-name`: `server`, `android`, `ios`, `web`, `store`; key
  `gradle-<os>-<arch>-<gate>-<hash of the build files>`, falling back to the gate's newest entry when
  the build files changed), and the gate's step after its last Gradle command,
  `.github/actions/save-gradle-cache`, saves it — only on a push to the default branch (`develop`)
  and only when the key is new. GitHub lets every pull request and `main` read entries saved on the
  default branch, but an entry saved by a pull request run only by that pull request, and those
  would crowd `develop`'s out of the 10 GB cache space. `setup-gradle`'s own caching is off
  (`cache-provider: external`): its basic provider shares one key between all gates (the first to
  save wins) and saves only on the default branch, which no workflow ran on before, so until
  December 2026 no Gradle cache was ever saved and every gate downloaded everything from Maven
  Central and the Gradle Plugin Portal, failing whenever either hiccuped. A gate whose component
  has not changed on `develop` for 7 days loses its entry to GitHub's eviction; its next pull
  request starts cold, and the merge saves a new one.
- **Least privilege.** The workflow default is `permissions: contents: read`; only a job that
  publishes gets more (`packages: write` for the server's publish job, `contents: write` for the
  Android release job).
- **Every action is pinned by its full commit SHA**, with the version in a trailing comment.
  Dependabot (`.github/dependabot.yml`) updates the pins, the Gradle catalog and the image's base
  weekly.
- **No repository-wide secrets.** The server pipeline needs only the workflow's own
  `GITHUB_TOKEN`. Every other credential is a secret of a **GitHub Environment whose deployment
  branches are limited to `main`**, so no pull request or feature branch can read it (the signing
  key: `android-release`). **Required reviewers only for jobs that publish outward** — store
  uploads (Play service account, App Store Connect key) later; the Android release job publishes
  only to this repository and runs without approval.

## iPhone: developer portal setup

Done once, by hand, by the maintainer at [developer.apple.com](https://developer.apple.com/account)
→ Certificates, Identifiers & Profiles, with the paid team. Push notifications and App Groups need
**explicit** App IDs, so the iPhone app can no longer be signed with the team's wildcard profile or a
free Apple ID ("Personal Team"). Debug and Release are separate apps with their own ids, App
Groups and push environment, so they install side by side and never get each other's pushes.

| What | Debug | Release |
| --- | --- | --- |
| App ID (app) | `ch.stenzel.tim.polleninfo.debug` | `ch.stenzel.tim.polleninfo` |
| App ID (notification extension) | `ch.stenzel.tim.polleninfo.debug.NotificationService` | `ch.stenzel.tim.polleninfo.NotificationService` |
| App Group (both ids of the column) | `group.ch.stenzel.tim.polleninfo.debug` | `group.ch.stenzel.tim.polleninfo` |
| APNs environment (`aps-environment`) | `development` (sandbox) | `production` |

1. **App Groups** → Identifiers → "+" → App Groups: register `group.ch.stenzel.tim.polleninfo`
   (description "PollenInfo") and `group.ch.stenzel.tim.polleninfo.debug` ("PollenInfo debug").
2. **App IDs** → Identifiers → "+" → App IDs → App, *Explicit* Bundle ID, for each of the four ids
   above (descriptions e.g. "PollenInfo", "PollenInfo debug", "PollenInfo notifications",
   "PollenInfo debug notifications"). Capabilities:
   - the two **app** ids: *Push Notifications*, *App Groups* and *Associated Domains* (saving the
     login, see "iPhone: saving passwords"),
   - the two **extension** ids: *App Groups* only (an extension does not register for push).
   Then edit each id → App Groups → *Configure* → tick the group of its column (Debug ids the
   `.debug` group, Release ids the other one).
3. **APNs key** → Keys → "+" → name "PollenInfo APNs", tick *Apple Push Notifications service
   (APNs)*, environment *Sandbox & Production*, team-scoped. Download the `.p8` **once** (Apple
   keeps no copy) and store it with the other secrets of the maintainer, never in the repository.
   Note its **Key ID** and the **Team ID** (Membership details). The key is used by Apple's push
   console for the hand checks and is uploaded to Firebase for the backend's pushes (see
   "iPhone: Firebase setup").
4. **Profiles:** nothing to create by hand. With `DEVELOPMENT_TEAM` in `iosApp/Config/Local.xcconfig`
   (see `Local.xcconfig.example`) and "Automatically manage signing", Xcode creates the explicit
   development profiles for the four ids on the first build for the iPhone, including the
   entitlements from `iosApp/Config/Entitlements/` (`aps-environment` and the App Group from the
   build configuration). An App Store / Ad Hoc profile for Release comes with distribution, later.
5. **Check:** build and run Debug and then Release on the iPhone from Xcode. Both install side by
   side; `codesign -d --entitlements - <built app>` (and the `.appex` inside `PlugIns/`) shows the
   expected `aps-environment` and App Group. Record it in `iosApp/CHECKLIST.md` (rows "Local
   settings, identifiers" and "Side by side, signed").

**Sending a push by hand** (Apple's push console, [icloud.developer.apple.com/dashboard/notifications](https://icloud.developer.apple.com/dashboard/notifications)):
choose the team and the app's bundle id, environment *Development* for Debug, and paste the
**device token** of the install (the Debug build reads it only through a temporary log the
developer adds locally and never commits). Use the payloads of the checklist (`aps` with
`mutable-content: 1`, the fallback `loc-key`s and the data keys at the top level). On an
Apple-silicon Mac, the Simulator gets its own device token and receives such pushes too (checked
2026-12-05 with Xcode 27.0: the iOS 26.2 Simulator did, the iOS 27.0 one got no token); a
`xcrun simctl push` does **not** run the notification extension, so it only shows the fallback
text.

## iPhone: saving passwords

After a registration, log-in or password reset the app asks iOS to save the login for
`polleninfo.ch`. iOS does so only if the website names the app in
`https://polleninfo.ch/.well-known/apple-app-site-association`. Done once, by hand, by the
maintainer, **before** an app with this feature is installed (iOS reads the file at install time):

1. **Capability.** Portal → Identifiers → each of the two **app** ids → tick *Associated Domains* →
   Save. Xcode's automatic signing renews the development profiles at the next build; an App Store
   profile made earlier by hand has to be generated again.
2. **Team ID on the server.** Add `APPLE_TEAM_ID=<Team ID>` (Membership details) to
   `/opt/polleninfo/deploy/.env`. It is no secret — the public file shows it — but it is not
   committed. Without it the file answers `404` and iOS never asks to save.
3. **Deploy** as in "Deploying and rolling back" and restart Caddy (its Caddyfile changed).
4. **Check:**

   ```sh
   curl -si https://polleninfo.ch/.well-known/apple-app-site-association     # 200, application/json, both app ids
   curl -s https://app-site-association.cdn-apple.com/a/v1/polleninfo.ch     # the same, from Apple's cache (may take up to a day)
   ```

   Release reads Apple's cache; Debug reads the website directly (`?mode=developer`) once
   Settings → Developer → *Associated Domains Development* is on. Then reinstall the app and run the
   row "Save the login" of `iosApp/CHECKLIST.md`.

## iPhone: Firebase setup

Done once, by hand, by the maintainer in the [Firebase console](https://console.firebase.google.com/),
project of `androidApp/google-services.json`, after the developer-portal setup above. The backend
keeps one sender for both platforms: every FCM message carries the Android part and an `apns` part
(an alert push whose alert holds only the **names** of the fallback texts), and FCM hands the latter
to Apple with the project's APNs key.

1. **APNs key → Firebase.** Project settings → Cloud Messaging → *Apple app configuration* → for
   each iOS app below, *APNs Authentication Key* → Upload the `.p8` from the portal setup with its
   **Key ID** and the **Team ID**. One key serves both environments (Debug's sandbox and Release's
   production); no APNs certificates.
2. **iOS apps.** Project settings → General → *Add app* → iOS, twice:
   - bundle id `ch.stenzel.tim.polleninfo.debug`, nickname "PollenInfo iOS debug",
   - bundle id `ch.stenzel.tim.polleninfo`, nickname "PollenInfo iOS".
   Leave the App Store ID empty. Skip the console's SDK and code steps: the project already adds the
   SDK (Swift Package Manager) and starts it.
3. **Config files.** Download each app's `GoogleService-Info.plist` and put it at
   `iosApp/Config/Firebase/Debug/GoogleService-Info.plist` and
   `iosApp/Config/Firebase/Release/GoogleService-Info.plist` (committed: they identify the apps, they
   are not secrets; the build phase "Copy Firebase Config" copies the configuration's file into the
   app). Check `BUNDLE_ID` in each file matches its folder. Re-download after changing an app.
4. **Local end-to-end check.** The backend needs a service-account key to send through FCM
   (Project settings → Service accounts → *Generate new private key*, the same kind production uses,
   see "First start"). Keep it outside the repository and start the backend with it:
   `FCM_CREDENTIALS=<path to the key> ./gradlew :server:run`. Without it, pushes are only logged.
   A signed Debug build on an Apple-silicon Mac's Simulator (iOS 26.2 receives real APNs pushes,
   see above) or on the iPhone then gets alarms from the local backend; the checks are the rows
   "Alarms on iPhone" in `iosApp/CHECKLIST.md`.

The push address of an iPhone is its **Firebase Installation ID**, as on Android
(`FirebaseMessagingInstallationIdEnabled` in the app's `Info.plist`); the backend sends it as `fid`.

## iPhone: crash reporting

Release builds of the iPhone app report fatal crashes to the same Firebase project as Android
(Crashlytics through Swift Package Manager; unhandled Kotlin exceptions through CrashKiOS). Rules:
`.claude/rules/push-and-crash.md`, "Crash reporting".

**Console setup** (once, by the maintainer, after "iPhone: Firebase setup"): Firebase console →
*Crashlytics* (Release & Monitor) → choose the app `ch.stenzel.tim.polleninfo` in the app picker
→ *Enable Crashlytics*. The page then waits for the first report; it appears after the manual check
below. The Debug app (`….debug`) needs no setup — it never reports. No new config file and no
secret: the `GoogleService-Info.plist` files already serve Crashlytics.

**Symbol upload.** Every Release build runs the build phase "Upload dSYMs", which sends the app's
dSYM — with the shared Kotlin code's debug information, linked in statically — to Crashlytics, so
both Swift and Kotlin frames are readable; the build log ends the phase with "Successfully uploaded
Crashlytics build event and symbols". A crash whose build's dSYM never arrived shows as
*unprocessed* ("missing dSYM") in the console. The upload needs network — offline it fails the
build — and is skipped:

- offline or for a quick build: `POLLENINFO_UPLOAD_DSYMS = NO` in `iosApp/Config/Local.xcconfig`
  (git-ignored; never in a committed file), or on the command line
  (`xcodebuild … POLLENINFO_UPLOAD_DSYMS=NO build`) — that build's crashes stay unsymbolicated,
- whenever `CI` is set (GitHub Actions sets it), and for unsigned builds (`CODE_SIGNING_ALLOWED=NO`,
  which never reach a phone) — CI needs no Firebase access.

To symbolicate such a build later, upload its dSYM by hand:
`<derived data>/SourcePackages/checkouts/firebase-ios-sdk/Crashlytics/upload-symbols -gsp
iosApp/Config/Firebase/Release/GoogleService-Info.plist -p ios <path to PollenInfo.app.dSYM>`.

**App Store privacy label** (App Store Connect → the app → App Privacy): the whole label is
[`store/forms/app-privacy.md`](../store/forms/app-privacy.md) — fill it in from there, so the label
and this section cannot drift. Its crash part, matching `PrivacyInfo.xcprivacy`:

- *Crash Data*: collected, **not linked** to the user's identity, **not used for tracking**,
  purpose *App Functionality*.
- *Device ID* and *Other Diagnostic Data* (the Firebase Installation ID, see the Firebase packages'
  own manifests; device model, OS and app version with a crash): not linked, not for tracking,
  *App Functionality*.
- The privacy policy (`web/src/site/<lang>/privacy/`, section "Crash reports") names Firebase
  Crashlytics for both platforms: what a report holds (stack trace, device model, OS and app
  version, the Firebase Installation ID), that it goes to Google Firebase, and that it holds no
  location, station, account, email or diary data.

**Manual check** before a release that touches it. The app has no test-crash button by design; the
crashes live in a scratch change that never leaves the machine.

1. On a scratch branch, add a crash in the shared Kotlin code, for example
   `error("Crashlytics check Kotlin")` in a click handler (e.g. the Settings version line), and one
   in Swift, for example a `fatalError("Crashlytics check Swift")` behind a temporary button or a
   second tap target in `PollenInfoApp.swift`. Commit it locally.
2. Build and run **Release** on the iPhone (or the Simulator) from Xcode with network, so the dSYM
   is uploaded (the "Upload dSYMs" phase in the build log ends with "Successfully uploaded
   Crashlytics build event and symbols"). Stop the debugger
   (Xcode catches the crash otherwise), then launch the app from the home screen.
3. Settings shows the *Privacy* section with "Send crash reports" on. Trigger the Kotlin crash,
   reopen the app (reports are sent at the next launch). Within a few minutes the Crashlytics
   console shows the crash for `ch.stenzel.tim.polleninfo` with the Kotlin exception and readable
   Kotlin function names and line numbers. Repeat with the Swift crash: readable Swift frames.
4. Open each report's *Keys*, *Logs* and *Data* tabs: no custom keys, no logs, no user id — only
   the device, the iOS and app version and the installation.
5. Opt-out: switch "Send crash reports" off, trigger a crash, reopen, terminate, reopen again:
   nothing new appears. Switch it on again, crash, reopen: reported again.
6. Build and run **Debug** of the same change, leave the switch on, crash, reopen: nothing appears
   for `ch.stenzel.tim.polleninfo.debug`.
7. Offline build: with `POLLENINFO_UPLOAD_DSYMS = NO` and the network off, a Release build
   succeeds; with `CI=1 xcodebuild …` (network on) the build log says the upload was skipped.
8. Delete the scratch branch; nothing of it is pushed. Record the results in `iosApp/CHECKLIST.md`.

## Android release signing

The release job signs with the maintainer's own keystore (the one Android Studio's signing wizard
uses). `androidApp/build.gradle.kts` signs the release build only when **all four** environment
variables `ANDROID_KEYSTORE_FILE`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` and
`ANDROID_KEY_PASSWORD` are set; otherwise it stays unsigned, so pull requests and local builds need
no key. Android Studio's wizard (Build → Generate Signed App Bundle or APK) injects its own signing
properties and keeps working without them.

The environment `android-release` holds four secrets:

| Secret | Value |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | The keystore file, base64 on one line: `base64 -i upload.jks \| pbcopy` (macOS) or `base64 -w0 upload.jks` (Linux) |
| `ANDROID_KEYSTORE_PASSWORD` | The keystore's password |
| `ANDROID_KEY_ALIAS` | The key's alias |
| `ANDROID_KEY_PASSWORD` | The key's password |

The job writes the keystore to `$RUNNER_TEMP` and passes its path as `ANDROID_KEYSTORE_FILE`.

- **Keep the keystore safe** outside the repository (`*.jks` and `*.keystore` are git-ignored), in a
  password manager with its passwords, plus an offline backup. It becomes the **upload key** once
  Play publishing exists; losing it then means a key reset through Play support, and losing it
  before means every installed release must be uninstalled to install the next one.
- **Signatures differ from Play builds:** with Play App Signing, Play re-signs with its own app
  signing key, so a GitHub-release APK and a Play-delivered build of the same app cannot be
  installed over each other — testers switching between the two must uninstall first.
- **Version code** = `git rev-list --count HEAD`, so every release on `main` is higher than the one
  before; `versionName` in `androidApp/build.gradle.kts` is raised by hand. Pull request checkouts
  are shallow, so their (unsigned) builds get version code 1. The commit count is a
  configuration-cache input: a new commit invalidates the cache entry, which is expected.
- `./gradlew -q :androidApp:printVersion` prints the `versionName=` and `versionCode=` a build
  uses.

## Publishing to Google Play

Done by hand, by the maintainer, in the [Play Console](https://play.google.com/console) with the
personal developer account. Every text, image and answer comes from [`store/`](../store/README.md)
— paste it, never rewrite it in the console, so every update declares the same. A personal account
must run a **closed test with at least 12 testers opted in for 14 days in a row** before it may
apply for production. The app is offered in **Switzerland only**; the closed test is also open in
**North Macedonia**, where the hired testers are. No password, key or account id is written here.

1. **The website is live.** Play asks for the privacy-policy URL and the deletion URL in the first
   forms, so polleninfo.ch must answer first — once, see [Putting the website live](#putting-the-website-live).
2. **Developer account.** Play Console account (personal), identity verified, developer name
   "Tim Stenzel", contact email `app.dev.t3s@gmail.com`, two-step verification on the Google
   account.
3. **Create the app.** *Home* → *Create app*: app name from `store/listing/en-US/play/title.txt`,
   default language **English (United States) – en-US**, **App**, **Free**, accept the declarations
   (developer programme policies, US export laws).
4. **Store settings.** *Grow users* → *Store presence* → *Store settings*: category **Weather**,
   tags and contact details as in
   [`store/forms/other-declarations.md`](../store/forms/other-declarations.md).
5. **Main store listing.** *Grow users* → *Store presence* → *Main store listing*, en-US: app name,
   short and full description from `store/listing/en-US/play/` (field by field as in
   [`store/README.md`](../store/README.md#listing-texts)); graphics from `store/graphics/play/`:
   `icon-512.png` (app icon), `feature-graphic.png` (feature graphic), `en-US/01-home.png` …
   `05-alarm-editor.png` (phone screenshots, in that order). Then *Manage translations* → *Add
   your own translations* → German (de-DE), French (fr-FR), Italian (it-IT), each with its texts
   from `store/listing/<locale>/play/` and its screenshots from `store/graphics/play/<locale>/`.
   Save.
6. **App content.** *Policy* → *App content*, every declaration, each answered from its file in
   [`store/forms/`](../store/README.md#forms):
   1. *Privacy policy*: `https://polleninfo.ch/en/privacy/` (`other-declarations.md`).
   2. *App access*: the review account and the "Google Play" block of
      `store/review/reviewer-notes.md` (`app-access.md`; the password from the password manager).
   3. *Ads*, *Advertising ID*, *Government apps*, *Financial features*, *News apps*:
      `other-declarations.md`.
   4. *Content rating* (IARC questionnaire): `content-rating.md`.
   5. *Target audience and content*: `target-audience.md` (16 and over).
   6. *Data safety*: `data-safety.md`, with the deletion URL
      `https://polleninfo.ch/en/delete-account/` — this includes the crash reports
      (Crashlytics).
   7. *Health apps*: `health-declaration.md`.
7. **Play App Signing, the existing keystore as upload key.** The bundles CI builds are signed with
   the maintainer's own keystore ("Android release signing"). On the first upload (step 9), Play
   offers Play App Signing: keep **"Let Google manage and protect your app signing key"**. Play then
   keeps its own app signing key and the keystore becomes the **upload key**: every later bundle
   must be signed with it (CI does). *Test and release* → *Setup* → *App signing* afterwards shows
   both certificates. Play-delivered installs and the GitHub-release APK no longer install over
   each other (see "Android release signing"); nothing in the app depends on the signing
   certificate's fingerprint.
8. **The build.** The newest release on `main` ("Cutting a release"): from its GitHub prerelease
   `android-v<versionName>-<versionCode>`, download `polleninfo-<versionName>-<versionCode>.aab`
   and `mapping.txt`. Never build a bundle for Play locally — its version code would not match
   `main`'s commit count.
9. **Closed testing track.** *Test and release* → *Testing* → *Closed testing* → *Create track*
   (name e.g. `closed-test`):
   1. *Countries / regions*: add **Switzerland** and **North Macedonia**, nothing else.
   2. *Testers*: *Create email list* "PollenInfo testers" with the testers' Google-account
      addresses (15, for a margin over the 12); feedback channel `app.dev.t3s@gmail.com`.
   3. *Create new release*: upload the `.aab` (this enrols Play App Signing, step 7), release name
      `<versionName> (<versionCode>)`, release notes from `store/listing/<locale>/release-notes.txt`
      in the console's language tags (`<en-US>…</en-US>`, `<de-DE>…</de-DE>`, `<fr-FR>…</fr-FR>`,
      `<it-IT>…</it-IT>`). *Next* → *Save*.
   4. **R8 mapping:** *Test and release* → *App bundle explorer* → the version → *Downloads* →
      *ReTrace mapping file* → upload `mapping.txt`, so Play's crash and ANR reports are readable
      (Crashlytics gets the mapping from the build itself).
   5. *Publishing overview* → *Send changes for review*. The first review takes a few days.
10. **Opt-in link.** Once the release is approved: the track → *Testers* → copy the link under *How
    testers join your test* ("Join on the web") and send it to the testers with a short note (what
    the app does, that winter readings are "None", where to report problems:
    `app.dev.t3s@gmail.com`). A tester opens it with the Google account on the list, accepts, then
    installs PollenInfo from Google Play — with a Play account in Switzerland or North Macedonia.
11. **The 14 days.** The 14 days count from the first day **at least 12 testers are opted in** and
    must run without a break; a tester who leaves the test lowers the count. The dashboard shows
    the progress. Copy [`store/testing/feedback-log.md`](../store/testing/feedback-log.md) to
    `store/testing/feedback-log-<yyyy-mm>.md` on day 1 and fill it in during the test (opt-ins,
    every report, Crashlytics and Play's pre-launch report findings, what changed); testers are
    "T1", "T2", never named. A fix during the test goes out as a normal release on `main` and is
    uploaded to the **same** closed track (step 9.3), which does not restart the 14 days.
12. **Apply for production access.** After day 14: *Dashboard* → *Apply for production*. The
    questionnaire asks about the closed test (how testers were recruited, how engaged they were,
    what they reported), the app (audience, value) and production readiness (what changed, how the
    app was tested). Answer from the feedback log, honestly — the paid testers are named as such.
    Google answers within about 7 days; a refusal says what to improve, then test again.
13. **Production, Switzerland only.** With access granted: *Test and release* → *Production* →
    *Countries / regions* → add **Switzerland** only (North Macedonia stays on the closed track).
    *Create new release* → *Add from library* (the bundle tested in the closed track) or a newer
    one from `main`, release notes as in step 9.3 → *Save* → *Send changes for review*. After
    approval, the listing is public in Switzerland:
    `https://play.google.com/store/apps/details?id=ch.stenzel.tim.polleninfo` (search for it from a
    Swiss Play account; outside Switzerland it says it is not available).
14. **Website badge.** Switch the Play badge to live ([Switching a store badge to live](#switching-a-store-badge-to-live)).

## Publishing to the App Store

Done by hand, by the maintainer, in [App Store Connect](https://appstoreconnect.apple.com/) and
Xcode, with the paid team. Before it: the website is live ([Putting the website live](#putting-the-website-live)),
and "iPhone: developer portal setup", "iPhone: Firebase setup" and "iPhone: crash reporting" are
done. Every text, image and answer comes from [`store/`](../store/README.md). The app is offered in
**Switzerland only**. No password, team id or Apple id is written here.

1. **App record.** *Apps* → *+* → *New App*: platform **iOS**, name from
   `store/listing/en-US/apple/name.txt` ("PollenInfo"), primary language **English (U.S.)**, bundle
   ID **`ch.stenzel.tim.polleninfo`** (the Release id from the developer portal; never the
   `.debug` one), SKU `polleninfo-ios`, user access *Full Access*.
2. **App Information.** Subtitle from `store/listing/en-US/apple/subtitle.txt`; categories,
   content rights and the rest from
   [`store/forms/other-declarations.md`](../store/forms/other-declarations.md). Add the
   localizations **German**, **French** and **Italian** (language menu) with their name and subtitle
   from `store/listing/<locale>/apple/`. If saving a localization says "The app name you entered is
   already being used" even for a name no app could have, reload the page and save again (seen
   with the first release: after a reload the localizations saved).
3. **Age Rating.** *App Information* → *Age Rating* → *Edit*: every answer from
   [`store/forms/content-rating.md`](../store/forms/content-rating.md) (expected 4+); "Made for
   Kids" off ([`store/forms/target-audience.md`](../store/forms/target-audience.md)).
4. **App Privacy.** *App Privacy*: privacy policy URL per localization and the whole label from
   [`store/forms/app-privacy.md`](../store/forms/app-privacy.md) (it matches
   `PrivacyInfo.xcprivacy`, see "iPhone: crash reporting") → *Publish*.
5. **Pricing and Availability.** Price **Free** (USD 0); *Availability* → *Edit* → deselect all,
   select **Switzerland** only. Leave pre-orders off.
6. **The version page** (*iOS App* → `1.0.0`, the `MARKETING_VERSION`), per localization:
   promotional text, description and keywords from `store/listing/<locale>/apple/`, support and
   marketing URLs from `other-declarations.md`, and the five screenshots from
   `store/graphics/apple/<locale>/` (`01-home.png` … `05-alarm-editor.png`) in *Product Page
   Information* → **iPhone with Dynamic Island (medium display)**, in their order, and in its
   *Header and Search Results* tab `header.png` (**Header**) and `search-results.png`
   (**Search Results**) from the same folder. The *App Previews and Screenshots* tab only appears
   in a wide browser window (full screen); in a narrow one the page shows just the header and
   search-results tab and the large-display sizes under *View All Sizes in Media Manager*. Once, for
   every localization: copyright from `other-declarations.md`. *What's New* exists only from the
   second version on (then: `release-notes.txt`). *Version Release*: **Manually release this
   version**.
7. **Archive and upload.** On a clean checkout of the release commit on `main` ("Cutting a
   release"), with `DEVELOPMENT_TEAM` in `iosApp/Config/Local.xcconfig`, no
   `POLLENINFO_UPLOAD_DSYMS = NO` in it, and the network on (the Release archive uploads its dSYM to
   Crashlytics):
   1. Check that `MARKETING_VERSION` (`iosApp/Config/Base.xcconfig`) equals `appVersionName` in
      `androidApp/build.gradle.kts`.
   2. Open `iosApp/iosApp.xcodeproj` in Xcode, scheme **iosApp**, destination **Any iOS Device
      (arm64)**, *Product* → *Archive* (Release). The build number is the commit count ("Stamp Build
      Number"), so every upload needs a new commit — an archive of the same commit is refused as a
      duplicate.
   3. *Organizer* → the archive → *Distribute App* → **App Store Connect** → *Upload*, automatic
      signing (Xcode creates the distribution certificate and the App Store profiles of the app and
      its notification extension) → *Upload*.
   4. Close Xcode and check `git status` is clean (Xcode may rewrite the project file).
   App Store Connect processes the build (an email says when). It asks no export-compliance
   question: `ITSAppUsesNonExemptEncryption` is `false` in the app's `Info.plist`.
8. **TestFlight.** *TestFlight* → *Internal Testing* → *+* group "Internal" with the maintainer →
   add the build. Install it with the TestFlight app on the iPhone and check: Home and All
   stations load from `https://api.polleninfo.ch`, an alarm's daily report arrives (production
   APNs), the review account logs in and the Diary shows its answers, Settings → "Privacy policy"
   opens the website. External testers are not needed.
9. **Review information.** The version page → *App Review Information*: sign-in required, the
   review account and the "App Store" block of `store/review/reviewer-notes.md` as notes, contact
   details — all from [`store/forms/app-access.md`](../store/forms/app-access.md) (the password
   from the password manager). Before the first submission, the review account has a few diary
   answers.
10. **Submit.** The version page → *Build* → *Add Build* → the TestFlight-checked build → *Save* →
    *Add for Review* → *Submit to App Review*. The review usually takes one to two days; answer
    questions in the *App Review* messages, and after a rejection fix it, upload a new build (step
    7) and submit again.
11. **Release.** Status *Pending Developer Release* → *Release This Version*. The app appears in the
    Swiss App Store; its address is `https://apps.apple.com/ch/app/id<Apple ID>`, the **Apple ID**
    (digits) from *App Information* → *General Information*.
12. **Website badge.** Switch the App Store badge to live ([Switching a store badge to live](#switching-a-store-badge-to-live)).

## Cutting a release

1. Through a feature pull request into `develop`: optionally raise `versionName` in
   `androidApp/build.gradle.kts` and, to the same value, `MARKETING_VERSION` in
   `iosApp/Config/Base.xcconfig` (the build numbers rise by themselves); and, if the app changed,
   write the release notes in `store/listing/<locale>/release-notes.txt`, English first, all four
   locales (`./gradlew :store:check` checks the length). Store texts, forms or graphics that changed
   go into the same kind of pull request.
2. Open a pull request `develop` → `main` titled `release: <versionName>`; its gates cover everything
   changed since the last release.
3. When the gates pass, merge it with a **merge commit** (the only method the `main` ruleset allows).
4. Check the push run on `main`: if the app changed, a GitHub prerelease
   `android-v<versionName>-<versionCode>` with the APK, the bundle and `mapping.txt`; if the backend
   changed, the image `ghcr.io/timstenzel/polleninfo-server:<merge commit sha>`.
5. Deploy the backend with `deploy/deploy.sh <merge commit sha>` (see "Deploying and rolling back").
   Deploy before the store uploads when the new app needs the new backend.
6. **Google Play upload** (if the app changed): in the Play Console, *Production* (or the closed
   track while the closed test runs) → *Create new release* → upload the prerelease's `.aab`, release
   notes pasted from `store/listing/<locale>/release-notes.txt` in the language tags, `mapping.txt`
   in the *App bundle explorer*, then *Send changes for review* — as in steps 9.3 to 9.5 and 13 of
   "Publishing to Google Play".
7. **App Store upload** (if the app changed): archive the merge commit in Xcode and upload it, check
   it in TestFlight, then *+ Version* `<versionName>` on the app's page, *What's New* pasted from
   `store/listing/<locale>/release-notes.txt` per localization, the build selected, *Submit to App
   Review* and, once approved, *Release This Version* — as in steps 7 to 11 of "Publishing to the
   App Store".
8. If listing texts, graphics or forms changed in the release, paste them into both consoles with
   the uploads (`store/README.md` says where each goes). A change to the app's data goes into the
   privacy policy, *Data safety* and *App Privacy* together.
