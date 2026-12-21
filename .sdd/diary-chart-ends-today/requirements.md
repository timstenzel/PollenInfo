# Diary chart ends today

## Problem Statement

A signed-in user answers "How do you feel today?" on Home, opens the Diary, and does not find the
answer. The Diary's chart covers the last week, month or year **ending yesterday**, so today's
answer only appears the next day. The diary feels unresponsive: the one thing the user just did is
the one thing the chart does not show.

Today was left out on purpose: the daily pollen average for a day only exists once the day is over,
so a chart ending today always ends on a day without pollen values. That reason holds for pollen,
not for the user's own answer.

## Solution

The Diary's chart ends **today**. Each period keeps its length — a week is 7 days, a month 30 days,
a year 365 days — and its last day is today rather than yesterday.

- Today's feeling, once answered, is drawn as a dot at the chart's right edge, on the same scale as
  every other day's feeling.
- Today's pollen is not drawn. Every pollen line ends at yesterday and shows a gap on today, exactly
  as it does on any other day without a value. Today's live hourly reading is not used: it is a
  different kind of value (a partial day, classified with daily bands) and would mislead.
- Today is not marked specially: no "Today" label, no explanatory note. The date labels, the chart
  title's date range and the screen reader description follow the new period on their own.
- An answer given on Home appears in the Diary at once, even when the Diary had already been
  opened earlier in the session — without the Diary reloading or showing a loading state.

The backend's pollen history follows the same period, so the app and the backend keep agreeing on
which days a chart covers.

## User Stories

1. As a signed-in user, I want today's answer to appear in the Diary chart, so that I see my entry the moment I have made it.
2. As a signed-in user, I want the chart's last day to be today, so that the chart reads as "up to now".
3. As a signed-in user, I want the week view to show the last seven days including today, so that a week still means seven days.
4. As a signed-in user, I want the month view to show the last 30 days including today, so that the period length I am used to stays the same.
5. As a signed-in user, I want the year view to show the last 365 days including today, so that the period length I am used to stays the same.
6. As a signed-in user, I want today's pollen lines to stop at yesterday, so that the chart never shows a pollen value that does not exist yet.
7. As a signed-in user, I want today's missing pollen value to look like any other missing day, so that the chart stays consistent and is not cluttered with special notes.
8. As a signed-in user, I want today's feeling dot to sit at the same height as the matching pollen level, so that I can compare my feeling with pollen exactly as on other days.
9. As a signed-in user, I want the chart's title to name the period ending today, so that the title matches what is drawn.
10. As a signed-in user, I want the date labels to include today where the period's labelling rule puts a label on the last day, so that the right edge of the chart is anchored.
11. As a signed-in user who answers on Home after already looking at the Diary, I want my answer to appear in the Diary when I switch back, so that I do not have to change the period or restart the app to see it.
12. As a signed-in user, I want my answer from Home to appear in the Diary without a loading indicator, so that the screen does not flicker for something the app already knows.
13. As a signed-in user who answered today on another phone, I want the Diary to show that answer once it loads, so that my account's answer is the one shown.
14. As a signed-in user who tries to answer a second time today, I want the Diary to keep showing the first answer, so that the chart matches the rule that the first answer of a day is final.
15. As a signed-in user who has not answered today, I want today to show neither a dot nor pollen, so that an unanswered day looks unanswered.
16. As a signed-in user looking at another station than my home station, I want today's answer to appear there too, so that my feeling is shown whatever station I compare it with.
17. As a signed-in user with some pollen types unchecked, I want today's dot to appear regardless, so that the feeling line does not depend on the type filter.
18. As a signed-in user whose Diary stays open across midnight, I want an answer for the new day not to be placed into yesterday's chart, so that no dot ever lands on a wrong date.
19. As a signed-in user whose Diary failed to load, I want an answer given on Home not to change the error screen, so that the Retry behaviour stays predictable.
20. As a signed-in user who is in the middle of switching station or period, I want the new chart to include today's answer, so that switching never loses it.
21. As a screen reader user, I want the chart's description to keep naming the period ("last 7 days"), so that nothing changes in how the chart is announced.
22. As a user who is not signed in, I want the Diary gate to stay as it is, so that nothing about the signed-out experience changes.
23. As an iPhone user, I want the same behaviour as on Android, so that both apps tell the same story.
24. As the maintainer, I want the backend's history to cover the same days as the Diary asks answers for, so that the app never has to invent a day.
25. As the maintainer, I want the history to still list every date of the period, today included with no values, so that clients never have to line up dates themselves.
26. As the maintainer, I want last year's data to be fetched only when the period actually reaches into last year, so that the backend does no more work than needed.
27. As the maintainer, I want the rule files describing the Diary and the history endpoint to say "ending today", so that documentation and code agree.

## User Acceptance Tests

1. Given a signed-in user who has answered today on Home, when they open the Diary for the first time this session, then the chart's rightmost day is today and shows today's feeling dot.
2. Given a signed-in user whose Diary is already showing a chart, when they answer "How do you feel today?" on Home and switch to the Diary tab, then today's feeling dot is shown without a loading indicator.
3. Given a signed-in user who has not answered today, when they open the Diary, then today is the chart's last day and shows no feeling dot and no pollen value.
4. Given a signed-in user on the Diary, when they look at the right edge of any pollen line, then the line ends at yesterday and does not reach today.
5. Given the Week period, when the chart is shown, then it covers seven days, the last being today, and the last weekday label is today's weekday.
6. Given the Month period, when the chart is shown, then it covers 30 days ending today and today carries a date label.
7. Given the Year period, when the chart is shown, then it covers 365 days ending today.
8. Given any period, when the chart is shown, then the date range in the chart's title ends with today's date.
9. Given a user who already answered today, when they try to answer again on Home, then the Diary keeps showing the first answer's dot.
10. Given a signed-in user on the Diary with another station than their home station selected, when they answer on Home and return, then today's dot appears on that station's chart.
11. Given a Diary showing an error, when the user answers on Home and returns, then the error is still shown, and Retry loads a chart that includes today's dot.
12. Given a screen reader, when it focuses the chart, then it announces the same description as before ("… last 30 days").
13. Given the same account on an iPhone, when the acceptance tests above are repeated, then the outcomes are the same.

## Definition of Done

- All user acceptance tests pass on Android and on iOS.
- The pollen history from the backend covers the selected period ending today, with every date present and today without values.
- The Diary never shows a pollen value for today.
- No new text is shown to the user, so no new translations are needed.
- No regression in the Diary's other behaviour (station and period choice, type filter, gate, error and Retry) or on Home's feeling question.
- All app and server automated tests pass, the app compiles for iOS, and no compiler or lint warnings are introduced.
- The project's rule files that describe the Diary and the history endpoint say "ending today".
- The pull request includes a screenshot of the Diary showing today's feeling dot with the pollen lines ending at yesterday.

## Out of Scope

- Plotting today's pollen from the live hourly reading, or any estimate of today's daily value.
- Labelling today specially on the chart or adding a note about today's missing pollen.
- Reloading the Diary on every tab switch, or when the day changes while the screen is open.
- Changing period lengths, adding periods, or changing how date labels are thinned.
- Changing how or when the user answers the feeling question, or allowing a changed answer.
- Changes to Figma (the chart component's look is unchanged).
- Compatibility with app builds released before this change (production has no users).

## Further Notes

- The "first answer of the day is final" rule means an answer given on Home reaches the Diary at
  most once per day; there is no "changed answer" case to handle.
- If the Diary stays open over midnight, its period still ends on the day it was loaded; an answer
  for the new day falls outside it and is ignored until the next load. This matches today's
  behaviour of not reloading on its own.
- Store screenshots made in the backend's demo mode will show today's pollen gap; that is accepted.

---

## Technical Annex
> Written against codebase as of: 2026-12-21

### Architectural Decisions

**Server (`:server`)**

- `pollen/history/HistoryRange.kt` — `historyWindow(range: HistoryRange, today: LocalDate): ClosedRange<LocalDate>`
  keeps its signature and returns `today.minusDays(range.days - 1L)..today`. Its KDoc and that of
  `HistoryRange` change from "ending yesterday" to "ending today", stating that today's values are
  always missing (the publisher's `d_recent` has no row for the running day) and are returned as
  `null`.
- `pollen/history/HistoryService.kt` — no logic change. `classify` already emits one `HistoryDay`
  per window date with `null` for every species without a row, so today comes back all-`null`. The
  check `window.start < today.withDayOfYear(1)` that pulls in `d_historical` now triggers one day
  later in the year (e.g. a 7-day window on 7 January no longer reaches into last year; on 6 January
  it does). `loadHistorical`'s `firstUsable` (1 January of last year) still covers the earliest
  possible window start.
- `pollen/PollenRoutes.kt` — KDoc of the `/history` route: "ending today". Wire shape
  (`{stationAbbr, range, from, until, days: [...]}`) unchanged; `until` is now today.
- `server/CLAUDE.md` — REST table row and the `/history` paragraph: "7/30/365 days ending **today**
  in `SWISS_ZONE` … today always without values".

**App (`:composeApp`)**

- `feature/diary/presentation/DiaryViewModel.kt` — `internal fun historyWindow(range, today)` returns
  `today.minus(DatePeriod(days = range.days - 1))..today`, mirroring the server; KDoc updated.
- `core/diary/domain/repository/DiaryRepository.kt` — new member:

  ```kotlin
  /**
   * Every answer [record] got back from the backend — the stored one, which on a second try the
   * same day is the first answer — as it arrives. Nothing is replayed; a failed send emits nothing.
   */
  val recorded: Flow<DiaryEntry>
  ```

- `core/diary/data/repository/DiaryRepositoryImpl.kt` — a private
  `MutableSharedFlow<DiaryEntry>(extraBufferCapacity = 1)` (no replay); `record` emits the entry on
  `Result.Success` only. Bound as `single<DiaryRepository>` in `core/di/AppModule.kt` already, so
  `HomeViewModel` (the only caller of `record`) and `DiaryViewModel` share one instance.
- `DiaryViewModel`:
  - `withEntries` drops the `it.date < today` filter; keeps `it.date in history.from..history.until`.
  - In `init`, collects `diaryRepository.recorded`: when `_uiState.value` is `DiaryUiState.Content`
    and the entry's date is inside `history.from..history.until` and not yet in `entries`, the state
    becomes `content.copy(entries = (entries + entry).sortedBy { it.date })`. Any other state
    (`Loading`, `Error`, `SignedOut`, or `Content` with `isLoading`) is left unchanged. No request
    is made. *(Changed in task 02:)* while a load runs the answer is kept and merged into that
    load's result, because its `entries(...)` request may have returned before the answer was given;
    `Error` and `SignedOut` ignore it, the next load asks for it.
  - KDoc: remove "Today's answer is never drawn … no answer joins the graph between loads"; describe
    the window ending today and answers from `recorded` joining the shown chart.
- `feature/diary/presentation/DiaryUiState.kt` — KDoc of `entries`: today's answer is included.
- `feature/diary/chart/DiaryChartGeometry.kt` — no logic change (missing values are gaps already);
  the `dateTickIndices` comment "so yesterday is always labelled" becomes "so today is always
  labelled".
- `commonTest/.../core/diary/FakeDiaryRepository.kt` — implements `recorded` with the same semantics
  (emits the stored entry, first-answer-is-final preserved; nothing on `recordFailure`).

**Rule files**

- `.claude/rules/screens.md`, Diary: replace "today is never plotted" with "the window ends today:
  today's answer is drawn, its pollen is a gap; an answer recorded on Home joins a shown chart via
  `DiaryRepository.recorded`, without a load".
- `composeApp/CLAUDE.md`, `core/` table row `diary`: `DiaryRepository` (`record`, `today`,
  `entries`, `recorded`).

### Automated Testing Decisions

Good tests here pin observable behaviour: the dates a window covers, what `/history` returns for
those dates, which requests the ViewModel makes, and what `DiaryUiState` holds — not how the flow is
wired internally. Test names are backtick sentences without commas; no mocking framework; no test
contacts MeteoSwiss; time comes from `MutableClock` (server) or a fixed `Clock` (app).

- **`server/.../pollen/history/HistoryWindowTest`** (unit): each range ends on `today` and has 7,
  30, 365 dates; windows across a month end and across 1 January; leap year for `YEAR`.
- **`server/.../pollen/history/HistoryServiceTest`** (unit, fake `PollenService`, `MutableClock`):
  the last day is today with every species `null` even when the recent file has data up to
  yesterday; `until == today`; `d_historical` is fetched for a window starting on 31 December and
  not for one starting on 1 January — both sides of the boundary (`SpeciesThresholdsTest` is the
  model for pinning both sides). Existing assertions about "ending yesterday" are updated.
- **App `historyWindow`** (unit, in `DiaryViewModelTest` or its own `HistoryWindowTest` in
  `feature/diary/presentation`): same cases as the server's, so the two stay in step.
- **`core/diary/data/repository/DiaryRepositoryImplTest`** (real `HttpClient` on `MockEngine`):
  `recorded` emits the stored entry on `201`; emits the *first* answer on `200`; emits nothing on a
  failure (5xx, `401`) and nothing without a session.
- **`feature/diary/presentation/DiaryViewModelTest`** (`StandardTestDispatcher`, fakes, gates):
  entries are requested up to today; today's stored answer is in `Content.entries`; an answer
  recorded through the shared `FakeDiaryRepository` after content is shown joins `entries` with no
  further history or entries request and no `isLoading`; an answer dated outside the window is
  ignored; an answer arriving during `Loading`, `Error` or `SignedOut` changes nothing; a load in
  flight (held by `entriesGate`) still ends with today's answer.
- **`feature/diary/chart/DiaryChartGeometryTest`** (unit): with a last day whose levels are all
  missing and an entry for it, no species run reaches the last x, while the feeling line has a dot
  at the last x.

Prior art: `HistoryWindowTest`, `HistoryServiceTest`, `DiaryRepositoryImplTest`,
`DiaryViewModelTest`, `DiaryChartGeometryTest`, `HomeViewModelTest` (gates for intermediate states).
