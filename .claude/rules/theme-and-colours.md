---
paths:
  - "theme/**"
  - "composeApp/src/**/core/ui/**"
  - "composeApp/src/**/presentation/**"
  - "composeApp/src/**/navigation/**"
---

# Colours and bars

- **Theme "Meadow"** (`:theme`, common code, the same on Android and iOS): `PollenInfoTheme` applies
  `MeadowLightColorScheme` / `MeadowDarkColorScheme` (`Color.kt`, Figma token named beside each
  value) following the system light/dark setting — **no dynamic (wallpaper) colour**. Card =
  `surfaceContainerLowest` ("raised"), track/skeleton/segment background = `surfaceContainerHighest`
  ("sunken"); Material's `outline` is a derived 3:1 component edge, Figma's hairline is
  `outlineVariant`. Colours Material has no role for are `MeadowColors` (`wash`, `glass`, `accent` +
  `onAccent` pollen gold, `warningContainer` + `onWarningContainer`, `mapLand`), read with
  `MaterialTheme.meadowColors`. Shapes `PollenInfoShapes` (12/20/28/36 dp; pills `CircleShape`).
- **Fonts** are bundled Compose resources of `:theme` (`composeResources/font/`, `Res` in
  `ch.stenzel.tim.polleninfo.theme.resources`): Fraunces SemiBold (72 pt) for `display*`/`headline*`,
  Plus Jakarta Sans (Regular/Medium/SemiBold/Bold) for the rest; `pollenInfoTypography()` holds the
  scale. `labelSmall` is the overline — the caller upper-cases the text. The OFL licence texts sit
  beside them (`*_ofl.txt`; the generator also gives them `Res.font` accessors — not fonts, never use).
- Palettes outside Material live in `:theme`: `SeverityPalette.kt`, `SpeciesPalette.kt` (Diary
  lines), `MapPalette.kt` (lakes: a **flat fill**, no edge line). Each colour has an **explicit light
  and dark value** with its WCAG contrast recorded beside it. Species hues stay in cyan→magenta so no
  line reads as a severity (re-check the colour-vision distances in `SpeciesPalette.kt` if one changes).
- **`PaletteContrastTest`** (`commonTest`, `core/ui/palette`, pure `contrastRatio`) is the palette
  check, replacing any manual validator: every severity colour ≥ 3:1 on surface, raised, sunken,
  background, wash and map land; every species colour ≥ 3.5:1 on the diary chart card, which
  **must stay `surface`** (on raised, dark Ash is 3.11:1), and ≥ 3:1 on raised and background (the
  Diary's tick chips), the dashed feeling line (`primary`) ≥ 3.5:1 on it too; body text (`onSurface`,
  `onSurfaceVariant`) and on-primary/on-accent/on-warning ≥ 4.5:1; button labels (`primary`,
  `error`, on-primary-container) ≥ 4.5:1 and the dialog badge icon and the back arrow on glass ≥ 3:1;
  the iPhone switch's on track (`primary`) ≥ 3:1 on raised and on its off track (sunken) — both
  schemes. **Add every new foreground/background pairing to it.**
- `:theme` never sees `PollenSeverity`; the mapping is `core/ui/severity/SeverityColors.kt`, and it
  picks light/dark by **luminance of `colorScheme.surface`**, not `isSystemInDarkTheme()` (same rule
  for species and lake colours).
- `SeverityBar` fills to **fixed stops** (NONE 4 %, then 25/50/75/100 %; 0 % muted track = no
  reading) over a `surfaceContainerHighest` track, one solid colour, never interpolated. Colour never
  carries meaning alone — every bar and dot sits beside its word. All stations' row dots and map
  dots use the same `PollenSeverity.color()` — no separate dot colour function; a row without a
  level (loading, no reading) gets a grey ring, the map a grey (loading) or hollow (no reading) dot.
- **`SeverityGauge`** (Home's hero): four arc segments over a half circle, the first
  `gaugeFilledSegments(severity)` (pure, `SeverityGaugeTest`: none for no reading and NONE, then 1–4
  for LOW–VERY_HIGH) in the severity colour, the rest in the track colour, a soft glow of that colour
  behind and the severity word (`displayLarge`) in the middle. Arcs and glow are decorative. Unlike
  the bar, NONE fills nothing — the word sits inside the gauge, so it cannot read as "no reading".
  The word never touches the arc (issue #59): it is at most `gaugeWordMaxWidth` wide (the inside of
  the arc at the top of its line, ≈ 182 dp; `SeverityGaugeTest`) and a longer word ("Very high",
  "Très élevé") shrinks on one line until it fits — decided with the maintainer over smaller words
  for all or a wider gauge. Its size is fixed in dp: it does not grow with the system font size.
