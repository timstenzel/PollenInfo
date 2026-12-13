# Tasks: store-release

## Task [01-website-tracer]

polleninfo.ch answers with the landing page in four languages, end to end: hand-written pages in the
new `:web` module, checked by its tests on every pull request, served by the production stack's
Caddy next to the unchanged API, copied by the existing deploy command, and documented. The landing
page explains PollenInfo briefly, carries the MeteoSwiss attribution, and shows both store badges in
their "Coming soon" state. Privacy, deletion and support pages follow in task 02 (the checks require
every internal link to resolve, so the footer links them only then).

### Implementation steps

- [x] Create the `:web` Kotlin/JVM module (included in settings, JDK 21 toolchain, warnings as errors, no main code) with the site folder: four language folders each with a landing page, the shared stylesheet in the Meadow palette (light and dark, colours from `:theme`), the self-hosted font copies from `:theme` with their licence, the app icon, the official store badges per language, a root fallback page and a 404 page
- [x] Write the landing page content in English, German, French and Italian (what the app does, the five features in a sentence each, MeteoSwiss attribution with each language's prescribed wording, no medical advice, store badges "Coming soon", language switch, Impressum footer with name and contact address)
- [x] Add the site tests with jsoup (new catalog entry): same pages per language, internal links and assets resolve, no script or inline handlers or style attributes, absolute hosts on the allow-list and `mailto:` only to the contact address, `lang`/title/description/hreflang alternates/language switch on every page, internal links of a language page stay in that language, badge states equal across languages and a live badge only to the official URL, fonts byte-identical to `:theme`'s; boundaries from both sides
- [x] Serve it: a second Caddy site block for the website address (env with default `polleninfo.ch`, a local value in the local stack) with file server, the API's security headers plus the Content-Security-Policy, no `log` directive, 404 handling, the `Accept-Language` redirect on `/` with English fallback and `Vary`, `www` → apex permanent redirect, written-out HTTP → HTTPS; compose mounts the site read-only into Caddy
- [x] Extend `deploy.sh` to copy the site folder (covered by its clean-checkout check, removing deleted files remotely) and to check the website's English landing page after the API health check
- [x] Extend `DeployFilesTest`: site mounted read-only, website block carries the CSP and no `log` directive, `deploy.sh` packs the site, still only Caddy publishes ports
- [x] CI: `web` component in `changed-components.sh` (web folder and its workflow; shared Gradle/CI paths also trigger it) with cases in its test script, and a `web.yml` workflow running `:web:check` like the other workflows
- [x] Docs: `web/CLAUDE.md` (module rules), root `CLAUDE.md` (module, command, rules table), `README.md` (modules table, architecture: Caddy serves the website), `deploy/README.md` (DNS records for apex and `www`, "The website": serving and deploying, a website-only deploy with the current sha; the "CI" section gains `web.yml`), `.claude/rules/build-and-ci.md` (the new workflow)

### Acceptance criteria

- [x] Each site rule has a test that fails on a deliberately broken input: a page missing in one language, a dangling link, a foreign host, a script tag, a mismatched badge state, a language page linking into another language
- [x] On the local production stack, `/` redirects to `/de/`, `/fr/`, `/it/` or `/en/` by `Accept-Language` and to `/en/` for `es`; `www` and plain HTTP end on the HTTPS apex; an unknown path answers 404 with the 404 page
- [x] On the local stack the website's responses carry the Content-Security-Policy and the security headers, no `Server`/`Via` header and no `Set-Cookie`; the API's `/health` and a pollen request answer as before
- [x] Screenshots of the landing page at 360 px width in all four languages show no horizontal scroll; with `prefers-color-scheme: dark` the dark palette applies; both badges are non-links in the "Coming soon" state
- [x] A change touching only `web/` sets `web=true` and every other component `false` in `changed-components.sh` (pinned in its test script)

### Quality gates

- [x] `./gradlew :web:check :server:test` pass (server tests with Docker)
- [x] No Kotlin compiler warning and no new Gradle deprecation
- [x] `bash .github/scripts/changed-components-test.sh` passes; `shellcheck` clean on the changed scripts
- [x] `git diff` contains no secret, no private address and no personal identifier besides the published contact

## Task [02-privacy-and-account-pages-live]

The website gains the pages the stores require — privacy policy, account deletion and support — in
all four languages, linked from every page's footer and the landing page, and goes live in
production at https://polleninfo.ch. The privacy policy is written from what the app and backend
actually do (Swiss data protection law), carries one version and effective date across the four
languages, and the site checks enforce that. The privacy page links the deletion page in the same
language, so the app's privacy link also leads to the deletion instructions.

### Implementation steps

- [x] Collect the facts from the code and instruction files before writing: every kind of stored data, its purpose and retention (sessions, reset codes, devices, notification log, account and diary, crash reports), processors and countries, and the data-collection declaration agreed in the requirements
- [x] Write the English privacy policy (controller and contact; overview; per function: readings, alarms, account, diary with explicit consent, password reset, crash reports and their switch; retention; processors with Firebase's transfer to the USA; rights and the FDPIC; children under 16; the website sets no cookies and keeps no access log; changes; version and effective date)
- [x] Write the delete-account page (in the app; by email from the account's address; what is deleted; alarms belong to the install) and the support page (contact address, what to include)
- [x] Get the maintainer's approval of the English privacy policy, then translate all three pages into German, French and Italian
- [x] Link the new pages from every page's footer and the landing page; link the deletion page from the privacy page
- [x] Extend the site tests: the four privacy pages share one version and effective date (pinned from both sides); the allow-list gains the FDPIC and the processors' privacy pages
- [x] Document the versioning rule (any content change raises version and date in all four languages) in `web/CLAUDE.md`
- [ ] ~~Go live: the maintainer sets the DNS records documented in task 01 and runs `deploy/deploy.sh` with the currently deployed sha; restart Caddy as documented~~ *(moved to task 07: one deploy at the end of the feature, maintainer's decision 2026-12-13; DNS records set and propagated 2026-12-13)*

### Evidence

- **Facts and their sources** (retention as in the policy's "How long data is kept"): sessions 90
  days after last use (`SESSION_EXPIRY`, `SessionStore.kt`; pruned daily, `AlarmScheduler.pruneExpiredSessions`);
  reset code 15 minutes and 5 tries (`RESET_CODE_TTL`, `MAX_RESET_ATTEMPTS`, `PasswordResetService.kt`);
  reset sends 24 hours (`RESET_EMAIL_WINDOW`; `PasswordResetStore.pruneExpired`, daily); devices
  without a push address 90 days after last contact (`INACTIVE_DEVICE_RETENTION`, `DeviceStore.kt`;
  a device with one is never pruned); notification log the next day (`NotificationLog.pruneBefore(today)`);
  account and diary deleted at once with sessions and reset rows (`ON DELETE CASCADE`, `V2__accounts.sql`,
  `V3__password_reset.sql`); stored columns from the migrations; IP address only in the rate
  limiters' memory, never logged (`Security.kt`, `logback.xml` pattern, `CallLogging`); crash
  report contents from `.claude/rules/push-and-crash.md`; Crashlytics 90 days (Firebase's privacy
  page, checked 2026-12-13); processors from the requirements' "Further Notes" and `deploy/README.md`.
- **Known gap, stated in the policy:** an installation that keeps a valid push address is never
  pruned, even with no alarms left (`pruneInactive` needs `fcm_token IS NULL`).
- **Approval:** the maintainer approved the English privacy policy as written on 2026-12-13
  (version 1.0, effective 2026-12-14), including the commitments not in the code: manual backups
  deleted after at most 30 days, requests answered within 30 days, "a private person in
  Switzerland", "Sendinblue SAS (Brevo), France".
- **Acceptance test 13 per language:** a script checked the 16 items (developer and contact; email,
  diary, alarm settings, device key and push address, crash reports; purposes; retention with 90
  days / 15 minutes / 24 hours; Infomaniak CH, Google USA, Apple USA, Brevo FR; transfer to the USA
  with the DPF; explicit consent; access, correction, deletion; FDPIC/EDÖB/PFPDT/IFPDT with
  edoeb.admin.ch; location stays on the phone; under 16; no cookies) in each of `en`, `de`, `fr`,
  `it`: all present.
- **Version rule on the real site:** `de/privacy/` set to `data-effective="2026-12-15"` →
  `:web:test` failed with "the privacy policies differ in version or date: en 1.0 2026-12-14, de 1.0
  2026-12-15, fr 1.0 2026-12-14, it 1.0 2026-12-14"; restored → `BUILD SUCCESSFUL`. Rule tests pin
  it from both sides (`four privacy policies with the same version and date pass`, another version,
  another date, no stamp, a non-date and a hidden version reported).
- **Reachability:** `SiteTest` `every language page links the privacy deletion and support pages of
  its language` passes on the 16 pages (rule test: a page without its support link is reported).
- **Gates:** `./gradlew :web:check` — `BUILD SUCCESSFUL`, 50 tests, 0 failures, no compiler
  warning; the site holds one address only, `app.dev.t3s@gmail.com` (64 occurrences, a `mailto:` on
  each of the 16 language pages).

### Acceptance criteria

- [x] `/<lang>/privacy/`, `/<lang>/delete-account/` and `/<lang>/support/` exist for all four languages and are reachable from every page of the same language
- [x] Each of the four privacy policies names every item of acceptance test 13 of the requirements (checked per language, recorded in the task's evidence), and every retention period matches the server code (each cited with its source)
- [x] A privacy page with a different version or date than the others fails `:web:check`; four matching pages pass
- [x] The maintainer approved the English privacy policy (recorded)
- [ ] ~~In production, `curl -I` shows `https://polleninfo.ch/en/` and `/en/privacy/` answering 200 with a valid certificate, `https://www.polleninfo.ch` and `http://polleninfo.ch` redirecting to the HTTPS apex, and `https://api.polleninfo.ch/health` still answering `OK`~~ *(moved to task 07 with the go-live)*

### Quality gates

- [x] `./gradlew :web:check` passes
- [x] No Kotlin compiler warning
- [x] The contact address on every page is `app.dev.t3s@gmail.com` (grep over the site)

## Task [03-privacy-policy-in-app]

People reach the privacy policy from inside the app, on Android and iPhone, in the app's language:
a "Privacy policy" row in Settings (the Privacy section is now always shown) and a link on the
registration consent card. The iPhone build also declares that it uses only exempt encryption, so
App Store Connect stops asking about export compliance.

### Implementation steps

- [x] Figma: add the Settings row and the consent-card link to the Settings and "Account · Create account" frames, light and dark; get the maintainer's approval
- [x] Add the strings (row title, its action, per-language privacy URL pointing at task 02's pages, consent-card link text) in English, German, French and Italian
- [x] Settings: always show the Privacy section, keep the crash-report switch conditional on crash reporting being available, add the policy row with the open-link trailing and its click label
- [x] Registration: add the link under the consent text as its own touch target that does not toggle the consent
- [x] iPhone `Info.plist`: declare non-exempt encryption as not used; record the key in the iOS wrapper rules
- [x] Update `.claude/rules/screens.md` (Settings and Account) for the new row and link

### Evidence

- **Figma:** "Row/Privacy policy" (document icon, "Read how your data is handled", open-link icon) at
  the top of "Group/PRIVACY" in all eight Settings frames (Settings, Save failed, Log out, Logged
  out; light and dark), the crash switch below it; "PrivacyPolicyLink" ("Read the privacy policy" +
  open-link icon, `primary/default`, 48 px high) under the consent sentence in "Account · Create
  account · Light/Dark" (card bottom padding 0). **Approved by the maintainer on 2026-12-13**, with
  the accessibility decision: the row and the link are buttons with the click label "Open the
  privacy policy", like the MeteoSwiss and email rows (Compose has no link role).
- `openSafely` moved from Settings to `core/ui/link` (a second feature needs it).
- Captures in `captures/store-release/03/` (Medium_Phone_37, 1080×2400): `settings-fr-light.png`,
  `settings-fr-chrome.png`, `settings-system-es-chrome.png`, `register-en-light.png`,
  `register-after-link.png`, `register-toggled.png`, `register-en-dark.png`, `settings-en-dark.png`,
  dumps `settings-fr-light.xml`, `register-en-light.xml`. The policy pages answer
  `ERR_SSL_PROTOCOL_ERROR` until the site goes live (task 07); the address is what is checked here.

### Acceptance criteria

- [ ] ~~The privacy URL string is `https://polleninfo.ch/<lang>/privacy/` in each of the four languages' resources (`en` in the default); with the app set to French the Settings row opens `/fr/privacy/` on the Android emulator and on the iPhone Simulator; with "System default" on a Spanish phone it opens `/en/privacy/`~~ *(skipped in part: the four `settings_privacy_policy_url` values grep as `/en/`, `/de/`, `/fr/`, `/it/` in `values`, `values-de`, `values-fr`, `values-it`; Android: app locale `fr` → tapping the row opened Chrome at `polleninfo.ch/fr/privacy/`; app locale cleared ("System default") with Español as the phone's only language → `polleninfo.ch/en/privacy/`. The iPhone Simulator tap needs a person: no tool here can tap in the Simulator)*
- [ ] ~~With crash reporting unavailable (e.g. a debug build where `CrashReporter.isAvailable` is false), Settings still shows the Privacy section with the policy row and without the crash switch (screenshot)~~ *(skipped: no build has `isAvailable` false — `FirebaseCrashReporter` and `IosCrashReporter` both return `true`, debug included — and the app is not changed for a screenshot. In code the policy row is outside the condition and only `CrashReportsRow` is inside `if (crashReportsAvailable)`; checking it needs a temporary `isAvailable = false` by hand)*
- [x] Tapping the consent-card link opens the policy in the app's language and leaves the consent checkbox unchanged; tapping the card elsewhere still toggles it *(Android, English: link tapped → Chrome at `polleninfo.ch/en/privacy/`; back in the app the card node still `checked=false`; a tap right of the link → `checked=true`, on the sentence → `false`, again → `true` (`register-after-link.png`, `register-toggled.png`))*
- [ ] ~~The row and the link are announced as links with meaningful labels (accessibility tree)~~ *(skipped in part: uiautomator dump — the Settings row is one clickable, focusable node with an `android.widget.Button` role child and the texts "Privacy policy" / its subtitle; the link is its own clickable, focusable node (126 px = 48 dp high) with a Button role child and the text "Read the privacy policy", inside the card's checkable node, not merged into it. The click label "Open the privacy policy" is not in the dump; TalkBack/VoiceOver speech needs a manual listen. Announced as buttons with that action label, the maintainer's decision of 2026-12-13)*
- [ ] ~~Settings and registration on Android and iPhone, light and dark, show the row and link with the icon, text and position of the Figma frames the maintainer approved (approval recorded); the built iPhone app's `Info.plist` contains the export-compliance key set to false~~ *(skipped in part: approval recorded above; Android light and dark match the frames (`settings-fr-light.png`, `settings-en-dark.png`, `register-en-light.png`, `register-en-dark.png`); `PlistBuddy` reads `ITSAppUsesNonExemptEncryption` = `false` from both built `PollenInfo.app`s (Debug and Release, Simulator). The iPhone screenshots need a person: no tool here can navigate the Simulator)*

### Quality gates

- [x] `./gradlew :composeApp:testAndroidHostTest :composeApp:checkTranslations :composeApp:compileTestKotlinIosSimulatorArm64` pass *(BUILD SUCCESSFUL; 887 tests, 0 failures)*
- [x] `./gradlew :androidApp:lintRelease` passes *(BUILD SUCCESSFUL)*
- [x] Unsigned Simulator `xcodebuild` passes for Debug and Release *(BUILD SUCCEEDED both)*
- [x] No Kotlin compiler warning *(`allWarningsAsErrors` builds passed for Android and iOS)*

## Task [04-store-listing-texts]

The store texts and every questionnaire answer live in the new `:store` module, checked by its
tests on every pull request: listing texts for Google Play and the App Store in four locales, the
data-collection, content-rating, target-audience, health-declaration and app-access answers, the
reviewer notes and the closed-test feedback log template — ready to paste into the consoles.

### Implementation steps

- [x] Create the `:store` Kotlin/JVM module (included in settings, JDK 21 toolchain, warnings as errors, no main code) with the listing folders per locale (en-US default, de-DE, fr-FR, it-IT) and per store
- [x] Write the listing texts in English (Play title, short and full description; App Store name, subtitle, keywords, promotional text, description; release notes) with the MeteoSwiss attribution, the independence statement and the no-medical-advice sentence, then translate them
- [x] Write the forms: Play Data safety and App Store App Privacy exactly as agreed (and consistent with the privacy policy from task 02), content rating, target audience 16+, Play health-apps declaration, app access (review account without password), each mapped to the console's questions
- [x] Write the reviewer notes per store and the closed-test feedback log template
- [x] Add the listing tests: every file present and non-blank for all locales; length limits (code points; Apple keywords in bytes, no space after a comma, no duplicates) pinned at and over each limit
- [x] CI: `store` component in `changed-components.sh` with test cases, and a `store.yml` workflow running `:store:check`
- [x] Docs: `store/README.md` (each file and where it goes in which console), root `CLAUDE.md` and `README.md` (module, command), `.claude/rules/build-and-ci.md` and the "CI" section of `deploy/README.md` (the new workflow), and the App Store privacy label in "iPhone: crash reporting" pointing to the form so they cannot drift (the Play section is rewritten in task 07)

### Evidence

- **Module:** `:store` (Kotlin/JVM, JDK 21, `allWarningsAsErrors`, no main code); the test task's
  input is the whole module content except `build/` and `src/`. 19 tests: `ListingRulesTest` (11,
  a temporary listing exactly at every limit passes, one over fails — per field, emoji counted once,
  umlaut twice in the keywords) and `ListingTest` (8, the real files).
- **Deliberate breaks on the real files** (restored afterwards, `diff -r` identical): Italian Play
  title at 30 characters → `withinLimits` passed (only the exact-title test failed, as it should);
  31 characters → "it-IT/play/title.txt: 31 characters, limit 30"; `de-DE/apple/subtitle.txt`
  removed → "de-DE/apple/subtitle.txt: missing"; `en-US` keywords with ", hay fever" → "space
  around \"hay fever\"". Restored → `BUILD SUCCESSFUL`.
- **Lengths** (code points; keywords in bytes): Play title 25/27/26/29, short description
  80/73/70/68, full description 1760/1947/2057/2014; Apple subtitle 28/27/28/29, keywords
  95/97/97/95 bytes, promotional text 150/164/152/153; release notes 229/266/267/264 (en/de/fr/it).
- **Declaration table, row by row:** `forms/data-safety.md` and `forms/app-privacy.md` list exactly
  the six rows of the requirements' table (email, diary, alarm settings, device IDs, crash logs and
  diagnostics; location not collected) with the agreed category, optional/linked, sharing and
  purpose, each with the privacy-policy section it rests on (policy 1.0, 2026-12-14); none of the
  answers contradicts the policy (location stays on the phone, IP address only in memory, crash
  reports switchable, processors not "sharing").
- **Content tests:** Play titles exact per locale, App Store name "PollenInfo", both full
  descriptions per locale contain the attribution, the independence and the no-medical-advice
  sentence in the website's words — `ListingTest`. Addresses in the module: only
  `app.dev.t3s@gmail.com` (14×) and the review login `app.dev.t3s+review@gmail.com` (3×); the one
  "Password:" line is a placeholder (`noPrivateData`, grep).
- **Reviewer notes** (1538 / 1649 characters, Apple's limit 4000) checked against the code: daily
  report needs minimum "Any" to fire on "None" readings (`server/CLAUDE.md`, delivery), answers on
  Home's "How do you feel today?" once per Swiss day (`screens.md`), labels quoted from
  `values/strings.xml`.
- **Sources for console questions:** Play's health-apps options from Google's help page (answer
  14738291, checked 2026-12-13); Apple's age-rating groups from App Store Connect Help ("Age
  ratings", checked 2026-12-13). **For the maintainer to confirm:** the health declaration answer
  "Diseases and Conditions Management" (chosen because Data safety declares health info);
  Play's limit for "Any other instructions" in App access is not documented — README says what to
  keep if shorter.
- **CI:** `changed-components-test.sh` 43 cases passed, among them `store/**`, `store.yml`,
  `store/README.md` → `store` only; shared paths and an unusable base → all five.

### Acceptance criteria

- [x] A text one character over its limit, a missing locale file and a keyword list with a space after a comma each fail `:store:check`; texts exactly at the limit pass
- [x] The Play title per locale is "PollenInfo – Swiss Pollen / Pollen Schweiz / Pollen Suisse / Pollini Svizzera"; the App Store name is "PollenInfo" in every locale; every full description names MeteoSwiss as the source, PollenInfo's independence and that it gives no medical advice
- [x] The Data safety and App Privacy forms match the requirements' declaration table row by row and contradict nothing in the privacy policy; the content-rating, target-audience (16 and over, not for children), health-declaration and app-access forms exist with every console question answered
- [x] The reviewer notes explain winter "None" readings, alarms without an account, the daily report for a test push and one diary answer per day; the feedback log template exists; no file in the module contains a password, and the only contact address is `app.dev.t3s@gmail.com`
- [x] A change touching only `store/` sets `store=true` and every other component `false` (pinned in the test script)

### Quality gates

- [x] `./gradlew :store:check` passes *(BUILD SUCCESSFUL, 19 tests, 0 failures)*
- [x] `bash .github/scripts/changed-components-test.sh` passes *(All 43 cases passed)*
- [x] No Kotlin compiler warning and no new Gradle deprecation *(`--rerun-tasks --warning-mode all` and `--no-configuration-cache`: no warning, no deprecation)*

## Task [05-demo-backend-for-screenshots]

The local backend can show a staged spring day and a year of pollen history, and a demo account
with a year of diary answers, so the app's five screenshot screens look meaningful in any season.
Production refuses to start with the demo switch on, and the deploy never ships the seeding script.
The capture procedure for both platforms and all four languages is written down.

### Implementation steps

- [x] Add a development-only implementation of the upstream pollen source that generates deterministic files in MeteoSwiss's format: today's hourly readings with a spring profile per station, the year-to-date daily file and the earlier years' daily file with seasonal curves per species
- [x] Add the demo switch to the server configuration: accepted in development, a reported problem in production; wire the demo source in when it is on, with a startup warning
- [x] Tests: generated files parse with the real parser, the hourly file ends today at the current hour under a fixed clock, birch and grasses classify High or above at the chosen stations, output is deterministic, daily files end on the right day; configuration accepts the switch in development and refuses it in production
- [x] Add the seeding script for the dev database: registers the demo account through the local API, inserts a year of diary answers following the demo curve, safe to run twice, never packed by `deploy.sh` (pinned in `DeployFilesTest`)
- [x] Write the capture procedure in `store/README.md`: demo backend and seed, debug app, light mode, emulator with clean status bar, 6.9-inch Simulator with status bar override, language switched in the app, the five screens (Home, All stations, Diary year view, Alarms with three alarms, alarm editor)
- [x] Document the switch in `server/CLAUDE.md` (configuration table) and `README.md` (getting started)

### Acceptance criteria

- [x] With the demo switch on, the Android emulator shows Home with a current reading and birch or grasses High or Very high, and All stations with coloured dots on the map (screenshots) *(Medium_Phone_37, 1080×2400, light, demo backend: Home Zürich "Very high", driven by birch, birch 2604 Very high, grasses 78 High, "Data from 12:00" at 12:02; All stations map with red, orange and ochre dots, list Basel/Bern Very high, Davos Moderate — `captures/store-release/05/01-android-home.png`, `02-android-all-stations.png`)*
- [x] After seeding, the demo account's Diary year view shows answers across 12 months; Alarms shows three alarms and the alarm editor opens on one (screenshots) *(Medium_Phone_37: logged in as demo@polleninfo.invalid, Diary Zürich "Year" 13 Dec 2025 – 12 Dec 2026, answers in every month, worse in the birch and grass seasons; Alarms "3 of 10" (two daily reports, one threshold alert, created in the app) and the editor open on the threshold alert — `03-android-diary-year.png`, `04-android-alarms.png`, `05-android-alarm-editor.png`)*
- [x] Starting the server in production configuration with the demo switch set fails with a message naming the switch (`ServerConfigTest`) *(ServerConfigTest: `production with the demo switch set fails naming the switch whatever its value`, plus `the demo switch is accepted in development either way`, `the demo switch is off when unset in development and in production`, `a malformed demo switch fails in development`; and `:server:run` with POLLENINFO_DEMO=true logged the startup warning)*
- [x] After running the seeding script twice, the demo account has exactly 365 diary entries (`SELECT count(*)`) *(`deploy/demo/seed-demo.sh` run twice against the dev stack: "Registered." then "Registered already; kept."; `SELECT count(*)` = 365, dates 2025-12-13 to 2026-12-12, 13 calendar months)*
- [ ] ~~The same five screens appear on the iPhone Simulator against the demo backend (screenshots)~~ *(skipped in part: iosApp Debug built and installed on the iPhone 17 Simulator, onboarding loaded all 15 stations from the local demo backend — `captures/store-release/05/10-ios-start.png`; driving the five screens needs on-screen taps, and no Simulator UI automation is available here (no idb, computer use off) — a manual capture by the maintainer following `store/README.md`)*

### Quality gates

- [x] `./gradlew :server:test` passes (with Docker) *(619 tests, 0 failures, 0 skipped, with the Docker database tests)*
- [x] `shellcheck` clean on the seeding script *(koalaman/shellcheck:stable in Docker on `demo/seed-demo.sh` and `deploy.sh`: no finding)*
- [x] No Kotlin compiler warning *(`:server:compileKotlin` and `:server:compileTestKotlin` with allWarningsAsErrors passed)*
- [x] No test contacts MeteoSwiss and none sleeps *(DemoPollenServiceTest generates bytes in memory under a MutableClock; no HttpClient, delay or sleep — grep)*

## Task [06-store-graphics]

Both stores' graphics exist in all four languages and pass the size checks: five designed
screenshots per language and store (caption over a real capture from the demo backend), the Google
Play icon and feature graphic — designed on a new "Store" page in the Figma file and exported into
the `:store` module.

### Implementation steps

- [x] Capture the five screens per language on the emulator and the Simulator following the procedure from task 05 *(Medium_Phone_37 1080×2400 and iPhone 17 Pro Max Simulator 1320×2868 against the demo backend; kept in `captures/store-release/06/{android,ios}/<locale>/`)*
- [x] Figma: create the "Store" page — feature graphic, Play icon from the "App Icon" page, and one frame per screenshot × language × store (caption in the app's title font over the Meadow background, the capture in a simple device outline); captions written in English and translated
- [x] Get the maintainer's approval of the English set, then build the other languages
- [x] Export everything at 1× into the store graphics folders (Play screenshots 1080×1920, App Store 1320×2868 without alpha, Play icon 512×512, feature graphic 1024×500 without alpha)
- [x] Add graphics tests to `:store`: every expected image exists per store and language with its exact size, and the ones that must not have alpha have none
- [x] Record the Figma page and export steps in `store/README.md`

### Acceptance criteria

- [x] A wrongly sized image and an App Store screenshot with alpha each fail `:store:check` *(swapped in an App Store-sized file as `play/en-US/01-home.png` and the RGBA iPhone capture as `apple/en-US/01-home.png`: `:store:check` exit 1 with "play/en-US/01-home.png: 1320×2868, expected 1080×1920" and "apple/en-US/01-home.png: has an alpha channel"; restored, exit 0; plus `GraphicsRulesTest`, 6 tests, both sides of each boundary)*
- [x] 40 screenshots exist (5 screens × 4 languages × 2 stores), plus the Play icon and the feature graphic *(`GraphicsTest` passes: 42 files, exact sizes)*
- [x] In every screenshot the caption and the app screen are in the same language; every Home screenshot shows birch or grasses High or Very high *(OCR of all 40 exports: each file's screen heading matches its locale and screen, 0 mismatches; each caption read in that language; all eight Homes on "High" (birch and grasses, no "Very high" on screen) and all eight Diaries on Month, 13 Nov – 12 Dec, after the maintainer asked for both on 2026-12-13)*
- [x] The maintainer approved the English set in Figma (recorded) *(approved by the maintainer on 2026-12-13: Store page, sections "Google Play · en-US" and "App Store · en-US", captions "Pollen right now, / at your station", "All 15 Swiss stations / at a glance", "See how pollen affects / how you feel", "Daily reports / and pollen alerts", "Alerts for the pollen / you react to")*

### Quality gates

- [x] `./gradlew :store:check` passes *(27 tests, 0 failures)*
- [x] No Kotlin compiler warning *(`:store` compiles its tests with allWarningsAsErrors)*
- [x] All images are PNG; no screenshot exceeds 8 MB and the Play icon does not exceed 1 MB *(42 PNG files, the largest 1.15 MB, Play icon 158 KB)*

## Task [07-publishing-runbook]

The maintainer can publish by hand on both stores by following the runbook, and the release
procedure includes the store uploads and the switch of the website's store badges. Google Play:
signing, app creation, listing and forms from `:store`, the closed track open in Switzerland and
North Macedonia, testers, the 14-day rule, the feedback log, the production-access application and
production in Switzerland only. App Store: app record, privacy label, age rating, archive and
upload from Xcode, TestFlight, review information with the review account, Switzerland only. This
task closes the feature with every gate.

### Implementation steps

- [x] Replace "Before a public Play release" in `deploy/README.md` with "Publishing to Google Play" (Play App Signing with the existing keystore as upload key, creating the app, listing and graphics from `:store`, every App content form, closed track countries and testers, opt-in link, 14 days, feedback log, production-access questionnaire, production for Switzerland only, R8 mapping); fix every link to the old anchor *(new `## Publishing to Google Play`, 14 steps; the old section removed, its one textual reference in "iPhone: crash reporting" rewritten; no other file named it)*
- [x] Add "Publishing to the App Store" (app record with bundle id, App Privacy and age rating from the forms, availability Switzerland only, Xcode Archive → Distribute, TestFlight, review information with the review account and notes, submission, release) *(new `## Publishing to the App Store`, 12 steps)*
- [x] Extend "Cutting a release" *(steps 1, 6, 7, 8: release notes and `MARKETING_VERSION` in the feature pull request, Play upload, App Store upload, changed texts and forms)* with the store uploads and the release notes from `:store`
- [x] Document switching a store badge *(`#### Switching a store badge to live` under "The website", with the live markup; also `#### Putting the website live`, which both publishing sections reference as their first step)* from "Coming soon" to live on the website, then deploying the website
- [x] Go live (moved from task 02, the feature's one deploy): the maintainer runs `deploy/deploy.sh` with the currently deployed sha from this branch's last commit (DNS for the apex and `www` set and propagated since 2026-12-13); restart Caddy as documented if the website does not answer. The runbook puts this before the first console step that needs the privacy-policy or deletion URL *(deployed by the maintainer on 2026-12-13 with the running tag, from commit `1b9f52b`, Caddy restarted; the runbook's "Putting the website live" is step 1 of both publishing sections)*
- [x] Update `README.md` *(README CI paragraph: manual store publishing with links; `store/README.md` links the three runbook sections; `web/CLAUDE.md` names the badge procedure; `.claude/rules/build-and-ci.md` says store uploads are manual; `.claude/rules/push-and-crash.md` pointed release disclosures at the removed section — now `store/forms/` and the privacy policy. Root `CLAUDE.md`, `server/CLAUDE.md`, `composeApp/CLAUDE.md`, `ios-wrapper.md`, `screens.md` checked: nothing about publishing to change)* (release overview mentions the manual store publishing) and check every instruction file touched by this feature is in step with the code

### Acceptance criteria

- [x] Each step of acceptance tests 27 and 28 *(AT 27 → "Publishing to Google Play": signed build = steps 7 (Play App Signing, keystore as upload key) + 8 (CI-signed `.aab`); reaches the closed test = 9.3–9.5; testers in Switzerland and North Macedonia = 9.1 (countries), 9.2 (list), 10 (opt-in link, install); 14 days and feedback log = 11; later production = 12 (application) + 13; Switzerland only = 13. Prerequisites: 1 (website), 2–6 (account, app, listing, forms). AT 28 → "Publishing to the App Store": iPhone build reaches TestFlight = 7 + 8; privacy label = 4; age rating = 3; review account and reviewer notes = 9; submitted for review = 10; Switzerland only = 5; release = 11. Every clause has a step)* of the requirements maps to a numbered step in the runbook (checked and recorded in the evidence)
- [x] "Cutting a release" lists *(steps 6 "Google Play upload", 7 "App Store upload", both pasting `store/listing/<locale>/release-notes.txt`; step 1 writes them)* the Play upload, the App Store upload and pasting the release notes from the store module
- [x] Switching the Play badge to live in all four *(Play badge switched to an `<a data-state="live" href="https://play.google.com/store/apps/details?id=ch.stenzel.tim.polleninfo">` in en, de, fr, it: `:web:check --rerun-tasks` exit 0; only in `de`: exit 1, 50 tests 1 failed, "the play badge differs between the languages: {en=soon, de=live, fr=soon, it=soon}"; reverted, `git status` clean for `web/src/site`)* languages with the official URL passes `:web:check`; switching it in only one language fails it
- [x] In production, `curl -I` shows `https://polleninfo.ch/en/` and `/en/privacy/` answering 200 with a valid certificate, `https://www.polleninfo.ch` and `http://polleninfo.ch` redirecting to the HTTPS apex, and `https://api.polleninfo.ch/health` still answering `OK` (moved from task 02) *(2026-12-13, after the maintainer deployed the running tag from this branch and restarted Caddy: `https://polleninfo.ch/en/` and `/en/privacy/` HTTP/2 200, curl verify 0; certificates Let's Encrypt for `polleninfo.ch` and `www.polleninfo.ch`, valid 13 Dec 2026 – 13 Mar 2027; `https://www.polleninfo.ch/en/` 301 → `https://polleninfo.ch/en/`; `http://polleninfo.ch/en/` 301 → `https://polleninfo.ch/en/`; `/` 302 → `/en/` with `Vary: Accept-Language` and the CSP, no `Set-Cookie`; `https://api.polleninfo.ch/health` `OK`)*
- [x] The runbook names no password *(added lines scanned: emails only the published contact `app.dev.t3s@gmail.com` and the existing operator login `tim@api.polleninfo.ch`; passwords only as "from the password manager"; no team id, no Apple ID digits, no phone; the developer name is the Impressum's)*, no team id and no personal identifier besides the published contact

### Quality gates

- [x] `./gradlew :composeApp:testAndroidHostTest :server:test *(exit 0: app 887, server 620, web 50, store 27 tests, 0 failures)* :web:check :store:check :composeApp:checkTranslations :composeApp:compileTestKotlinIosSimulatorArm64` pass
- [x] `./gradlew :androidApp:lintRelease` passes *(lint exit 0; xcodebuild Debug and Release `** BUILD SUCCEEDED **`)*; unsigned Simulator `xcodebuild` passes for Debug and Release
- [x] Every Markdown link and anchor *(script over `deploy/README.md`, `README.md`, `store/README.md`, `web/CLAUDE.md`, `.claude/rules/push-and-crash.md`, `.claude/rules/build-and-ci.md`: 102 relative links, 0 broken; it reports a deliberately broken anchor; no file references `#before-a-public-play-release`)* in the changed files resolves
