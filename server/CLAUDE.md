# `:server` conventions

Loaded when working in `server/`. The root `CLAUDE.md` holds the core rules (caching, stale on
failure, push without text), commands and git workflow.

## Data source: MeteoSwiss OGD pollen

The **only** upstream. Base `https://data.geo.admin.ch/ch.meteoschweiz.ogd-pollen/`, public, no key.
CSV, `;`-separated, **ISO-8859-1** (transcode on read). Timestamps `dd.MM.yyyy HH:mm` **UTC**.
Docs: <https://opendatadocs.meteoswiss.ch/a-data-groundbased/a7-pollen-stations>.

| File (`<abbr>` lowercase, e.g. `pzh/…`) | Use |
| --- | --- |
| `ogd-pollen_meta_stations.csv` / `_meta_parameters.csv` / `_meta_datainventory.csv` | Metadata |
| `<abbr>/ogd-pollen_<abbr>_h_now.csv` | Hourly, current day — measurements and alarms |
| `<abbr>/ogd-pollen_<abbr>_h_recent.csv` | Hourly, year to date (unused) |
| `<abbr>/ogd-pollen_<abbr>_d_recent.csv` | Daily means, year to date up to yesterday — history |
| `<abbr>/ogd-pollen_<abbr>_d_historical.csv` | Daily means, all earlier years (~560 KB) — history across 1 Jan |

15 stations: PBE PBS PBU PCF PDS PGE PLO PLS PLU PLZ PMU PNE PPY PSN PZH. Hourly codes (grains/m³):
`kaalnuh0` alder, `kabetuh0` birch, `kacoryh0` hazel, `kafaguh0` beech, `kafraxh0` ash,
`kaquerh0` oak, `khpoach0` grasses. Daily: `d0` suffix (06–06 UTC mean) — we use it, not `d1`.

**These 7 taxa are the whole set** (no mugwort/olive/ragweed). `PollenStation` / `PollenSpecies` in
`server/.../pollen/domain/` are authoritative, with codes and coordinates baked in — use them, never
re-derive. `PollenType` in `feature/example` is fake.

## Severity thresholds

Per species, in `server/.../pollen/domain/PollenThresholds.kt` (`DEFAULTS` is the single place to
change). `SpeciesThresholds` holds inclusive lower bounds: `0` NONE, `1..` LOW, `moderate..`,
`high..`, `veryHigh..`. Construction fails if a species is missing or bounds aren't strictly
increasing. Seeded (Gehrig et al. 2018): trees 15 / 90 / 1500, grasses 5 / 20 / 200.
`PollenSeverity` is ordered; use `severity.atLeast(minimum)`.

**Accepted limitation:** the bands are daily-mean bands applied to hourly readings in
`/measurements`, so severities skew high. Chosen deliberately (daily means only exist for yesterday;
own hourly bands would be guesswork). History uses daily means, so it doesn't skew.

## Conventions

- Plugin config is split into `plugins/` extension functions (`configureSerialization`,
  `configureLogging`, `configureSecurity`, `configureRouting`, `configureAlarmRouting`,
  `configureAccountRouting`) composed in `Application.module(config)`, which builds long-lived
  collaborators once (`pollenService(config, clock)`, `MeasurementService`, `HistoryService`, database,
  stores) and passes them in, then starts the scheduler with the same `MeasurementService`.
- Routes are `fun Route.xRoutes(dependency)` per feature package, taking collaborators as
  parameters so tests supply their own. `configureSecurity` must be installed **before** routes.
- Domain types carry no transport concerns beyond `@Serializable`; wire shapes are separate DTOs in
  `model/`.
- `SWISS_ZONE` (`pollen/domain`, `Europe/Zurich`) is the one zone for "which day is it";
  `ALARM_ZONE` aliases it so `pollen/` never imports `alarm/`.
- Packages: `config/`, `plugins/`, `pollen/{domain,upstream,measurement,history,model}`,
  `alarm/{domain,store,push,scheduler,model}`, `account/{domain,store,model}`, `email/` (`EmailSender`,
  `EmailMessage`, `SmtpEmailSender`, `LoggingEmailSender`, `emailSender(config)` wiring). Migrations in
  `server/src/main/resources/db/migration/`.

## REST API

| Method | Path | Returns |
| --- | --- | --- |
| GET | `/health` | `OK` |
| GET | `/pollen/stations` | All 15 stations with coordinates and altitude |
| GET | `/pollen/stations/{abbr}` | One station (case-insensitive), `404` if unknown |
| GET | `/pollen/stations/{abbr}/measurements` | Latest reading, classified (below) |
| GET | `/pollen/stations/{abbr}/history?range=week\|month\|year` | Daily levels, classified, days ending today (today without values); `400` bad/missing range (checked before the station); `404` unknown station; `502` upstream failed, nothing retained |
| GET | `/pollen/species` | The 7 taxa with display and latin names |
| GET | `/pollen/thresholds` | Per-species bands + unit |
| POST | `/devices` | `{fcmToken}` → `201 {deviceToken}`; `400` missing/blank |
| DELETE | `/devices/me` | (auth) `204`; device, alarms and log deleted |
| PUT | `/devices/me/fcm-token` | (auth) `{fcmToken}` → `204`; `400` missing/blank |
| GET | `/devices/me/alarms` | (auth) `200 [Alarm]` in creation order |
| POST | `/devices/me/alarms` | (auth) Alarm without `id` → `201 Alarm`; `400` invalid; `409` at 10 alarms |
| PUT | `/devices/me/alarms/{alarmId}` | (auth) → `200 Alarm`; `400` invalid; `404` unknown, another device's, or not a UUID |
| DELETE | `/devices/me/alarms/{alarmId}` | (auth) `204`; `404` as for `PUT` |
| POST | `/users` | `{email, password, consent: true}` → `201 {sessionToken}`; `400` invalid/no consent; `409` email taken (any case) |
| POST | `/users/session` | `{email, password}` → `201 {sessionToken}`; `401` identical for wrong password and unknown email |
| POST | `/users/password-reset` | `{email, language?}` → `202` (empty) **always** — registered, unknown or implausible address alike; `400` malformed body only |
| POST | `/users/password-reset/confirm` | `{email, code, newPassword}` → `201 {sessionToken}`, every earlier session of the account ended; `400` with the validation message for a refused password (no try counted); `400 {"error":"Invalid or expired code"}` **identical** for a wrong, expired, used or burned code and an unknown address |
| DELETE | `/users/me/session` | (user auth) `204`; ends the calling session only |
| DELETE | `/users/me` | (user auth) `{password}` → `204`; account, sessions, diary deleted; `403` wrong password (not `401` — session stays valid) |
| POST | `/users/me/diary` | (user auth) `{feeling}` → `201 {date, feeling}` first answer of the Swiss day; `200` with the **stored** answer otherwise; `400` unknown feeling |
| GET | `/users/me/diary?from=…&until=…` | (user auth) `200 [{date, feeling}]`, both ends included, oldest first; `400` missing/unparseable date, `until < from`, or > 366 days |
| GET | `/users/me/diary/today` | (user auth) `200 {date, feeling}` or `204` |

(auth) = `Bearer <deviceToken>`, (user auth) = `Bearer <sessionToken>`. A missing, malformed,
unknown or expired token is `401` + `WWW-Authenticate: Bearer`, checked **before** the body. Any
route may also answer `429 {error}` + `Retry-After` (rate limit; never `/health`), `413` (body over
16 KB, declared or chunked) or `500 {"error":"internal error"}` (details logged, never sent).

**`/measurements`** — `{stationAbbr, measuredAt, unit, species: [{id, name, latinName,
concentration, severity}]}`. **All seven taxa always present**, in `PollenSpecies` order;
`concentration` and `severity` are `null` **together** = station doesn't report it (≠ `0`/`NONE`).
**No `overallSeverity` and no sorting** on the wire — those are presentation rules in the app.
`measuredAt` is mandatory. `200` fresh or retained; `404` unknown abbr or file with no usable row
and nothing retained; `502` fetch failed, nothing retained.

**`/history`** — `{stationAbbr, range, from, until, days: [{date, species: [{id, concentration,
severity}]}]}`. 7/30/365 days ending **today** in `SWISS_ZONE` (`historyWindow`; the app's
Diary uses the same window). **Every date present**, oldest first, all seven taxa, `null` = no value
(the publisher leaves days out of the file, and today never has a value: its daily mean exists only
once the day is over). `d_historical` is read only when the window starts before 1 January (only rows from last
year's 1 January are kept); on overlap `d_recent` wins. If a needed file failed with nothing
retained, the whole result is `502`, even if the other answered.

## Pollen pipeline

`upstream/PollenService` (bytes; one production impl `MeteoSwissPollenService(client, baseUrl)`,
throws on non-2xx; `DemoPollenService(clock)` generates the files for store screenshots, chosen by
`pollenService(config, clock)` in `plugins/Routing.kt` only with `POLLENINFO_DEMO` in development)
→ `upstream/PollenCsvParser` → `measurement/TtlCache` → `MeasurementService` / `HistoryService`
(classify per request, so threshold changes apply at once).

- `TtlCache<K, V>` is generic (knows nothing of pollen), returns `Fresh` / `Stale` / `Failed(cause)`,
  locks per key, shares a failed load's outcome with queued callers, never caches failures, takes a
  `java.time.Clock`. A file with no usable row is a failed load (`NoUsableRowException` → `404`).
- `meteoSwissPollenService` builds the `HttpClient(CIO)` (15 s timeouts, closed on
  `ApplicationStopped`); tests never construct it.
- Fixtures: verbatim downloads of all 15 files under `server/src/test/resources/fixtures/ogd-pollen/`
  (test resources — must not ship), read by `PollenCsvParserTest` via `PollenStation.hourlyNowPath`
  etc. `FakePollenService` has separate bytes/failure/requested per file; `hourlyCsv(...)` /
  `dailyCsv(...)` build files.

## Abuse protection

`plugins/Security.kt` `configureSecurity(rateLimits, trustedProxy)`:

- Token-bucket limiters: `REGISTER_LIMIT` (`POST /devices`, per address), `ACCOUNT_LIMIT` (`POST
  /users`, `/users/session`, `/users/password-reset` and `/users/password-reset/confirm` share **one**
  bucket, per address, so reset requests and guesses also cost log-ins and registrations),
  `DEVICE_LIMIT` / `USER_LIMIT` (**inside** `authenticate(...)`, keyed on the principal, so unknown
  tokens never get a bucket), `POLLEN_LIMIT` (per address). Numbers in `RateLimits` (see Configuration).
- **Per-account reset emails**, on top of the per-address bucket and **silent** (still `202`, same
  body): `PasswordResetService` sends none within `RESET_RESEND_INTERVAL` (60 s; exactly 60 s after
  the last allowed) and at most `MAX_RESET_EMAILS_PER_DAY` (5) per rolling `RESET_EMAIL_WINDOW`
  (24 h; a send counts while younger), read from `password_reset_sends`. Over a limit no code is
  issued and the previous one stays valid. Checked before issuing, not in one transaction: two
  requests at the same instant may both pass, bounded by the bucket (accepted).
- `XForwardedHeaders` only with `trustedProxy`, using the **last** `X-Forwarded-For` value.
- `RequestBodyLimit` 16 KB → `413`. A route that catches `BadRequestException` around `receive`
  (for a helpful `400`) **calls `e.rethrowIfPayloadTooLarge()` first**: when the limit trips while a
  chunked body is decoded, `receive` may wrap it as a malformed body (timing-dependent), and without
  the rethrow the client got `400` instead of `413`. `StatusPages` answers client errors with `{error}`; anything else
  is a generic `500`.
- `CallLogging` logs status, method, path, duration only — never headers, query or body. Tokens and
  emails travel only in headers/bodies, never in paths. No CORS plugin.

## Devices and alarms

- Device and session tokens: 256 bits `SecureRandom`, base64url unpadded (43 chars),
  `parseOrNull` before any lookup, `toString` hidden, only the **SHA-256** stored. `DeviceId` is
  internal, never sent.
- `plugins/Authentication.kt` has two bearer providers added with `Application.authentication { }`
  (installable once, extendable) — `device` by `configureAlarmRouting`, `user` by
  `configureAccountRouting`, in either order.
- `DeviceStore.authenticate` refreshes `last_seen_at` at most once per day
  (`LAST_SEEN_RESOLUTION`). `pruneInactive(now)` deletes devices with `fcm_token IS NULL` **and**
  last seen more than 90 days ago (exactly 90 kept); a device with a push address is never pruned.
- Alarm JSON: `{id, enabled, stationAbbr, species, minSeverity, days, schedule}` with `schedule`
  `{"type":"daily","at":"08:00"}` or `{"type":"threshold","from":"07:00","until":"21:00"}` — a
  sealed `ScheduleDto` using the default `type` discriminator. Times `HH:mm` Swiss local.
- Validation (`AlarmValidation`, pure, returns `Valid`/`Invalid(message)`, runs after auth and before
  the store): ≥ 1 species and day, exact enum names, known station (stored canonical), times parsed
  `STRICT` (rejects `24:00`), threshold needs `until > from` and severity ≠ `NONE`.
- **Max 10 alarms per device**: the device row is locked (`SELECT … FOR UPDATE`) before counting
  (`READ COMMITTED` alone wouldn't stop a race). `created_at` strictly increasing per device. Update
  and delete match alarm **and** device id in one statement; the same `404` for unknown, foreign and
  non-UUID ids. An update leaves the notification log alone.

## Accounts (server)

- `AccountValidation` (pure): email trimmed + lowercased, ≤ 254 chars, exactly one `@` with text on
  both sides; password 8–128 **code points**, never trimmed, no character rules; `consent` must be
  `true`. Messages never repeat a value; `AccountSpec`/`RegisterDto` don't print fields.
- `Argon2PasswordHasher`: Argon2id (Bouncy Castle), 16-byte salt, m=19456 t=2 p=1, PHC string (so
  parameters can be raised), constant-time `verify`, `verifyDummy` for unknown emails, runs on
  `Dispatchers.Default`. Tests use `cheapHasher()`.
- Email taken is decided by the unique index (`UserStore.register` → `EmailTaken`), not a lookup.
- Sessions: one row per phone; `SESSION_EXPIRY` 90 days since last use (exactly 90 valid),
  `last_used_at` refreshed at most daily; `pruneExpired(now)` daily via the scheduler.
- Diary: the **server picks the date** (Swiss day of the routes' clock). **The first answer of a day
  is final** — `insertIgnore` + read in one transaction (`Recorded` / `AlreadyAnswered`). Range read
  max `MAX_DIARY_RANGE_DAYS` = 366 inclusive, dates parsed strictly.
- **Password reset** (`PasswordResetService`, all rules; the route stays thin): `request(email,
  language)` normalises the address; an implausible or unknown one gets nothing. Otherwise a code
  `SecureRandom.nextInt(1_000_000)` zero-padded to `RESET_CODE_LENGTH` 6, stored only as
  `resetCodeHash` (SHA-256 over user id and code), valid `RESET_CODE_TTL` 15 minutes, **replacing**
  any earlier code, with a send recorded (`PasswordResetStore.issue`, one transaction) — unless the
  per-account email limits (see Abuse protection) refuse it silently; then the
  email is sent **synchronously**. A failed send is logged at `warn` with the exception's class only
  (no address, no code) and swallowed — the code stays stored and the answer is the same.
- **Confirming a reset** (`confirm(email, code, newPassword)` → `ConfirmResult` `Reset(token)` |
  `InvalidPassword(message)` | `InvalidCode`): the new password is checked first with
  `AccountValidation.passwordProblem` (the registration's rule) and a refusal costs **no try**. No
  account, no code, expired (exactly `RESET_CODE_TTL` still valid) or `MAX_RESET_ATTEMPTS` (5) wrong
  tries → `InvalidCode`. A wrong code — anything not matching, six digits or not — is
  `PasswordResetStore.recordFailure` (one `UPDATE`, only while the code is the one compared, the 5th
  deletes it). A right one: Argon2id on `Dispatchers.Default`, then `resetPassword` — in **one
  transaction** deletes the code (conditional on hash, tries and expiry, so a code works once even
  for two tries at once), sets `users.password_hash` and deletes **every** session — then a new
  session is created.
- **Email wording lives on the server** — the one place it words user text (push is worded on the
  phone): `ResetEmailTemplates` renders `resources/email/password-reset_{en,de,fr,it}.txt` (first
  line subject with `{code}`, rest body with `{code}` and `{minutes}`; checked at start). Unknown,
  missing or blank language → English. No links, ever. Outside the app's `checkTranslations`;
  `ResetEmailTemplatesTest` guards them. Same style as the app: de "du" and "ss" (never "ß"), fr
  "vous" with U+202F before `:`, it "Lei".
  `EmailMessage.toString` prints neither field (the subject carries the code).
- **Email delivery** (`email/EmailWiring.kt` `emailSender(config)`, modelled on `pushSender`):
  `SmtpEmailSender` when `ServerConfig.smtp` is set — Angus Mail (Jakarta Mail), STARTTLS
  **required** (no plaintext fallback), 10 s connect/read/write timeouts, plain UTF-8 text from
  `PollenInfo <MAIL_FROM>` (also the envelope sender, `mail.smtp.from`), on `Dispatchers.IO`; plain
  SMTP so the provider (Brevo) is configuration only. The message is built by `mimeMessage` and
  tested (`SmtpEmailSenderTest`: From, envelope, recipient, UTF-8 plain text); the network part is
  checked by hand through Brevo. **Never build a `MimeMessage` in `apply { }`**: `from` and `sender`
  then name the message's own headers — `setFrom(sender)` became `setFrom(null)`, an email without a
  From that Brevo refused ("sender not valid"), and it compiled without a warning. Without SMTP settings —
  **development only**, production cannot load — `LoggingEmailSender` with a startup warning: it logs
  the subject (with the code), never the address. `PasswordResetFlowLoggingTest` runs a whole reset
  against a production config (real `SmtpEmailSender`, refused connection) and asserts no address,
  code, password, token or SMTP key reaches the log.
- **Accepted limitations**: no email verification (a mistyped address cannot be reset); registration
  reveals whether an email exists (`409`), login doesn't; the reset request's response time may
  reveal an account (an email is sent only for one); an answer tapped while logged out is not kept
  through login.

## Persistence

- PostgreSQL 19 (`postgres:19.0` — same tag in `deploy/compose*.yaml` and `TestPostgres.IMAGE`,
  checked by `DeployFilesTest`), Exposed 1.x DSL, HikariCP (`POOL_SIZE` 5). Imports: tables,
  operators and statement builders from `org.jetbrains.exposed.v1.core`; `Database`, queries and
  `transaction` from `…v1.jdbc`; `timestampWithTimeZone`/`time`/`date` from `…v1.javatime`;
  `javaUUID` from `…v1.core.java`.
- **Two roles** (`deploy/postgres/init/01-roles.sh`, shared by dev, tests, production):
  `polleninfo_owner` owns the schema and runs Flyway; `polleninfo_app` gets only
  `SELECT/INSERT/UPDATE/DELETE`.
- **The schema is Flyway's**: `PollenInfoDatabase.open(config)` migrates as owner, then pools as app.
  `Tables.kt` / `AccountTables.kt` only mirror the SQL. **A schema change is a new migration**; never
  edit an applied one (`V1__init.sql` is frozen since production; reset the dev DB instead).
- Tables: `devices`, `alarms` (→ devices, cascade), `notification_log` (→ alarms, cascade),
  `scheduler_state` (one row), `users`, `sessions` (→ users, cascade), `diary_entries`
  (→ users, cascade, PK `(user_id, date)`), `password_reset_codes` (→ users, cascade, PK `user_id`:
  one live code per account), `password_reset_sends` (→ users, cascade, per-account email limits).
  Arrays hold enum names; instants written at UTC.
- Store interfaces are `suspend`; Exposed impls run on `Dispatchers.IO`. `configureRouting` has no
  database, so `PollenRoutesTest`/`RoutingTest` need no Docker.

## Configuration

`config/ServerConfig.load(env, readFile)` is pure, reads everything before a port opens, and throws
`ConfigException` listing **every** problem; `main()` exits 1.

| Variable | Development default | Production |
| --- | --- | --- |
| `POLLENINFO_ENV` | `development` (also unset) | `production`; anything else fails |
| `PORT` | `8080` | optional, 1–65535 |
| `DB_URL` | `jdbc:postgresql://localhost:5432/polleninfo` | required |
| `DB_OWNER_USER` / `DB_APP_USER` | `polleninfo_owner` / `polleninfo_app` | optional |
| `DB_OWNER_PASSWORD_FILE` / `DB_APP_PASSWORD_FILE` | `deploy/dev-secrets/` | required, readable, non-empty |
| `FCM_CREDENTIALS` | unset → `LoggingPushSender` | required, readable |
| `RATE_LIMIT_REGISTER_PER_HOUR` / `_DEVICE_PER_MINUTE` / `_POLLEN_PER_MINUTE` / `_ACCOUNT_PER_HOUR` / `_USER_PER_MINUTE` | 5 / 60 / 120 / 10 / 60 | optional, whole number > 0 |
| `TRUSTED_PROXY` | `false` | `true` by default |
| `SMTP_HOST` | unset → `LoggingEmailSender` | required (`smtp-relay.brevo.com` in `deploy/compose.yaml`) |
| `SMTP_PORT` | `587` | optional, 1–65535, default `587` |
| `SMTP_USER` | required once `SMTP_HOST` is set | required (`deploy/.env`) |
| `SMTP_PASSWORD_FILE` | required once `SMTP_HOST` is set; readable, non-empty | required, readable, non-empty (the Brevo SMTP key) |
| `MAIL_FROM` | `noreply@polleninfo.ch` | optional, same default |
| `POLLENINFO_DEMO` | unset/`false` → MeteoSwiss; `true` → `DemoPollenService` with a startup warning | **must not be set** (any value fails) |

Passwords only from files (trimmed), never variables; `DatabaseConfig.toString` omits them.
`deploy/dev-secrets/` is committed on purpose (`ServerConfigTest` checks it matches
`ServerConfig.DEV_*_PASSWORD`). A configured but unreadable `FCM_CREDENTIALS` or `SMTP_PASSWORD_FILE` fails in development too (the
password file even without `SMTP_HOST`). `SmtpConfig.toString` omits the key.

## Alarm delivery

- `AlarmScheduler.tick()` is the tested surface; `launchAlarmScheduler` is a logic-free minute loop
  that survives failing ticks. On `ApplicationStopping` the running tick may finish (max
  `TICK_STOP_TIMEOUT` 45 s); Netty grace 2 s (max 5 s); `deploy/compose.yaml`'s `stop_grace_period`
  (75 s) must exceed the sum (`DeployFilesTest`).
- Each tick: current minute in `ALARM_ZONE`, `AlarmStore.enabledWithDeliverableDevice()`, keep daily
  reports due this minute and open threshold windows, read each station **once**, stations in
  parallel under `supervisorScope` each with its own `try`.
- **Catch-up:** finished minutes are stored in `scheduler_state`; a tick processes missed minutes at
  most `MAX_CATCH_UP` (2 min) old, then the current one. Older minutes are **never replayed**. First
  start with no state runs only the current minute.
- The first tick of each Swiss day runs four independent prunes, each with its own day marker and
  `try` (never costing the minute's alarms or another prune): notification log, devices'
  `pruneInactive`, sessions' `pruneExpired`, and `PasswordResetStore.pruneExpired` (codes expired
  before now; sends `RESET_EMAIL_WINDOW` old or older).
- **`AlarmRules` (pure, `now` passed in) decide; the app words.** `PushMessage` has `kind`,
  `channel`, `station`, `alarmId`, `levels`, `measuredAt` — no text anywhere in `alarm/` (check:
  `grep -rnE '"[^"]*(Pollen in|No current reading|yesterday|No pollen of)' server/src/main/kotlin/ch/stenzel/tim/polleninfo/server/alarm`
  must find nothing).
- **Current** = younger than `READING_STALE_AFTER` (3 h) **and** from today's Swiss date.
- **Daily report** (due when weekday matches and truncated time == `at`): current → sent if minimum is
  `NONE` or a selected type reached it (`REPORT`, or `NO_POLLEN` / `NOT_REPORTED`); not current →
  nothing with a minimum, else `NO_CURRENT_READING` (with `measuredAt`) or `UNAVAILABLE`. `levels`:
  worst first, then `PollenSpecies` order. Not retried within its minute.
- **Threshold alert** (window `from` inclusive, `until` exclusive, evaluated every tick): only on a
  current reading — an outage must never produce a false alert. Qualifying types go into one
  `ALERT`. **At most once per type per alarm per Swiss day** via `NotificationLog`, recorded only on
  `Sent`; climbing further doesn't re-notify.
- `PushSender` → `Sent` | `Unregistered` | `Failed`, never throws. `FcmPushSender`: FCM HTTP v1, one
  message for both platforms: `data` (all values strings), `android.priority HIGH`, and an `apns`
  block (FCM ignores each platform's block on the other) — headers `apns-push-type: alert`,
  `apns-priority: 10`; `aps` with `alert` `{title-loc-key: alarm_fallback_title, loc-key:
  alarm_fallback_body}` (**key names** of the iPhone app's fallback texts, never wording),
  `mutable-content: 1` (the notification extension words it), `sound: default`, `thread-id` =
  `PushChannel.id` (grouping), `badge: 1` (the extension counts); no `apns-expiration`. Address in
  `fid` if it's 22 base64url chars, else legacy `token` (both platforms send a FID).
  `404 UNREGISTERED` / `400 INVALID_ARGUMENT` → `Unregistered` → `DeviceStore.clearFcmToken(deviceId, token)` (conditional on the token still matching). Access
  token is an injected `suspend () -> String`.
- Payload contract with `parseAlarmPayload`: `kind` (`report`, `no_pollen`, `not_reported`,
  `no_current_reading`, `unavailable`, `alert`), `channel`, `stationAbbr`, `stationName`, `alarmId`,
  `levels` (`BIRCH:HIGH,GRASSES:MODERATE`, absent when empty), `measuredAt` (ISO, only
  `no_current_reading`). No version field — change both sides together.
- Logging via `logback-classic` (without it, every log line is dropped). The FCM key is never
  committed.
