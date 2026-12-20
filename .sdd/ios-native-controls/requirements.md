# iOS native controls — Requirements

## Problem Statement

The app is one Compose Multiplatform code base, so the iPhone app shows Android's Material controls.
Most of the app is PollenInfo's own Meadow design, and iPhone users accept that. Some controls,
though, are things an iPhone user has never seen or that behave differently from every other iPhone
app:

- choosing an alarm time opens Android's round clock dial (#55);
- confirmation questions (discard changes, delete alarm, log out) look and are laid out like Android
  dialogs, and a destructive answer is not marked the iOS way (#62);
- the language choice in Settings is an Android radio-button dialog;
- choices from a list (the station, the diary's station pill) open Android menus (#64);
- on/off switches (alarm on the alarm card, crash reports in Settings) look like Android switches
  (#65);
- it has not been checked whether swiping from the left screen edge goes back, as it does in every
  iPhone app (#63).

## Solution

On the iPhone, these controls become the ones iOS users know; Android stays exactly as it is.
Decided with the maintainer on 2026-12-20:

1. **Time** — the native iOS time picker: a compact time pill that opens the iOS wheel when tapped,
   24-hour.
2. **Confirmation questions** — the native iOS alert. A destructive answer is shown in red, the
   cancel answer in its iOS place. The Meadow icon badge of the Android dialog has no place in it and
   is left out on iOS.
3. **Language** — the native iOS action sheet listing every language, the current one marked, with
   Cancel.
4. **Choices from a list** — the native iOS pull-down menu, for both the station field and the
   diary's station pill; the current choice is ticked. The field itself keeps its Meadow look.
5. **Switches** — an iOS-style switch drawn by the app in the Meadow colours (not the system
   control, so it sits in scrolling lists and under the glass bar without problems).
6. **Swipe back** — swiping from the left edge goes back wherever a back button is shown, and asks
   the same question the back button asks (e.g. discard unsaved alarm changes).

Native controls take the Meadow primary colour as their tint, and follow light and dark mode.

The pull request closes #55, #62, #63, #64 and #65.

## User Stories

1. As an iPhone user, I want to set an alarm's report time with the iOS time picker, so that I don't
   have to learn an unfamiliar clock dial.
2. As an iPhone user, I want the time picker to use 24-hour time like the rest of the app, so that
   times read the same everywhere.
3. As an iPhone user, I want the alarm's time window (from/until) to use the same picker, so that all
   times are set the same way.
4. As an iPhone user, I want a disabled time field to stay disabled, so that I can't change a time
   that doesn't apply.
5. As an iPhone user, I want a time field with an error to still show that it's wrong, so that I know
   what to fix before saving.
6. As an iPhone user, I want confirmation questions shown as iOS alerts, so that I recognise them as
   questions and know where to tap.
7. As an iPhone user, I want a destructive answer (delete, discard, log out) shown in red, so that I
   don't trigger it by mistake.
8. As an iPhone user, I want Cancel where iOS always puts it, so that backing out needs no thought.
9. As an iPhone user, I want to pick the app language from an iOS action sheet, so that the choice
   feels like any other iOS app.
10. As an iPhone user, I want the current language marked in that list, so that I see what is set.
11. As an iPhone user, I want to pick a station from an iOS pull-down menu, so that list choices work
    as I know them.
12. As an iPhone user, I want the current station ticked in the menu, so that I see what is chosen.
13. As an iPhone user, I want the diary's station pill to open the same kind of menu, so that every
    list choice behaves the same.
14. As an iPhone user, I want on/off switches that look like iOS switches, so that I see at a glance
    whether an alarm or crash reporting is on.
15. As an iPhone user, I want to swipe from the left edge to go back, so that I can navigate one-handed
    as in every other app.
16. As an iPhone user editing an alarm, I want swiping back to ask before discarding my changes, so
    that a swipe never loses my work.
17. As an iPhone user, I want these controls in the app's colours and in dark mode, so that they fit
    the rest of the app.
18. As a VoiceOver user on iPhone, I want every replaced control to be announced with its label and
    value, so that the app stays usable without sight.
19. As an iPhone user with large text, I want the replaced controls to scale with my text size, so
    that I can still read them.
20. As an iPhone user, I want every control in the app's language, including after changing the
    language in Settings, so that nothing appears in the wrong language.
21. As an Android user, I want nothing to change, so that the app stays as I know it.
22. As the maintainer, I want the screens to keep one shared description of each control, so that a
    change to a screen is made once for both platforms.

## User Acceptance Tests

1. Given the alarm editor on an iPhone, when the user taps the report time, then the iOS time wheel
   opens with the current time and 24-hour values, and the chosen time appears in the field after
   closing it.
2. Given the alarm editor on an iPhone with a time window, when the user sets "from" and "until",
   then both use the iOS time picker and the window is saved as chosen.
3. Given a disabled time field on an iPhone, when the user taps it, then no picker opens.
4. Given a time field in error on an iPhone, when the editor is shown, then the field is marked as in
   error as before.
5. Given an alarm with unsaved changes on an iPhone, when the user taps back, then an iOS alert asks
   to discard, with the discard answer in red and Cancel in the iOS cancel place; Cancel keeps the
   editor open, discard leaves it.
6. Given the alarm editor of a saved alarm on an iPhone, when the user deletes it, then an iOS alert
   with a red delete answer asks first.
7. Given Settings on an iPhone with an account, when the user logs out, then the question is an iOS
   alert.
8. Given Settings on an iPhone, when the user taps the language, then an iOS action sheet lists every
   language with the current one marked; choosing one applies it, Cancel changes nothing.
9. Given onboarding, Change station or the alarm editor on an iPhone, when the user taps the station
   field, then an iOS pull-down menu lists the stations with the current one ticked, and choosing one
   sets it.
10. Given the diary on an iPhone, when the user taps the station pill, then an iOS pull-down menu
    opens and choosing an entry changes the diary's station.
11. Given the alarm list and Settings on an iPhone, when the screens are shown, then the switches look
    like iOS switches in the Meadow colours, and toggling them works as before.
12. Given any screen with a back button on an iPhone, when the user swipes from the left edge, then
    the app goes back as with the back button.
13. Given an alarm with unsaved changes on an iPhone, when the user swipes back from the left edge,
    then the discard question appears and the changes are not lost without confirming.
14. Given dark mode on an iPhone, when each replaced control is shown, then it is readable and in the
    app's colours.
15. Given VoiceOver on an iPhone, when the user moves through each replaced control, then each is
    announced with its label and value or state.
16. Given the app language set to French on an iPhone, when each replaced control is shown, then its
    texts are French.
17. Given an Android phone, when the user goes through all of the above, then every control looks and
    works as before this feature.

## Definition of Done

- All user acceptance tests pass, with Simulator screenshots as evidence for the iPhone ones and an
  emulator check for Android.
- No change visible on Android.
- The app tests, the iOS compile, the iPhone Simulator build and Android Lint pass without warnings.
- The rules files that describe the controls (`screens.md`, `composeApp/CLAUDE.md`,
  `ios-wrapper.md` if touched) say how each control looks on iOS.
- Issues #55, #62, #63, #64 and #65 are referenced as closed by the pull request.

## Out of Scope

- Snackbars and the pull-to-refresh indicator (kept, Meadow-themed, on both platforms).
- Any change to Android's controls.
- A pushed, searchable station list (the pull-down menu was chosen).
- Rewriting screens in SwiftUI, or a third-party "Cupertino" Compose library.
- Other Material elements not named above (text fields, buttons, the glass navigation bar).

## Further Notes

- The time picker issue (#55) was filed first; #62–#65 were filed on 2026-12-20 and are now part of
  this one feature.
- Native views sit outside Compose's drawing, so the glass bar's blur cannot draw over them; the
  time pill and the station field sit in scrolled content and must not be covered by the glass in a
  way that shows this (see #54 for the glass edge work).

---

## Technical Annex
> Written against codebase as of: 2026-12-20

### Architectural Decisions

- **Pattern:** `expect`/`actual` composables in `:composeApp`, a new package
  `core/ui/platform/`. Android `actual`s are today's Material code moved unchanged; iOS `actual`s
  create UIKit objects directly from `iosMain` (all are Objective-C visible: `UIDatePicker`,
  `UIAlertController`, `UIButton`, `UIMenu`, `UIAction`). **UIKit, not SwiftUI**: Kotlin/Native cannot
  call SwiftUI, which would need a Swift bridge listed member by member in
  `composeApp/objc-entry-points.txt`; nothing new is exported to Swift.
- **Time:** `TimeField` (`feature/alarms/presentation/AlarmEditorParts.kt`, three call sites in
  `AlarmEditorScreen.kt`) keeps its signature `(label, time: LocalTime, enabled, onTimeSelected,
  modifier, isError)`. Inside, the field + dialog become `expect fun PlatformTimeField(...)`. iOS:
  `UIKitView` with `UIDatePicker` (`datePickerMode = Time`, `preferredDatePickerStyle = Compact`,
  locale forcing 24 h, e.g. `de_CH` or `en_GB`, time zone UTC so `LocalTime` ↔ `NSDate` is
  timezone-free), value-changed target → `onTimeSelected`; `enabled` → `UIControl.enabled`;
  `isError` stays shown by the Meadow label/frame around the pill. Deployment target 18.5, so
  compact style is available.
- **Confirmation:** `ConfirmDialog` (`core/ui/dialog/ConfirmDialog.kt`; call sites in
  `AlarmEditorScreen.kt` ×2 and `SettingsScreen.kt`) keeps its signature; it becomes an `expect`. iOS
  `actual`: on entering composition present a `UIAlertController(.alert)` from the top-most
  presented view controller (walk `presentedViewController` from the key window's root); `tone ==
  Destructive` → confirm action `.destructive`, else `.default`; dismiss action `.cancel`. Icon and
  `confirmStyle` are ignored on iOS. Leaving composition dismisses the alert if still shown; a
  tap calls the callback once (guard against double callbacks when the caller removes the dialog in
  response).
- **Pure role mapping** in `commonMain`, so it can be tested: e.g.
  `data class AlertSpec(title, message, actions: List<AlertAction>)`,
  `AlertAction(label, role: Default|Destructive|Cancel)`, built by `confirmAlertSpec(tone, …)` and
  `choiceSheetSpec(options, current, …)`. The iOS `actual`s only translate a spec to UIKit.
- **Language:** `LanguageDialog` in `SettingsScreen.kt` → `expect fun PlatformChoiceDialog(title,
  options, current, optionText, onSelected, onDismiss)`. iOS: `UIAlertController(.actionSheet)`, the
  current option prefixed with a check mark (action sheets have no checked state), Cancel as
  `.cancel`; on iPad-class widths a `popoverPresentationController` source is required — anchor to
  the presenting view's centre.
- **Choices from a list:** a shared `expect fun PlatformMenuAnchor(options, selected, optionText,
  onSelected, content: @Composable () -> Unit)` used by `DropdownPill`
  (`core/ui/selection/DropdownPill.kt`, used in `DiaryScreen.kt`) and `StationDropdown`
  (`core/stationpicker/presentation/StationPickerContent.kt`, used in onboarding, Change station and
  the alarm editor). Android: today's `DropdownMenu` / `ExposedDropdownMenuBox`. iOS: the Compose
  content stays visible; a transparent `UIKitView` with a `UIButton` (`showsMenuAsPrimaryAction =
  true`, `menu = UIMenu` of `UIAction`s, `state = On` for the selected one) is laid over it with the
  same size, so the native menu opens from the field. Menu rebuilt when options/selection change.
  Accessibility: the Compose semantics (label + value) stay; the overlay button gets the same label
  and is the one VoiceOver activates — check that VoiceOver does not read the control twice.
- **Switch:** `expect fun PlatformSwitch(checked, onCheckedChange: ((Boolean) -> Unit)?, modifier)`
  replacing `Switch(...)` in `AlarmCard.kt` and `SettingsScreen.kt` (`onCheckedChange = null` when
  the row is `toggleable`). iOS `actual`: drawn in Compose — 51×31 pt track, round thumb with shadow,
  animated; track `primary` when on, `surfaceContainerHighest` when off; `Role.Switch` semantics
  with `toggleableState`. Android: Material `Switch`.
- **Swipe back:** Compose Multiplatform 1.13 on iOS forwards the edge swipe to
  `NavigationBackHandler` / navigation-compose (verify the `ComposeUIViewController` configuration
  in `MainViewController.kt` has the back gesture on). First check on the Simulator: `NavHost` pops
  on swipe for every pushed screen (`Account`, `ResetPassword`, `AlarmEditor`, `ChangeStation`,
  `DeleteAccount`); `AlarmEditorScreen` and `DeleteAccountScreen` already route back through
  `NavigationBackHandler`, which must also catch the swipe. Fix only what fails.
- **Tint/dark mode:** iOS `actual`s set `tintColor` from `MaterialTheme.colorScheme.primary`
  (converted to `UIColor`). The app theme follows the system's dark mode
  (`PollenInfoTheme(darkTheme = isSystemInDarkTheme())`), so native controls match it without
  `overrideUserInterfaceStyle`; add it only if the app ever gets its own dark-mode setting.
- **Language of native texts:** all labels come from the app's string resources (already in the
  app language); the `UIDatePicker` wheel uses the fixed 24 h locale, whose digits read the same in
  all four languages.
- **Docs:** `.claude/rules/screens.md` (alarm editor, Settings, Diary, onboarding: iOS controls),
  `composeApp/CLAUDE.md` (multiplatform gotchas: the `core/ui/platform` pattern and the
  blur/UIKit limitation).

### Automated Testing Decisions

- Test external behaviour only: given inputs, which actions with which roles and labels, which
  selection, which `LocalTime`. No test inspects UIKit objects.
- **Unit tests in `commonTest`** (run on the JVM and on the iOS Simulator):
  - `AlertSpec` mapping: neutral and destructive tones give `Default`/`Destructive` confirm plus one
    `Cancel`; labels passed through; the choice sheet marks exactly the current option and ends with
    one `Cancel`.
  - Any pure `LocalTime` ↔ hour/minute conversion that leaves the UIKit code (00:00 and 23:59 pinned
    from both sides, `SpeciesThresholdsTest` as the model for boundaries).
- No Compose UI tests (the project has none; decided 2026-12-20). The UIKit and Compose-drawn
  controls are verified with Simulator screenshots, the accessibility tree and an Android emulator
  check, per the `verify-acceptance` skill.
- Existing ViewModel tests (`AlarmEditorViewModel`, Settings, Diary) must stay green unchanged; the
  feature does not change state or ViewModels.
