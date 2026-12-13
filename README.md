# PollenInfo

Swiss pollen levels per measuring station, on Android and iOS — with daily reports and threshold
alarms as push notifications, and a diary that sets how you felt against the pollen in the air.

PollenInfo is a [Compose Multiplatform](https://www.jetbrains.com/compose-multiplatform/) app and a
[Ktor](https://ktor.io/) backend. The backend is the only part that talks to the
[MeteoSwiss open pollen data](https://opendatadocs.meteoswiss.ch/a-data-groundbased/a7-pollen-stations);
the apps speak only to our own REST API at `https://api.polleninfo.ch`. The website
**`https://polleninfo.ch`** (in English, German, French and Italian) introduces the app; it is
served by the same machine and sets no cookies, runs no script and loads nothing from other sites.

> Source: MeteoSwiss. PollenInfo is independent and not affiliated with or endorsed by MeteoSwiss.

---

## Contents

- [Features](#features)
- [Architecture](#architecture)
- [Tech stack](#tech-stack)
- [Getting started](#getting-started)
- [Testing](#testing)
- [CI](#ci)
- [Deployment](#deployment)
- [Further reading](#further-reading)

---

## Features

The app has five tabs:

| Tab | What it does |
| --- | --- |
| **Home** | The current reading of your station: the worst severity as a large word in a half-circle gauge, which pollen type drives it, and a tile per pollen type (level, concentration, bar), how old the reading is (with a clear warning once it is three hours old or more), pull-to-refresh, and once a day the question *"How do you feel today?"* |
| **All stations** | All 15 Swiss stations at a glance: a map of Switzerland with one coloured dot per station and a list that fills in station by station. Tap a dot or a row to see that station's full reading. |
| **Diary** | Your answers to *"How do you feel today?"* drawn against the daily pollen levels of a station you choose, over the last week, month or year — one line per pollen type, filterable. Needs an account. |
| **Alarms** | Up to ten alarms per install, each either a **daily report** (e.g. "at 08:00, Mon–Fri") or a **threshold alert** (e.g. "between 07:00 and 21:00, when birch or grasses reach High"). Delivered as push notifications on Android and iPhone. |
| **Settings** | Default station, account (log in, log out, delete), language, Impressum, data-source attribution and version. |

And throughout:

- **Seven pollen types** — alder, birch, hazel, beech, ash, oak and grasses — classified into five
  severities (*None, Low, Moderate, High, Very high*) by per-species thresholds that live in the
  backend.
- **Four languages** — English, German (Swiss Standard German), French and Italian, switchable
  in-app. Push notifications are worded on the phone, in the app's language.
- **Nearest station** — onboarding and the station picker can propose the closest station from a
  coarse location fix; the coordinates never leave the device.
- **Accounts without tracking** — email and password only, used for nothing but logging in (and for
  a forgotten password: a six-digit code by email, in the app's language, resets it and logs every
  other phone out). Readings, All stations and alarms need no account; alarms belong to the install,
  anonymously.
- **Meadow design** — the app's own natural palette (cream, sage, forest green, pollen gold) in a
  light and a dark theme that follow the phone's setting, the same on Android and iOS: serif titles
  inside the content instead of a top bar, a frosted-glass tab bar the content scrolls behind,
  skeletons while loading and illustrated cards for errors.
- **Accessibility** — every severity is a word as well as a colour, colour palettes are checked for
  contrast in light and dark mode, and charts and maps have spoken descriptions.

---

## Architecture

```mermaid
flowchart LR
    subgraph Phone
        app["composeApp<br/>(Android + iOS)"]
    end
    browser["Browser"]

    subgraph Backend["Backend (VPS, Docker Compose)"]
        caddy["Caddy<br/>HTTPS · website"]
        server["server<br/>Ktor / JVM<br/>cache · scheduler"]
        db[("PostgreSQL")]
    end

    meteo["MeteoSwiss OGD<br/>pollen CSV"]
    fcm["Firebase Cloud<br/>Messaging"]

    app -- "REST / JSON<br/>api.polleninfo.ch" --> caddy --> server
    browser -- "polleninfo.ch<br/>static pages" --> caddy
    server --> db
    server -- "on demand,<br/>cached" --> meteo
    server -- "FCM HTTP v1<br/>(data, no text)" --> fcm -- "push (APNs on iPhone)" --> app
```

### The backend owns all upstream contact

Fetching, CSV parsing (ISO-8859-1, `;`-separated), station metadata and severity classification
live in `:server`. The apps never call MeteoSwiss and never classify a concentration — they render
what the server computed.

- **On demand, cached.** A station's current-day file is fetched only when someone asks for that
  station and the server has no reading younger than **30 minutes**. Any number of users looking
  at one station cost one upstream request per period; simultaneous first requests share a single
  fetch. The Diary's daily history is a second cache on the same terms (3 h for the current year,
  24 h for earlier years).
- **Honest through outages.** If MeteoSwiss fails, the last good reading is served with its
  **original** timestamp, and the app's stale-reading warning makes its age visible.
- **One timer: the alarm scheduler.** Once a minute it reads a station only if an enabled alarm
  needs it — a daily report due that minute or a threshold window that is open — through the same
  cache. Missed minutes are caught up for two minutes after a restart, never longer; each pollen
  type alerts at most once per alarm per Swiss day.
- **"What happened", not text.** Pushes are FCM messages carrying data (kind, station, levels); the
  app words them in the user's language — Android's messaging service, the iPhone's notification
  extension. The iPhone part names only the fallback text shown if the wording cannot run.

### Modules

| Module | Type | Contains |
| --- | --- | --- |
| [`androidApp`](androidApp) | Android application | The APK: `MainActivity`, the manifest, icons, build types and the backend address per build, Firebase config, Crashlytics mapping upload, R8 rules |
| [`composeApp`](composeApp) | KMP library (Android, iOS) | All app code: UI, ViewModels, repositories, REST client, push service, platform actuals, all app tests |
| [`theme`](theme) | KMP library (Android, iOS) | The Meadow theme: colour schemes, extended colours, bundled fonts and type scale, shapes, plus the severity, species and map palettes |
| [`server`](server) | Kotlin/JVM (Ktor + Netty) | REST API, station / species / threshold domain, MeteoSwiss fetching, alarm scheduler, accounts and diary, PostgreSQL store |
| [`web`](web) | Kotlin/JVM, tests only | The website `polleninfo.ch`: hand-written pages in four languages (`src/site/`, served as they are by Caddy) and the tests that check them; later the browser host of a web version of the app |
| [`store`](store) | Kotlin/JVM, tests only | What goes into Google Play and the App Store besides the build: listing texts in four locales, the questionnaire answers (data safety, privacy label, ratings, audience, health, app access), reviewer notes and the closed test's feedback log, with the tests that check them against the consoles' limits ([`store/README.md`](store/README.md)) |

### Inside the app

Each feature in `composeApp` is a vertical slice — `data/` (API service, DTOs, mapper, repository)
→ `domain/` (models, repository interface, use cases) → `presentation/` (screen, ViewModel, UI
state). Code shared by several features moves into `core/` with the same layering.

- **Unidirectional state:** one sealed `UiState` per screen (`Loading` / `Content` / `Error`),
  exposed as a single `StateFlow`; one-shot actions such as navigation are events on a `Channel`.
- **Errors never escape the data layer:** repositories return a `Result`, and screens show an
  `AppError` worded from string resources — never an exception message.
- **Koin** for dependency injection, **type-safe Compose Navigation** for routes, **DataStore** for
  the few things the phone remembers (selected station, device token, login).

### Inside the server

```
server/src/main/kotlin/ch/stenzel/tim/polleninfo/server/
├── config/    environment → ServerConfig, every problem reported at once
├── plugins/   serialization, logging, security (rate limits, body limit), auth, routing
├── pollen/    domain enums & thresholds, upstream fetch + CSV parser, TTL cache, history
├── alarm/     devices & alarms, scheduler, pure alarm rules, FCM sender
├── account/   validation, Argon2id hashing, sessions, diary, password reset and its email texts
└── email/     SMTP sender (Brevo in production), logging stand-in for development
```

- **Security:** two bearer-token schemes (anonymous device tokens for alarms, session tokens for
  accounts), only SHA-256 hashes stored; per-address and per-principal rate limits; 16 KB body limit;
  no token, email or body ever logged.
- **Persistence:** PostgreSQL 19 through Exposed, schema owned by Flyway migrations
  ([`db/migration`](server/src/main/resources/db/migration)). The server runs as a role that can
  read and write rows but cannot create, alter or drop a table.

### REST API at a glance

| Path | Purpose |
| --- | --- |
| `GET /health` | Liveness |
| `GET /pollen/stations`, `/pollen/stations/{abbr}` | Station list and metadata |
| `GET /pollen/stations/{abbr}/measurements` | Latest reading, classified |
| `GET /pollen/stations/{abbr}/history?range=week\|month\|year` | Daily means, classified |
| `GET /pollen/species`, `/pollen/thresholds` | Vocabulary and severity bands |
| `POST /devices`, `/devices/me/…` | Anonymous device registration, push address, alarms (CRUD) |
| `POST /users`, `/users/session`, `/users/me/…` | Accounts, sessions, account deletion, diary |

The full contract, with every status code, is in [`server/CLAUDE.md`](server/CLAUDE.md#rest-api).

---

## Tech stack

| Area | Choice |
| --- | --- |
| Language | Kotlin 2.4 |
| App UI | Compose Multiplatform 1.13, Material 3 1.13 with the own "Meadow" theme (no dynamic colour); bundled fonts Fraunces and Plus Jakarta Sans (SIL Open Font License) |
| App plumbing | Ktor Client, Koin, kotlinx.serialization, kotlinx-datetime, DataStore, Navigation Compose |
| Android | AGP 9.5, minSdk 26, compileSdk 37.1, targetSdk 37, Firebase Cloud Messaging, Firebase Crashlytics (release builds only), Credential Manager |
| iPhone | SwiftUI host, Firebase Messaging and Crashlytics (Swift Package Manager; release builds only report), CrashKiOS for Kotlin crashes, a notification service extension |
| Server | Ktor 3.6 on Netty, Exposed, HikariCP, Flyway, Bouncy Castle (Argon2id), Logback |
| Database | PostgreSQL 19 |
| Infrastructure | Docker Compose, Caddy, GitHub Actions, GHCR, Trivy, Dependabot |
| Tests | `kotlin.test`, coroutines-test, Ktor `MockEngine` / test host, Testcontainers |

---

## Getting started

### Prerequisites

- JDK 21 (Android Studio's bundled JBR works)
- Android SDK (Android Studio)
- Docker — Docker Desktop, OrbStack or Colima — for the development database and the server tests
- Full Xcode only for the iPhone app and the iOS tests

### Run the backend

```sh
docker compose -f deploy/compose.dev.yaml up -d   # PostgreSQL with the development roles
./gradlew :server:run                             # http://localhost:8080
curl http://localhost:8080/health                 # OK
```

No environment variables are needed: the development defaults match
[`deploy/compose.dev.yaml`](deploy/compose.dev.yaml) and its committed development passwords in
[`deploy/dev-secrets`](deploy/dev-secrets). Without `FCM_CREDENTIALS`, pushes are logged instead of
sent; without `SMTP_HOST`, password-reset emails are logged (subject with the code, never the
address) instead of sent. Reset the database with `docker compose -f deploy/compose.dev.yaml down -v`.

For store screenshots, `POLLENINFO_DEMO=true ./gradlew :server:run` serves a generated spring day
and a year of seasonal history instead of MeteoSwiss's data, and `deploy/demo/seed-demo.sh` adds a
demo account with a year of diary answers — development only (production refuses to start with the
switch set); the procedure is in [`store/README.md`](store/README.md#capturing-the-screenshots).

### Run the Android app

```sh
./gradlew :androidApp:assembleDebug
```

A debug build talks to `http://10.0.2.2:8080` — the emulator's alias for your machine. To point it
elsewhere, pass `-Ppolleninfo.apiBaseUrl=https://api.polleninfo.ch` (or set it in
`~/.gradle/gradle.properties`). A release build always uses `https://api.polleninfo.ch`.

A release build reports fatal crashes and ANRs to Firebase Crashlytics (debug builds never do) and
uploads its R8 mapping so the stack traces are readable. That upload needs network access; for an
offline or quick local release pass `-Ppolleninfo.uploadCrashlyticsMapping=false` and accept that
its crashes stay obfuscated. The manual end-to-end check is in
[`deploy/README.md`](deploy/README.md#crash-reporting-manual-check).

On an **Android 17 (API 37)** emulator, grant local-network access after each fresh install, or
every request times out:

```sh
adb shell pm grant ch.stenzel.tim.polleninfo.debug android.permission.ACCESS_LOCAL_NETWORK
```

### iOS

Open [`iosApp/iosApp.xcodeproj`](iosApp) in Xcode and run the `iosApp` scheme on an iPhone
Simulator; the build compiles the shared Kotlin code itself. Debug ("PollenInfo (debug)") talks to
`http://localhost:8080`, Release ("PollenInfo") always to `https://api.polleninfo.ch`.

**On your own iPhone:**

1. Add your Apple ID in Xcode → Settings → Accounts.
2. Copy [`iosApp/Config/Local.xcconfig.example`](iosApp/Config/Local.xcconfig.example) to
   `iosApp/Config/Local.xcconfig` (git-ignored) and set the team ID. Push notifications and the
   App Group need the explicit App IDs of the maintainer's paid team
   ([`deploy/README.md`](deploy/README.md#iphone-developer-portal-setup)); a free Apple ID
   ("Personal Team") can no longer sign the app.
3. For the debug build against your Mac, set `API_BASE_URL` there to the Mac's address in the same
   Wi-Fi (e.g. `http:/$()/192.168.1.20:8080`) and run `./gradlew :server:run`. Release ignores it.
4. Connect the iPhone, turn on Developer Mode (Settings → Privacy & Security), pick it as the run
   destination and run. The first time, trust your developer profile under Settings → General →
   VPN & Device Management.

A Release build reports fatal crashes — Swift and shared Kotlin code — to Firebase Crashlytics
(Debug builds never do; Settings → Privacy switches it off) and uploads its dSYM so the stack traces
are readable. That upload needs network access; for an offline or quick Release set
`POLLENINFO_UPLOAD_DSYMS = NO` in `Local.xcconfig`. CI and unsigned builds skip it. Setup and the
manual check: [`deploy/README.md`](deploy/README.md#iphone-crash-reporting).

A development install expires after a year; run it from Xcode again. The `Info.plist` keys, build configurations and build phases are described in
[`.claude/rules/ios-wrapper.md`](.claude/rules/ios-wrapper.md#ios-wrapper-configuration). The iPhone-only behaviour no automated test
reaches is checked by hand with [`iosApp/CHECKLIST.md`](iosApp/CHECKLIST.md), on the Simulator and
on a real iPhone.

---

## Testing

| What | Command |
| --- | --- |
| App unit tests (JVM, fast) | `./gradlew :composeApp:testAndroidHostTest` |
| Server tests (needs Docker) | `./gradlew :server:test` |
| Both | `./gradlew :composeApp:testAndroidHostTest :server:test` |
| iOS sources compile | `./gradlew :composeApp:compileTestKotlinIosSimulatorArm64` |
| Translations complete | `./gradlew :composeApp:checkTranslations` |
| Android Lint, warnings fail | `./gradlew :androidApp:lintRelease` |
| Website checks | `./gradlew :web:check` |
| Store texts checks | `./gradlew :store:check` |

- App tests live in `commonTest` only, so they run on every target. Repositories are tested through
  a real `HttpClient` on Ktor's `MockEngine`; ViewModels under virtual time with hand-written fakes —
  no mocking framework.
- Server database tests run against a real PostgreSQL 19 in Testcontainers, initialised with the
  same role script as production.
- No test ever contacts MeteoSwiss: the parser is checked against verbatim downloads of all 15
  stations' files in `server/src/test/resources/fixtures/`.
- The website's tests ([`web/CLAUDE.md`](web/CLAUDE.md)) read every page: the same pages in every
  language, every link and asset resolving, no script or inline style, only allowed hosts, every
  page's language, title and alternates, the store badges' state, and fonts equal to `:theme`'s.
- The store texts' tests ([`store/README.md`](store/README.md)) read every listing file: present in
  all four locales, within its console's limit (code points; Apple's keywords in bytes, without a
  space after a comma), the store titles and the required sentences, every form present, and no
  password or stray address.

---

## CI

CI is GitHub Actions, one workflow per shipped artifact: the backend's
[`.github/workflows/server.yml`](.github/workflows/server.yml) (below), the Android app's
[`.github/workflows/android.yml`](.github/workflows/android.yml), whose gate `android-tests` runs the
app tests, the translation check, Android Lint, a debug and an unsigned release build, and checks that cleartext,
local-network access and "crash reports off" exist only in the debug build, and the iPhone app's
[`.github/workflows/ios.yml`](.github/workflows/ios.yml), whose gate `ios-tests` runs the shared
tests on an iOS Simulator and builds the Xcode wrapper unsigned in Debug and Release (pinned macOS
runner and Xcode), and the website's [`.github/workflows/web.yml`](.github/workflows/web.yml),
whose gate `web-check` runs `:web:check`, and the store texts' [`.github/workflows/store.yml`](.github/workflows/store.yml),
whose gate `store-check` runs `:store:check`. All five run on every pull request into `develop` or
`main` and every push to `develop` or `main` (on `develop` the gates run again to save each gate's
Gradle cache for the next pull requests); `.github/scripts/changed-components.sh` decides which gates
actually run, and its self-test `changed-components-test.sh` runs first in every workflow. Required
checks: `Test, build and scan`, `android-tests`, `ios-tests`, `web-check`, `store-check`
([CI](deploy/README.md#ci)). A push to `main` that changed the app also builds a **signed**
APK and app bundle (version code = commit count) and publishes them with the R8 mapping as a GitHub
prerelease `android-v<versionName>-<versionCode>` ([signing](deploy/README.md#android-release-signing),
[cutting a release](deploy/README.md#cutting-a-release)). Publishing in the stores is manual: the
maintainer uploads that bundle to Google Play and archives and uploads the iPhone app from Xcode,
with the texts, graphics and answers from [`store/`](store/README.md), following
[Publishing to Google Play](deploy/README.md#publishing-to-google-play) and
[Publishing to the App Store](deploy/README.md#publishing-to-the-app-store); automatic uploads are
not built yet.

```mermaid
flowchart LR
    pr["Pull request / push to main<br/>(server/, gradle/, deploy/, …)"]
    test["Gradle<br/>:server:test<br/>:server:installDist"]
    build["docker build"]
    scan["Trivy scan<br/>fail on fixable CRITICAL"]
    publish["Push to GHCR<br/>:&lt;sha&gt; and :latest"]

    pr --> test --> build --> scan
    scan -- "main only" --> publish
```

1. **Test and package** — `./gradlew :server:test :server:installDist`, with the database tests on
   the runner's Docker.
2. **Build** the container image (a pinned Eclipse Temurin 21 JRE, non-root uid 10001, no secrets,
   no test classes).
3. **Scan** it with Trivy; any critical vulnerability with a fix available fails the run.
4. **Publish** — on `main` only, a separate job with `packages: write` pushes *exactly the scanned
   image* to `ghcr.io/timstenzel/polleninfo-server:<commit sha>` and `:latest` (private package).

Ground rules for every workflow:

- **Least privilege** — `contents: read` by default; only the publishing jobs get more.
- **Every action pinned by full commit SHA**, shared JDK/Gradle setup in the composite action
  [`.github/actions/setup-jvm`](.github/actions/setup-jvm) (with Gradle wrapper validation).
- **Dependabot** ([`.github/dependabot.yml`](.github/dependabot.yml)) proposes weekly updates for the
  Gradle catalog, the image's base, the action pins and the Caddy / Postgres tags in `deploy/`.
- **No repository-wide secrets** — the signing key lives in the GitHub Environment
  `android-release`, usable only from `main`; store credentials (Play, TestFlight, later) will
  additionally need required reviewers.

Details: [deploy/README.md → CI](deploy/README.md#ci).

---

## Deployment

The production backend runs at **`https://api.polleninfo.ch`** on a single Infomaniak VPS (Ubuntu
26.04), as a Docker Compose stack; its Caddy also serves the website **`https://polleninfo.ch`**. Everything needed to run it is versioned in
[`deploy/`](deploy), and **[`deploy/README.md`](deploy/README.md) is the runbook.**

### The stack

```mermaid
flowchart LR
    internet(("Internet"))
    subgraph edge["network: edge"]
        caddy["caddy<br/>:80 :443 (only published ports)<br/>HTTPS · HSTS · 16 KB body limit<br/>website files (site/, read-only)"]
        server["server<br/>ghcr.io/…/polleninfo-server:SERVER_TAG<br/>read-only root"]
    end
    subgraph dbnet["network: db (internal, no route out)"]
        postgres[("postgres:19.0<br/>volume pgdata")]
    end
    internet --> caddy --> server --> postgres
```

| File | Purpose |
| --- | --- |
| [`deploy/compose.yaml`](deploy/compose.yaml) | The production stack: `caddy`, `server`, `postgres` — memory limits, `no-new-privileges`, rotated logs, `restart: unless-stopped` |
| [`deploy/caddy/Caddyfile`](deploy/caddy/Caddyfile) | Reverse proxy for the API, the website (static files, Content-Security-Policy, language redirect on `/`, `www` → apex), automatic certificates, security headers, timeouts, no access log |
| [`deploy/postgres/`](deploy/postgres) | The role script shared by development, tests and production, and the production `pg_hba.conf` |
| [`deploy/provision.sh`](deploy/provision.sh) | One-time, idempotent hardening of a fresh VPS (operator account, key-only SSH, `ufw`, fail2ban, unattended upgrades, Docker, swap) |
| [`deploy/install-secrets.sh`](deploy/install-secrets.sh) | Lays out the secret files with the right owner and mode `0400`; generates database passwords on the server |
| [`deploy/deploy.sh`](deploy/deploy.sh) | Deploys (or rolls back) a given image tag, and copies the website |
| [`deploy/compose.local.yaml`](deploy/compose.local.yaml) | Overlay to try the production stack on `https://localhost` (website: `https://polleninfo.localhost`) |
| [`deploy/compose.dev.yaml`](deploy/compose.dev.yaml) | The development database |
| [`deploy/secrets.example/`](deploy/secrets.example), [`deploy/.env.example`](deploy/.env.example) | Placeholders showing the layout of secrets and settings |

Security principles: **only Caddy publishes ports** (Docker's iptables rules would bypass `ufw`),
**secrets are files, never environment variables and never committed**, and the database is
reachable only from the server's internal network.

### From commit to production

1. Merge to `main` → CI tests, scans and publishes `polleninfo-server:<sha>`.
2. From a clean checkout, deploy that commit:

   ```sh
   deploy/deploy.sh <full commit sha>
   ```

   It copies the stack files and the website (`web/src/site`) to `/opt/polleninfo/deploy` on the
   VPS, sets `SERVER_TAG`, pulls the image, restarts the server, waits for `/health`, checks the
   website and prints the tag it replaced.
3. **Rollback** is the same command with the previous tag. A change to the website alone goes live
   with the tag already running ([the website](deploy/README.md#the-website)).

Shutdown is graceful: running requests get a short grace period, and a running alarm-scheduler tick
is allowed to finish, so a deploy never cuts a minute's notifications in half. Schema changes are
always new Flyway migrations — an applied one is never edited.

The runbook covers the rest step by step:
[building the image](deploy/README.md#build-and-run-the-server-image-locally) ·
[the stack](deploy/README.md#the-production-stack) ·
[secrets](deploy/README.md#secrets) ·
[DNS](deploy/README.md#dns-at-hostpoint) ·
[the website](deploy/README.md#the-website) ·
[provisioning](deploy/README.md#provisioning) ·
[first start](deploy/README.md#first-start) ·
[deploying and rolling back](deploy/README.md#deploying-and-rolling-back) ·
[backups](deploy/README.md#backups) ·
[looking into the database](deploy/README.md#looking-into-the-database) ·
[trying it locally](deploy/README.md#try-the-production-stack-locally).

---

## Further reading

- [`CLAUDE.md`](CLAUDE.md) — the implementation guide: core rules, commands, git workflow and where
  the rest lives: [`composeApp/CLAUDE.md`](composeApp/CLAUDE.md) (app conventions),
  [`server/CLAUDE.md`](server/CLAUDE.md) (REST API contract, server rules),
  [`web/CLAUDE.md`](web/CLAUDE.md) (the website's rules), `.claude/rules/`
  (path-scoped topics) and `.claude/skills/` (step-by-step procedures).
- [`deploy/README.md`](deploy/README.md) — the operations runbook.
- [MeteoSwiss pollen open data documentation](https://opendatadocs.meteoswiss.ch/a-data-groundbased/a7-pollen-stations)
