# Requirements: A wider diary graph (issue #61)

## Problem Statement

On a small phone the diary graph is too narrow to read. The severity words on its left ("Very
high", "Sehr hoch", "Très élevé") and the feeling words on its right ("Very bad", "Sehr schlecht",
"Molto male") each take a wide strip of the card, and what is left for the lines themselves is
little more than half the screen. In the year view, where a whole year of days is squeezed into that
strip, the lines are as thick as in the week view and run together into a band: the graph is not
usable there, and the month view suffers the same way to a lesser degree.

## Solution

The graph gets most of the card's width back and its lines get thinner where they are dense:

- **Right axis: faces instead of feeling words.** The four feelings are shown by the same faces the
  app already uses when it asks "How do you feel today?", in the feeling line's colour, at the
  height of the level they share. A face needs far less room than "Sehr schlecht".
- **Left axis: short severity words.** The five levels are labelled with abbreviations of 4–6
  characters in every language (decided with the maintainer, 2026-12-21):

  | Level | English | German | French | Italian |
  | --- | --- | --- | --- | --- |
  | None | None | Kein | Nul | Ness. |
  | Low | Low | Ger. | Faib. | Bas. |
  | Moderate | Mod. | Mäss. | Mod. | Mod. |
  | High | High | Hoch | Élev. | Alto |
  | Very high | V.high | S.hoch | T.élev. | M.alto |

  The full words stay everywhere else in the app (Home, All stations, alarms).
- **Thinner lines by range.** The week view keeps today's lines; the month view draws them a little
  thinner and the year view thinner still, with smaller feeling dots, so a year of days stays
  readable as separate lines.

Decisions taken with the maintainer on 2026-12-21: faces on the right (not words, not dropping the
axis); abbreviations with a dot on the left (not a "+" form, not numbers, not words inside the
plot); line widths by range (not one thinner width everywhere, not the year alone).

## User Stories

1. As a diary user on a small phone, I want the graph to use most of the card's width, so that I
   can tell one day from the next.
2. As a diary user, I want the year view's lines thin enough to stay apart, so that I can follow one
   pollen type through the season.
3. As a diary user, I want the month view's lines a little thinner, so that four weeks of data stay
   clear.
4. As a diary user, I want the week view to look as it does today, so that the seven days stay bold
   and easy to read.
5. As a diary user, I want my feeling shown by the familiar faces on the graph's right side, so that
   I recognise them from the daily question without reading words.
6. As a diary user, I want each face level with the pollen level it shares (the saddest face with
   "very high"), so that I can compare how I felt with how bad the pollen was.
7. As a diary user, I want the faces in the colour of my feeling line, so that I see they belong to
   it and not to a pollen type.
8. As a diary user, I want the severity levels labelled with short words, so that the labels don't
   take the room the lines need.
9. As a German, French or Italian speaking user, I want those short words in my language, so that
   the graph reads as naturally as the rest of the app.
10. As a diary user, I want the short words to still be recognisable as the levels I know from the
    Home screen, so that I don't need a key.
11. As a diary user, I want the full severity words unchanged everywhere outside the graph, so that
    the rest of the app reads as before.
12. As a diary user, I want the dates below the graph to stay readable and never overlap, so that
    the extra width doesn't make the axis cramped.
13. As a diary user, I want the "Your feeling" legend above the graph kept, so that I still know
    which line is mine.
14. As a screen-reader user, I want the graph announced as before, so that the change in labels
    does not change what I hear.
15. As a diary user with a larger text size, I want the labels to grow with my setting and the graph
    to still fit, so that nothing is cut off.
16. As an iPhone user, I want the same graph as on Android, so that both apps look alike.
17. As a diary user, I want a single answered day between unanswered ones still visible as a dot in
    the year view, so that thinner lines don't hide it.

## User Acceptance Tests

1. Given a signed-in user on a small phone (about 360 dp wide) with diary data, when they open the
   Diary in the year view, then the plot spans visibly more of the card than before and the species
   lines are distinguishable from each other.
2. Given the Diary in the week view, when the user compares it with the previous version, then the
   lines and feeling dots look as thick as before.
3. Given the Diary in the month view, when the user looks at the lines, then they are thinner than
   in the week view and thicker than in the year view.
4. Given the Diary in any view, when the user looks at the right side of the graph, then they see
   four faces instead of feeling words, in the feeling line's colour, the saddest level with the top
   grid line and the happiest with the second-lowest.
5. Given the app in English, when the user looks at the graph's left side, then the levels read
   None, Low, Mod., High, V.high from bottom to top.
6. Given the app in German, French and Italian in turn, when the user opens the Diary, then the
   levels read the short words of the table above in that language.
7. Given the Home screen and All stations, when the user looks at a severity, then it is still the
   full word ("Very high", "Sehr hoch", …).
8. Given the Diary in any view and language, when the user looks at the dates below the graph, then
   no two date labels overlap and the most recent date is labelled.
9. Given a screen reader on, when the user reaches the graph, then it announces the same sentence as
   before ("Graph of your diary and N pollen types, last …").
10. Given the largest system text size, when the user opens the Diary, then no axis label is cut off
    and the graph still has room for its lines.
11. Given the year view with one answered day between unanswered days, when the user looks at that
    day, then a feeling dot is visible.
12. Given the iPhone app, when the user repeats tests 1–6, then the results are the same as on
    Android.

## Definition of Done

- All user acceptance tests pass on Android and iOS.
- The short severity words exist in all four languages and the translation check passes.
- Before and after screenshots of the Diary (week, month, year) on a small device are attached to
  the pull request.
- The diary chart in Figma's Components page shows the faces and short words.
- The diary screen rule that says the chart keeps feeling words on its right axis is updated.
- No regression in the Diary's loading, error and gate states or in the rest of the app; all quality
  gates pass.

## Out of Scope

- Moving the labels outside the card, a legend for the levels, or a horizontally scrollable graph.
- Changing the chart's height, the date labels' wording or which dates are labelled.
- Changing the species colours, the feeling line's dash pattern or the grid lines.
- Changing the full severity or feeling words anywhere else in the app.
- Tapping the graph to read a day's values.

## Further Notes

- The faces are decorative on the graph as everywhere else: the graph is one accessibility node, and
  its spoken description does not list the axis labels.
- The issue mentioned using the feeling emoticons "instead of the name"; the faces the app already
  draws are used, not emoji characters, so they look the same on both platforms.

---

## Technical Annex
> Written against codebase as of: 2026-12-21 (`origin/develop`, `c5b271d`)

### Architectural Decisions

- **`DiaryChartStrokes`** (new, pure, `feature/diary/chart/DiaryChartStrokes.kt`):
  `data class DiaryChartStrokes(val speciesLine: Dp, val feelingLine: Dp, val feelingDotRadius: Dp,
  val feelingDotRing: Dp)` and `fun diaryChartStrokes(range: HistoryRange): DiaryChartStrokes`:
  - `WEEK` — today's values: species 2.5 dp, feeling 3 dp, dot 5.5 dp, ring 2 dp.
  - `MONTH` — species 2 dp, feeling 2.5 dp, dot 4.5 dp, ring 1.5 dp.
  - `YEAR` — species 1.5 dp, feeling 2 dp, dot 3.5 dp, ring 1 dp.
  The feeling dash/gap stays as today. A single-point species run keeps its dot at 1.5 × the
  species width. Replaces the constants `SPECIES_LINE_WIDTH`, `FEELING_LINE_WIDTH`,
  `FEELING_DOT_RADIUS`, `FEELING_DOT_RING` in `DiaryChart.kt`.
- **Short level words** (new, `feature/diary/chart/DiaryLevelLabel.kt`):
  `fun PollenSeverity.chartLabelResource(): StringResource` mapping to new strings
  `diary_chart_level_none`, `…_low`, `…_moderate`, `…_high`, `…_very_high` in `values`,
  `values-de`, `values-fr`, `values-it` (the table in the main body). `core/ui/severity/SeverityLabel`
  (`label()`/`labelResource()`) stays as it is for the rest of the app. `DiaryChart` resolves them
  with `stringResource` instead of `label()`.
- **Faces on the right axis** (`DiaryChart`): one `rememberVectorPainter(feeling.icon())` per
  `Feeling` from `core/ui/feeling/FeelingIcons.kt`, drawn in the right gutter at each
  `FeelingTick.y` with `ColorFilter.tint(feelingColor)`, size `FEELING_FACE_SIZE` (16 dp, scaled
  with the font scale so it stays in step with the level words). The end gutter becomes
  `face size + LABEL_GAP + dot radius`; the start gutter is still measured from the widest (now
  short) level word. The `top` inset takes the larger of half a level word and half a face.
- `DiaryChartGeometry`, `dateLabelStep` and `diaryChartDescription` are unchanged; the date labels'
  minimum x still comes from the None word, now short.
- **Docs:** `.claude/rules/screens.md`, Diary: the chart keeps feeling *faces* on its right axis and
  short level words on its left; lines thinner by range.
- **Figma:** the diary chart in the Components page gets the faces and the short words
  (memory: Figma follows UI components).

### Automated Testing Decisions

- Test external behaviour only: what a range or a level maps to, not how the canvas draws it.
- `DiaryChartStrokesTest` (commonTest): week keeps today's widths; each wider range is strictly
  thinner than the narrower one for every field (pin the order from both sides); the dot always
  exceeds its ring and is wider than the feeling line.
- `DiaryLevelLabelTest` (commonTest): every `PollenSeverity` maps to a distinct resource, and none
  is the full word's resource (`labelResource()`).
- `:composeApp:checkTranslations` covers the four languages.
- Existing `DiaryChartGeometryTest` and `DateLabelStepTest` stay green unchanged.
- The canvas itself is verified by screenshots (`verify-acceptance`): Android emulator and iOS
  Simulator, small device, week/month/year, English and one other language, before and after.
- Prior art: `DiaryChartGeometryTest`, `SpeciesThresholdsTest` (boundaries from both sides).
