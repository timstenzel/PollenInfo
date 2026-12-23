# PollenInfo

Compose Multiplatform (Android + iOS) app for Swiss pollen levels per station, plus a Ktor backend
that owns all contact with MeteoSwiss, and the website polleninfo.ch. Features, architecture
overview, tech stack, getting started, CI and deployment overview: **`README.md`**. Operations
runbook: **`deploy/README.md`**. This file holds the rules for every task; the rules for one area
live beside it (see [Where the other rules live](#where-the-other-rules-live)).

## Core rules

- **The apps never call MeteoSwiss and never classify a concentration.** Fetching, CSV parsing,
  station metadata and severity thresholds live in `:server`; apps render the severity it computes
  (and may read `GET /pollen/thresholds` to label UI).
- **On-demand fetching, 30-minute cache** (`MeasurementService.CACHE_TTL`) per station; simultaneous
  first requests share one fetch. No cold-start poll. The only timer is the alarm scheduler, which
  reads through the **same** `MeasurementService`.
- **Stale on failure:** a failed fetch serves the last good reading with its **original**
  `measuredAt` (never re-stamped); with none, `502`. No max age on the server — the app's stale
  warning (`STALE_AFTER`, 3 h) is the counterpart. **Keep the two together**; the server's
  `READING_STALE_AFTER` must equal the app's `STALE_AFTER`.
- **History cache** (`HistoryService`): `d_recent` 3 h (`RECENT_TTL`), `d_historical` 24 h
  (`HISTORICAL_TTL`), same stale rule; the scheduler does not use it.
- **The diary lives in the account on the backend**; the phone keeps no copy and no offline queue.
  Readings, All stations and alarms need no account; alarms belong to the anonymous install.
- **Push sends what happened, not text**: FCM messages carry data only, worded on the device —
  Android's messaging service, the iPhone's notification extension. The one exception is the iOS
  block's fallback text **key names** (`title-loc-key`, `loc-key`), never wording. Push only: the
  password-reset **email** cannot be worded on a phone, so the server words it (`:server`'s
  `ResetEmailTemplates`, en/de/fr/it) in the language the app sends.

### Modules

`:androidApp` (APK: `MainActivity`, `PollenInfoApplication`, manifest, icons, `app_name`, locale
config, debug manifest, `BuildConfig.API_BASE_URL`, `google-services.json`, R8 rules) ·
`:composeApp` (KMP library: all app code and all app tests) · `:theme` (KMP library: Material 3
theme and palettes) · `:server` (Ktor/Netty, PostgreSQL) · `:web` (the website polleninfo.ch:
static pages in `web/src/site`, served by the stack's Caddy, plus their tests; no main code) ·
`:store` (the store texts and questionnaire answers for Google Play and the App Store, pasted into
the consoles by hand, plus their tests; no main code — `store/README.md`).
Package root: `ch.stenzel.tim.polleninfo`. iOS targets: `iosArm64`, `iosSimulatorArm64` (Compose Multiplatform 1.13 has no `iosX64`).

AGP 9 rejects the application plugin in a KMP module, hence the separate `:androidApp` (AGP's
built-in Kotlin). Both libraries use `com.android.kotlin.multiplatform.library` with Android
configured in `kotlin { android { … } }`. `:composeApp`'s namespace is
`ch.stenzel.tim.polleninfo.shared` (its `R` is `…shared.R`); code there cannot name `MainActivity` —
the push service opens the app via the package's launch intent.

## Commands

`JAVA_HOME`, `java`, `adb`, `emulator` come from `~/.zshrc` — no export prefix needed (if a Gradle
call reports no JDK, export `JAVA_HOME` for that one call).

| Task | Command |
| --- | --- |
| App unit tests (JVM) | `./gradlew :composeApp:testAndroidHostTest` |
| Server tests (needs Docker) | `./gradlew :server:test` |
| Both | `./gradlew :composeApp:testAndroidHostTest :server:test` |
| iOS sources compile | `./gradlew :composeApp:compileTestKotlinIosSimulatorArm64` |
| App tests on an iOS Simulator | `./gradlew :composeApp:iosSimulatorArm64Test` |
| iPhone app (Simulator, unsigned) | `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug -destination 'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO build` (`Release` likewise) |
| Translations | `./gradlew :composeApp:checkTranslations` (part of `check`) |
| Website checks | `./gradlew :web:check` |
| Store texts checks | `./gradlew :store:check` |
| Android Lint (all Android code) | `./gradlew :androidApp:lintRelease` (fails on any warning) |
| Dev database up / reset | `docker compose -f deploy/compose.dev.yaml up -d` / `… down -v` |
| Backend on :8080 | `./gradlew :server:run` (push logged unless `FCM_CREDENTIALS`) |
| Android debug / release | `./gradlew :androidApp:assembleDebug` / `:androidApp:assembleRelease` |
| Release without network | `./gradlew :androidApp:assembleRelease -Ppolleninfo.uploadCrashlyticsMapping=false` |
| App version name / code | `./gradlew -q :androidApp:printVersion` |
| Server image | `./gradlew :server:installDist` then `docker build -t polleninfo-server:local server` |

- `commonTest` is the single source of app tests; `testAndroidHostTest` runs it on the JVM.
  `iosSimulatorArm64Test` runs it on an iOS Simulator (needs full Xcode). Prefer targeted tasks
  over `./gradlew check`.
- The Xcode build runs Gradle itself (build phase "Compile Kotlin", JDK from `JAVA_HOME`, else
  `/usr/libexec/java_home`, else Android Studio's JBR). Only the declarations listed in
  `composeApp/objc-entry-points.txt` are exported to Swift (today `MainViewController`, the notification extension's `wordPushNotification`, and the members
  of `IosPushBridge`, `IosCrashBridge` and `IosCredentialBridge`); list a new one there before calling it from Swift — exporting the whole API
  makes Swift warn on Compose's types. **An interface Swift implements needs its members listed by
  name**: a type reached only through a signature is exported as an *empty* protocol, Swift still
  compiles, and Kotlin's first call into the Swift object crashes (`EXC_BAD_ACCESS` at 0). A `*`
  wildcard on its members pulls in `equals`/`hashCode`/`toString` as requirements.
- Configuration cache is on; after odd build-script behaviour add `--no-configuration-cache`.
- Without Docker, non-database server tests pass when run alone (`--tests '*PollenRoutesTest'`);
  database tests fail with "The database tests need Docker". Inspect the dev DB:
  `docker compose -f deploy/compose.dev.yaml exec postgres psql -U postgres -d polleninfo`.
- **Kotlin compiler warnings fail the build** (`allWarningsAsErrors` in `kotlin { compilerOptions }`
  of `:composeApp` — all targets, iOS included — `:theme`, `:androidApp`, `:server`, `:web` and `:store`; locally and
  in CI). Fix the warning; never suppress one without asking the maintainer. K2 does not report
  unused variables (an IDE-only check), so those don't fail it. No new Gradle deprecation either:
  the only accepted one comes from a plugin — KGP 2.4's `KotlinNativeBundleArtifactsTypes`.
- A release build uploads its R8 mapping to Crashlytics (`uploadCrashlyticsMappingFileRelease`,
  needs network). Gradle property `polleninfo.uploadCrashlyticsMapping` (default `true`) switches it
  off for offline/quick builds — their crashes stay obfuscated. Never set it in the project's
  `gradle.properties`.
- **Lint:** `:androidApp:lintRelease` checks `:androidApp` and, through `checkDependencies`, the
  Android code of `:composeApp` and `:theme` (both apply `com.android.lint`; without it the KMP
  library plugin has no `androidMain` lint and the module is silently skipped). Warnings are errors;
  only the version checks `NewerVersionAvailable`, `GradleDependency` and
  `AndroidGradlePluginVersion` are disabled. **No baseline** — fix a finding,
  or suppress it at the spot with a comment saying why (`@SuppressLint`, `@Suppress` in common code,
  `tools:ignore`).

## Git workflow

`develop` is the integration branch, `main` holds releases. Every feature is a pull request into
`develop` (squash merge, one commit `feature: <name>`); a release is a pull request `develop` →
`main` (merge commit). The assistant opens its feature pull requests into `develop` and may comment
on and review any pull request into `develop`; **the maintainer merges every pull request** and owns
`main` and releases. Repository setup (rulesets, merge methods): `deploy/README.md`, "Repository
setup".

- **Branch:** at a feature's first task, `git fetch` and create `feature/<name>` from
  `origin/develop`, where `<name>` is the feature's `.sdd/<name>/` folder — for a GitHub issue
  `issue-<n>-<slug>` (`implement-next-issue` skill). **Stop and ask** if the working tree is not
  clean or `feature/<name>` already exists (locally or on `origin`).
- **First commit:** the specification, `.sdd/<name>/` (`requirements.md`, `tasks.md`). A small,
  clear issue goes without one: its commits are `issue-<n>-<slug>: <what changed>`.
- **One commit per finished task**, message `<name>: <task title>`, holding the task's code and its
  ticked steps in `tasks.md`; never commit half-done work. Push the feature branch right after each
  task commit.
- **Pushes** go to `feature/*` branches only. **Never** push to `develop` or `main`, nor to someone
  else's branch (Dependabot's included: a commit there stops Dependabot from rebasing it), and
  **never** force-push (the only exception: the own feature branch after a rebase the maintainer
  asked for).
- **Pull requests into `develop`** (`gh pr …` allowed): open one from the own `feature/<name>` branch
  and update the title and description of the ones the assistant opened; comment on and review any
  pull request into `develop` — the assistant's, Dependabot's (commands such as `@dependabot rebase`
  or `@dependabot recreate` included) and the maintainer's.
- **Never** merge (no `gh pr merge`, no auto-merge, no merging Dependabot command such as
  `@dependabot merge` or `squash and merge`), never close or reopen a pull request, and never act on
  a pull request into `main` (no opening, comment or review).
- **Handover after the last task:** open the pull request with the `open-pull-request` skill —
  title `feature: <name>`, sections **Summary**, **Changes**, **Visual evidence** (when something
  visible changed), **Quality gates** and **For the reviewer**, no attribution line — and report its
  link.
- **Releases** (`release: <versionName>`, `develop` → `main`) are opened and merged by the
  maintainer, never by the assistant.
- Dependabot pull requests target `develop` (`.github/dependabot.yml`).

## Where the other rules live

Module files load when you work in that module, path-scoped rules when you touch matching files,
skills when their task comes up. Read the one you need if it has not loaded yet.

| File | Holds |
| --- | --- |
| `composeApp/CLAUDE.md` | App conventions: feature layout, `core/` packages, backend address, errors, UI state, persistence, DI, location, navigation, reading age, localization, multiplatform gotchas |
| `server/CLAUDE.md` | MeteoSwiss data source, severity thresholds, server conventions, REST API, pipeline, abuse protection, devices/alarms, accounts, persistence, configuration, alarm delivery |
| `web/CLAUDE.md` | The website: layout of `src/site`, no script and no external hosts, four languages in step, store badge states, fonts copied from `:theme`, wording |
| `store/README.md` | The store texts and forms: each file and its console field, length limits, keyword format, required sentences, wording, no password |
| `.claude/rules/theme-and-colours.md` | Meadow theme, fonts, palettes, `PaletteContrastTest`, severity bar and gauge |
| `.claude/rules/screens.md` | Per-screen decisions (Home, All stations, map, Diary, Alarms, editor, Account, Settings, Onboarding) |
| `.claude/rules/push-and-crash.md` | Firebase, push and Crashlytics on Android |
| `.claude/rules/ios-wrapper.md` | The `iosApp` Xcode wrapper: `Info.plist` keys, configurations, local settings file, build phases, host, icon, launch screen, privacy manifest, password autofill |
| `.claude/rules/build-and-ci.md` | Gradle wrapper, CI gates, release signing and version |
| `.claude/skills/` | Procedures: `add-feature-slice`, `add-tab`, `add-migration`, `quality-gates`, `verify-acceptance` (evidence per acceptance criterion: tests, screenshots, accessibility tree), `open-pull-request` (title, sections, screenshots by commit, link, remove, checks), `implement-next-issue` (pick the next GitHub issue by priority label or age, implement it directly or through the SDD flow, open its pull request) |

**Keep these files in step with the code** when a feature changes a rule written in them; put a new
rule in the narrowest file it applies to.

## Deployment

`deploy/README.md` is the runbook. Invariants to keep: only `caddy` publishes ports; secrets are
files under `/opt/polleninfo/secrets` (mode `0400`, owned by the reading uid: 999 Postgres, 10001
server), never variables, never committed; `deploy/.env` and `deploy/local-secrets/` are git-ignored;
deploy and rollback are `deploy/deploy.sh <sha>`, which also copies the website (`web/src/site`);
a website-only change goes live with the sha already running.

## Testing

| Source set | Deps |
| --- | --- |
| `composeApp/src/commonTest` | `kotlin("test")`, `kotlinx-coroutines-test`, `ktor-client-mock` |
| `server/src/test` | `kotlin("test")`, `ktor-server-test-host`, `ktor-client-content-negotiation`, `ktor-client-mock`, `testcontainers-postgresql`, `logback-classic` |
| `web/src/test` | `kotlin("test")`, `jsoup` |

- App tests in `commonTest`, **never `androidUnitTest`**.
- Test names are backtick sentences describing behaviour (no commas — Native).
- Repositories are tested through a **real `HttpClient` on `MockEngine`** (`createHttpClient(engine)`),
  not a mocked service.
- ViewModel tests: `Dispatchers.setMain(StandardTestDispatcher())`, `advanceUntilIdle()`,
  `resetMain()`; hold loads with fake gates to observe intermediate states.
- Hand-written fakes in plain `commonTest` files; **no mocking framework**.
- Server route tests: `testApplication { application { configureSerialization(); configureSecurity();
  configureRouting(own collaborators) } }`.
- **Pin boundaries from both sides** (`SpeciesThresholdsTest` is the model).
- **No test contacts MeteoSwiss**; time-dependent server tests use `MutableClock`, none sleeps.
- Database tests use `alarm/store/TestPostgres` (one container per JVM, production image and role
  script): `cleanDatabase()` (migrated once, truncated per test, as the app login) or
  `unmigratedDatabase()` for `MigrationTest`. Helpers in `AlarmFixtures.kt` (`insertAlarm`,
  `alarmId('a')`, `registerDevice`, `unknownDeviceId()`). `*FlowLoggingTest`s assert no token,
  email, password or push address reaches the log.
- When a test documents probably-wrong behaviour, say so in a comment.
- When a rule here or in another instruction file stops matching the code, update that file.
