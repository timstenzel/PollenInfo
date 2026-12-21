# Tasks: A wider diary graph (issue #61)

Derived from `requirements.md`. The Technical Annex was verified against the codebase on 2026-12-21
(`origin/develop`, `c5b271d`): `DiaryChart`, `DiaryChartGeometry`, `FeelingIcons.kt`
(`Feeling.icon()`) and `SeverityLabel.kt` (`labelResource()`) exist as described; no conflict.

Each task is visible on its own in the Diary on both platforms; the before screenshots (small
device, week/month/year) are taken before task 01 changes anything.

Quality gates (apply to every task, repeated per task for checking off):

- **QG-app**: `./gradlew :composeApp:testAndroidHostTest` and `./gradlew :composeApp:compileTestKotlinIosSimulatorArm64` pass.
- **QG-lint**: `./gradlew :androidApp:lintRelease` passes (no warning).
- **QG-l10n**: `./gradlew :composeApp:checkTranslations` passes.
- **QG-docs**: the Diary paragraph of `.claude/rules/screens.md` describes the chart as built.

---

## Task 01-feeling-faces-on-right-axis

The diary graph's right axis shows the four feeling faces instead of the feeling words, in the
feeling line's colour, each at the height of the level it shares; the right gutter shrinks to the
face's width, so the plot grows on every device and in every language.

### Implementation steps

- [x] Take before screenshots of the Diary (week, month, year) on a small Android emulator ~~and an iOS Simulator~~ *(Android only, decided with the maintainer 2026-12-21: no tap automation for the Simulator; the chart is shared Compose canvas code)*
- [x] Draw one face per feeling at its feeling tick, tinted with the feeling colour, sized with the font scale
- [x] Size the end gutter and the top inset from the face instead of the feeling words; drop the feeling-word measuring
- [x] Update the chart's KDoc and the Diary paragraph in `.claude/rules/screens.md` (faces on the right axis)

### Acceptance criteria

- [x] The right axis shows four faces and no feeling words, in the feeling line's colour (screenshot, Android ~~and iOS~~) *(Medium_Phone_37 at 360 dp (`wm density 480`), `01/android-{en,de}-{week,month,year}.png`; face ring and feeling dot both `#2E5B3B`; iOS left out as decided above)*
- [x] The saddest face is level with the Very high grid line and the happiest with the Low grid line (screenshot) *(`01/android-en-month.png`: faces centred at y 914/1047/1180/1313, grid lines at the same y)*
- [x] The plot is wider than in the before screenshot of the same view and device *(month, English: x 308→748 px before, 308→890 px after; year, German: 308→705 before, 305→890 after)*
- [x] At the largest font size the faces and words are not clipped (screenshot) *(`01/android-en-month-font130.png`, font scale 1.3: faces grown with the words, nothing cut off)*
- [x] The graph's spoken description is unchanged (accessibility tree) *(`01/android-en-year.xml`: one node, content-desc "Graph of your diary and 7 pollen types, last 12 months"; `diaryChartDescription` untouched)*

### Quality gates

- [x] QG-app
- [x] QG-lint
- [x] QG-l10n
- [x] QG-docs

---

## Task 02-short-severity-words

The diary graph's left axis labels the five levels with the short words of the requirements' table
in English, German, French and Italian; the full severity words stay everywhere else in the app.

### Implementation steps

- [x] Add the five `diary_chart_level_*` strings in all four languages
- [x] Map each severity to its short word and use it for the chart's level labels
- [x] Test the mapping (`DiaryLevelLabelTest`)
- [x] Update the Diary paragraph in `.claude/rules/screens.md` (short level words)

### Acceptance criteria

- [x] `DiaryLevelLabelTest`: every severity maps to its own short word, none to the full word's resource *(`each level has its own short word on the chart`, `the chart never shows the full severity word`: 2 tests, 0 failures)*
- [x] In English the levels read None, Low, Mod., High, V.high bottom to top (screenshot) *(`02/android-en-{week,month,year}.png`)*
- [x] In German the levels read Kein, Ger., Mäss., Hoch, S.hoch (screenshot); French and Italian strings match the table *(`02/android-{de,fr,it}-month.png`: Nul/Faib./Mod./Élev./T.élev. and Ness./Bas./Mod./Alto/M.alto)*
- [x] Home still shows the full severity word (screenshot) *(`02/android-en-home.png`: gauge "None" — the only level Bern has in December, so its full and short word coincide; Home still goes through the untouched `label()`, and the test above pins that the chart's words are other resources)*
- [x] Date labels still never overlap and the most recent date is labelled (screenshot, month view) *(`02/android-{en,fr,it}-month.png`: five dates 23 Nov…21 Dec, now all fit; German three, none touching; 21 Dec labelled in each)*

### Quality gates

- [x] QG-app
- [x] QG-lint
- [x] QG-l10n
- [x] QG-docs

---

## Task 03-thinner-lines-by-range

The diary graph draws its species lines, feeling line and feeling dots by range: week as today,
month thinner, year thinnest, so a year of data stays readable as separate lines and a single
answered day is still a visible dot.

### Implementation steps

- [x] Add the pure range → strokes rule (`diaryChartStrokes`) with the annex's values
- [x] Test it (`DiaryChartStrokesTest`)
- [x] Draw the chart with the strokes of the shown range, replacing the fixed width constants
- [x] Update the Diary paragraph in `.claude/rules/screens.md` (line widths by range)
- [x] Update the diary chart in Figma ~~'s Components page~~ (faces, short words, thinner lines) *(the chart is drawn in the Screens page's "Diary · Light/Dark" frames, not as a component: short words, the four faces at 16 px in the feeling colour, plot re-spread; they show the week, whose widths are unchanged)*
- [x] Take after screenshots (week, month, year) on the same devices as the before screenshots

### Acceptance criteria

- [x] `DiaryChartStrokesTest`: week keeps 2.5/3/5.5/2 dp; month is strictly thinner than week and strictly thicker than year in every field; the dot always exceeds its ring and the feeling line *(4 tests, 0 failures)*
- [x] The week view's lines look as in the before screenshot (screenshot) *(`before/android-en-week.png` vs `after/android-en-week.png`: same line and dot thickness; all seven weekdays now labelled)*
- [x] The year view's species lines are distinguishable from each other (screenshot, Android ~~and iOS~~) *(`before/android-de-year.png` vs `after/android-de-year.png`: solid colour bands Feb–May are now separate thin lines; iOS left out as decided in task 01)*
- [x] In the year view a single answered day between unanswered days shows a dot (screenshot or test data) *(test data: `DiaryChartGeometryTest` `an isolated answer between two unanswered days is kept as a dot`, and `DiaryChartStrokesTest` keeps the year's dot (3.5 dp radius) wider than its line; the seeded 15 June answer is not separable by eye in the dense test year)*

### Quality gates

- [x] QG-app
- [x] QG-lint
- [x] QG-l10n
- [x] QG-docs
