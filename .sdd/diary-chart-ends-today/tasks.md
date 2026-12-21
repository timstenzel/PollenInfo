# Tasks: Diary chart ends today

Requirements: `requirements.md` (same folder). Branch: `feature/diary-chart-ends-today` from
`origin/develop`; first commit is this folder.

## Task [01-chart-ends-today]

The Diary's chart covers 7, 30 or 365 days ending **today** instead of yesterday, end to end: the
backend's `/history` returns the period ending today (today present, every pollen value empty), the
app asks the account's answers for the same days, keeps today's answer, and the chart draws today's
feeling dot while every pollen line ends at yesterday. After this task a user who answered on Home
sees today's dot the next time the Diary loads (first open, Retry, another station or period).

### Implementation steps

- [x] Server: make the history window end today (same length per range); update its KDoc and that of the range type ("ending today", today always without values)
- [x] Server: update the `/history` route's KDoc; confirm the history service needs no logic change (today comes back with every taxon empty) and that the check for reading last year's file now triggers when the window starts on or before 31 December
- [x] Server tests: rewrite the window tests to "ending today" (lengths, month end, 1 January, leap day); update the history service tests (last day is today with every taxon empty even when the recent file has yesterday's row, Swiss-midnight cases, last year's file read for a window starting 31 December and not for one starting 1 January); update the three `/history` route tests that say "ending yesterday"
- [x] App: make the Diary's history window end today, mirroring the server; stop dropping today's answer when building the chart's entries; update the KDoc of the app's window function, the ViewModel and the UI state's `entries`
- [x] App tests: move the default test history and the ViewModel test's window to end on the test's today; replace "the entry for today is left out…" with a test that today's answer is kept; update the window/request tests (week, month, year end today; Swiss midnight on both sides)
- [x] Chart geometry: add a test that a last day with every pollen value missing and an answer yields no species point at the last x but a feeling dot there, also when no pollen type is checked; check the week and month date ticks include the last day; update the date-tick comment ("so today is always labelled")
- [x] Docs: `server/CLAUDE.md` (REST table row and `/history` paragraph), `.claude/rules/screens.md` (Diary: window ends today, today's answer drawn, its pollen a gap)

### Acceptance criteria

- [x] `/history?range=week|month|year` returns 7/30/365 consecutive dates whose last date (`until`) is today's Swiss date, today carrying all seven taxa with no value and no severity (server tests) *(HistoryWindowTest: `every range ends today`, `every range covers exactly its number of days`; HistoryServiceTest: `today is the last day with every taxon empty while yesterday has its values`, `today is the Swiss date just after Swiss midnight…`; PollenRoutesTest: `history returns thirty consecutive days ending today oldest first`, `history for a week returns seven days ending today`, `history for a year returns 365 days ending today`, `history concentration and severity are null together on a day without a value`; live stack: `curl …/PZH/history?range=week` → 2026-12-15…2026-12-21, 21 Dec all `null`)*
- [x] Last year's file is read for a window starting 31 December and not for one starting 1 January (server test pinning both sides) *(HistoryServiceTest: `a month starting on 31 December reads the earlier years` (29 Jan), `a month starting on 1 January does not read the earlier years` (30 Jan))*
- [x] The Diary asks the account's answers from the window's first day up to today for each range, on both sides of Swiss midnight (app test) *(DiaryViewModelTest: `history and answers are requested together for the same window`, `answers are requested again with every history on retry station change and range change` (month and week), `a year asks for the 365 days ending today`, `the answers asked for end on the Swiss today either side of Swiss midnight`)*
- [x] An answer stored for today is in the chart's entries after a load; answers outside the window are not (app test) *(DiaryViewModelTest: `today's answer is on the chart's last day`, `content carries only the entries on the days of the history`, `reports no entries when the window holds none`)*
- [x] In the chart geometry, today's feeling dot is at the right edge and no pollen line reaches it, with all types checked and with none checked (app test) *(DiaryChartGeometryTest: `today without pollen values keeps its answer's dot at the right edge while no line reaches it`, `today's answer is drawn with no pollen type checked`)*
- [x] The week's and the month's date ticks include the last day, today (app test) *(DiaryChartGeometryTest: `a week has a date tick on every day`, `a month has a date tick every seven days ending on the last day` (last tick at x = width), and the new today test's last tick at the right edge)*
- [x] The existing Diary tests for the signed-out gate and the screen reader description pass unchanged *(DiaryViewModelTest: `signed out is SignedOut and fetches no station species or history` and the other session tests; DiaryChartGeometryTest: `the description passes the species count as its quantity and argument`, `the description follows the range` — not edited, passing on the JVM and on the iOS Simulator)*
- [ ] ~~On an emulator against the local backend, the Diary's chart ends today: the title's range ends on today's date, today's dot is shown for an answered day, the pollen lines stop one day earlier (screenshot); the same on the iOS Simulator (screenshot)~~ *(skipped in part: Android met — Medium_Phone_37 against `:server:run`, Bern, answered "Bad" on Home on 21 Dec 2026: month "22 Nov – 21 Dec" and week "15 Dec – 21 Dec" (Tue…Mon) show the dot at the right edge level with High/Bad and the pollen lines ending a day earlier, light and dark (`captures/diary-chart-ends-today/01-chart-ends-today/06-diary-*.png`); iOS: the shared code passes `:composeApp:iosSimulatorArm64Test` (67 classes, 0 failures), but the Simulator's UI could not be driven from here (onboarding and login need taps) — an iPhone screenshot needs a manual check)*

### Quality gates

- [x] `./gradlew :server:test` passes *(622 tests, 0 failures, Docker running)*
- [x] `./gradlew :composeApp:testAndroidHostTest` passes *(67 classes, 0 failures)*
- [x] `./gradlew :composeApp:compileTestKotlinIosSimulatorArm64` passes *(and `iosSimulatorArm64Test`: 0 failures)*
- [x] `./gradlew :androidApp:lintRelease` passes
- [x] No compiler warnings (builds run with warnings as errors)
- [x] `grep -n -i yesterday` finds nothing in the server's `HistoryRange.kt` and `PollenRoutes.kt`, the app's `DiaryViewModel.kt`, `DiaryUiState.kt` and `DiaryChartGeometry.kt`, nor in the Diary paragraph of `.claude/rules/screens.md` or the `/history` lines of `server/CLAUDE.md` (hits elsewhere — the upstream file's "up to yesterday", `HistoryService`'s cache comment — describe the publisher and stay) *(no hit in the named files; `server/CLAUDE.md`'s only one is the `d_recent` file row)*

## Task [02-home-answer-joins-open-diary]

An answer given on Home reaches a Diary that is already showing a chart, at once and without a
reload: the diary repository announces every answer it got back from the backend, and the Diary
adds it to the shown chart when its date is inside the period and not shown yet. Nothing changes
while the Diary is loading, failed or signed out; a running load brings the answer itself.

### Implementation steps

- [x] Diary repository: add `recorded: Flow<DiaryEntry>` — emits the entry the backend returned from `record` (`201` stored, `200` the day's first answer), on success only, no replay; the implementation is the shared Koin single, so Home and the Diary see the same flow
- [x] Test fake: implement `recorded` with the same semantics (first answer final, nothing on a failure)
- [x] Diary ViewModel: collect `recorded`; when the state is content not loading, the date is inside the shown history and not yet among the entries, add it (entries kept in date order); otherwise do nothing; never request anything
- [x] Repository tests (`MockEngine`): emits on `201`, emits the first answer on `200`, emits nothing on a 5xx, a `401` or without a session
- [x] ViewModel tests: an answer recorded after content is shown joins the entries with no further history or answers request and no loading flag, also with another station than the home station chosen; one dated outside the window is ignored; one whose date is already among the entries changes nothing; one arriving during `Error` or `SignedOut` changes nothing; one arriving during `Loading` or a content reload (`isLoading`) leaves the state as it is and lands with that load's result (also when its answers request had already returned — changed from the annex, which would have lost it); a load held open by the entries gate still ends with today's answer; after an `Error`, Retry loads a chart with today's answer
- [x] Docs: ViewModel KDoc (answers from `recorded` join the shown chart), `.claude/rules/screens.md` Diary paragraph, `composeApp/CLAUDE.md` `core/diary` row (`recorded`)

### Acceptance criteria

- [x] `recorded` emits the stored answer for a `201` and the day's first answer for a `200`, and nothing for a failed send or without a session (repository tests) *(DiaryRepositoryImplTest: `recorded emits the stored answer of a 201`, `recorded emits the first answer of a 200 rather than the one sent`, `recorded emits nothing for a server error`, `… for a 401`, `… without a session`, `recorded replays nothing to a later collector`; 24 tests, 0 failures on the JVM and the iOS Simulator)*
- [x] With the Diary showing a chart, an answer recorded through the shared repository appears in its entries without another history or answers request and without `isLoading` (ViewModel test) *(DiaryViewModelTest: `an answer recorded while the chart is shown joins it without a request or loading`)*
- [x] The same holds with another station than the home station chosen (ViewModel test) *(`an answer recorded while another station is shown joins its chart`)*
- [x] An answer dated outside the shown window, one already among the entries, or one arriving while the Diary is `Loading`, reloading, `Error` or `SignedOut`, leaves the state unchanged; Retry after an `Error` shows today's answer (ViewModel tests) *(`an answer for a day after the shown window is ignored`, `an answer already among the entries changes nothing`, `an answer recorded during the first load leaves Loading and lands with the load`, `a load held by the answers request still ends with today's answer`, `an answer recorded during a reload keeps the old chart unchanged and lands with the new one`, `an answer recorded during Error leaves it and Retry shows the answer`, `an answer recorded while signed out leaves SignedOut`, `a failed recording changes nothing`; 61 tests, 0 failures on the JVM and the iOS Simulator. During a load the state is unchanged and the answer lands with the load's result)*
- [ ] ~~On an emulator: open the Diary, switch to Home, answer "How do you feel today?", switch back — today's dot is shown with no loading indicator (screenshot); the same on the iOS Simulator (screenshot)~~ *(skipped in part: Android met — Medium_Phone_37 against `:server:run`, Bern, 21 Dec 2026: Diary month without a dot, Home answered "Bad", back on the Diary the dot is at the right edge level with High/Bad already mid-crossfade (0.3 s) and no skeleton (`captures/diary-chart-ends-today/02-home-answer-joins-open-diary/01-diary-before.png`, `03-…immediate.png`, `04-diary-after.png`); iOS: the shared code passes `:composeApp:iosSimulatorArm64Test`, but the Simulator's UI could not be driven from here — an iPhone screenshot needs a manual check)*
- [x] The pull request into `develop` is opened with the `open-pull-request` skill, its Visual evidence holding the screenshots of both tasks *(#75, three emulator screenshots linked by the evidence commit's SHA, links answer 200)*

### Quality gates

- [x] `./gradlew :composeApp:testAndroidHostTest` passes *(67 classes, 928 tests, 0 failures)*
- [x] `./gradlew :composeApp:compileTestKotlinIosSimulatorArm64` passes *(and `iosSimulatorArm64Test`: 0 failures)*
- [x] `./gradlew :androidApp:lintRelease` passes
- [x] No compiler warnings (builds run with warnings as errors)
