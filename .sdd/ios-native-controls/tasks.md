# iOS native controls — Tasks

Requirements: `requirements.md`. Every task changes the iPhone app only; Android looks and works as
before after each one. Each task updates the rules files it makes untrue (`.claude/rules/screens.md`,
`composeApp/CLAUDE.md`).

## Task [01-native-time-picker]

On the iPhone, the alarm editor's three time fields (report time, window from, window until) show
the native iOS compact time pill; tapping it opens the iOS wheel in 24-hour time, and the chosen time
is set in the editor as before. This first slice establishes the shared pattern for the whole
feature: a platform package in the app's UI core with an `expect` composable whose Android side is
today's Material field and dialog, moved unchanged, and whose iOS side creates the UIKit control
from Kotlin, tinted with the Meadow primary colour and following light/dark mode. Closes #55.

### Implementation steps

- [x] Add the platform UI package and a small iOS helper that turns a Compose colour into the UIKit
      tint colour, for reuse by the later tasks. *(`core/ui/platform/`; `UIKitColors.kt`: `Color.toUIColor()`)*
- [x] Turn the time field into a platform field with the existing signature (label, time, enabled,
      on time selected, modifier, error); move today's field and Material dialog into the Android side
      unchanged.
- [x] iOS side: the Meadow label and frame around a native compact time picker in time mode, fixed
      24-hour locale and UTC time zone so a time of day converts without a time-zone shift; value
      changes report the new time; disabled follows the field; error stays shown by the Meadow frame.
- [x] Keep the field's accessibility description ("Report time, 08:00") on iOS. *(one button, label = field label, value = time, both from the app's resources; the picker's own "Time Picker" button is hidden behind a holder view)*
- [x] If any hour/minute ↔ time-of-day conversion is pure, put it in common code and test it. *(`TimeOfDay.kt`, `TimeOfDayTest`)*
- [x] Update `screens.md` (alarm editor) and `composeApp/CLAUDE.md` (multiplatform gotchas: the
      platform-control pattern and that the glass blur cannot draw over UIKit views).

### Acceptance criteria

- [x] On the iPhone Simulator, each of the three time fields shows the iOS compact time pill;
      tapping a pill set to 07:30 opens the wheel at 07:30 in 24-hour values (screenshot of the pill
      and of the open wheel). *(iPhone 17 Pro / iOS 26.2, signed Debug against the local backend, driven by a throwaway XCUITest runner in the scratchpad: report time, window start and window end each a pill (`01-pill-0800`, `02-window-0600-2200`); set to 07:30, reopened: wheels `07 o’clock` / `30 minutes`, hours 00–23 (`01-pill-0730`, `01-wheel-0730`))*
- [x] Setting the window from 06:00 until 22:00, saving, then reopening the alarm shows 06:00–22:00
      (observed). *(list card "Threshold alert 06:00–22:00"; reopened: Window start 06:00, Window end 22:00 — `02-list-after-save`, `02-reopened-0600-2200`)*
- [x] Choosing 23:59 and 00:00 in the wheel shows exactly those times in the editor and saves them
      (Simulator check; plus a passing unit test if a pure conversion exists, both bounds pinned). *(window 00:00–23:59 chosen in the wheels, saved (card "Threshold alert 00:00–23:59"), reopened 00:00 / 23:59 — `03-reopened-0000-2359`; `TimeOfDayTest` (7 tests, JVM and iOS Simulator): `midnight is the start of the day`, `the last minute of the day is 23 59`, `the day wraps to 00 00 at its end`, `a minute before 1970 is 23 59`)*
- [x] A disabled time field opens no picker on the iPhone; a field in error is still marked
      (screenshots). *(server paused with `kill -STOP` during Save: both fields `Disabled` in the tree, tapping Window start opened no wheel (no `PickerWheel`) — `04-disabled-no-picker`; window 22:00–06:00: Window end frame and label red, hint shown — `04-window-error`)*
- [x] VoiceOver / the accessibility tree announces the field with its label and time; with the app
      in French the label and announcement are French. *(tree: one `Button` per field, `label: 'Report time', value: 08:00`, no separate "Time Picker" element; app French without restart: `'Début de la plage', value: 00:00`, `'Fin de la plage', value: 23:59` — `a11y-report-time.txt`, `05-a11y-fr.txt`. Spoken output not listened to)*
- [x] In dark mode and at the largest Dynamic Type size the pill is readable, Meadow-tinted and
      unclipped (screenshots). *(dark: pill on the field's dark surface (a first build showed a black box: fixed by giving the holder the field colour), open pill text `#93BE8E`, primaryDark `#A6D5A0` anti-aliased — `06-dark`, `06-dark-wheel`; AX XXXL: pill capped at Accessibility Medium, whole within both half-width fields — `06-dark-largest-text`)*
- [x] Scrolling the editor so a time pill passes under the glass bar shows no artefact (screenshot). *(both window pills under the bottom glass bar and the Save button: drawn under them, dimmed like the Compose content around, no hole or pill on top — `07-pill-under-glass`)*
- [x] On the Android emulator the time field and its clock dialog are unchanged (screenshot). *(Medium_Phone_37: `SelectField` with clock icon, content-desc "Report time 08:00"; dialog with REPORT TIME overline, 08 : 00 boxes, 24-hour dial, Cancel / OK — `08-android-field`, `08-android-dialog`)*

### Quality gates

- [x] `./gradlew :composeApp:testAndroidHostTest` passes.
- [x] `./gradlew :composeApp:compileTestKotlinIosSimulatorArm64` passes; `iosSimulatorArm64Test` passes
      if shared logic was added. *(894 tests, 0 failures)*
- [x] iPhone Simulator build (`xcodebuild … Debug` and `Release`, unsigned) passes with no new warning. *(both BUILD SUCCEEDED; only Xcode's `appintentsmetadataprocessor` note)*
- [x] `./gradlew :androidApp:lintRelease` passes.
- [x] `./gradlew :composeApp:checkTranslations` passes if strings changed. *(no string changed; passes)*
- [x] No compiler warning; the quality-gates text checks (hard-coded text, Crashlytics greps) find nothing. *(new hard-coded-text hits are KDoc only; Crashlytics greps empty)*

## Task [02-native-confirm-alerts]

On the iPhone, every confirmation question (discard alarm changes, delete alarm, log out) is a native
iOS alert: the confirm answer red when the question deletes or discards something, the dismiss
answer in the iOS cancel role. Which answer gets which role is decided in shared, tested code (an
alert description of title, message and actions with roles); the iOS side only turns that
description into the UIKit alert and presents it from the top-most screen. Android keeps the Meadow
dialog with its icon badge. Closes #62.

### Implementation steps

- [x] Add the shared alert description (title, message, actions with a default / destructive / cancel
      role) and the mapping from a confirmation's tone and labels to it. *(`core/ui/platform/AlertSpec.kt`: `AlertSpec`, `AlertAction`, `AlertActionRole`, `confirmAlertSpec`. Confirm is `Destructive` when the tone is `Destructive` **or** the confirm style is `Danger`: the discard question has a neutral (sage) tone but a red `Danger` button, and must be red on iOS too)*
- [x] Unit tests for the mapping: neutral tone → default confirm plus one cancel; destructive tone →
      destructive confirm plus one cancel; labels passed through. *(`AlertSpecTest`, 7 tests, incl. neutral + `Danger` → destructive and every other style → default)*
- [x] Turn the confirm dialog into a platform dialog with its existing signature; Android side is
      today's dialog unchanged. *(`ConfirmDialog` keeps its signature and calls `PlatformConfirmDialog`; the Meadow dialog moved unchanged to `PlatformConfirmDialog.android.kt`)*
- [x] iOS side: present the alert from the top-most presented view controller when the dialog enters
      composition; each answer calls its callback exactly once; leaving composition dismisses an
      alert still shown. *(`AlertPresenter.kt` + `NativeAlert`: presented from the top of `LocalUIViewController`'s presented chain in a `DisposableEffect`, an `answered` flag guards the callback, `onDispose` dismisses an unanswered alert)*
- [x] Update `screens.md` (alarm editor, Settings). *(and `composeApp/CLAUDE.md`: Confirmation dialogs, platform-control pattern)*

### Acceptance criteria

- [x] Mapping unit tests pass on the JVM and the iOS Simulator. *(`AlertSpecTest` 7/7 on both; all 901 tests pass on each)*
- [x] On the iPhone Simulator, discarding unsaved alarm changes shows an iOS alert with a red discard
      answer and Cancel; Cancel stays in the editor, discard leaves it (screenshot, observed). *(iPhone 17 Pro / iOS 26.2: `Alert 'Discard changes?'`, "Keep editing" + red "Discard" — `01-discard-alert`; Keep editing → still "Edit alarm" with Moderate selected; Discard → alarm list, alarm still "from High")*
- [x] Deleting a saved alarm and logging out each show an iOS alert; the delete answer is red
      (screenshots). *(`02-delete-alert`: Cancel + red Delete; `03-logout-alert`: Cancel + "Log out" not red)*
- [x] Cancel is in the alert's cancel position (bold, left of the red answer in a two-button alert)
      (screenshot). *(left in all three two-button alerts; in the French stacked alert Cancel is last, at the bottom. iOS 26's glass alerts draw Cancel in regular weight, not bold — the system's own rendering of `.cancel`)*
- [x] Each answer acts once: after Delete the editor closes and the list shows the alarm gone; after
      Discard exactly one screen is popped (the alarm list is shown); after Log out Settings shows the
      logged-out state (observed). *(Delete: editor closed, list shows only the threshold alert, the daily report gone; Discard: Alarms tab list shown, not Home; Log out (French): "Non connecté" + "Se connecter")*
- [x] The accessibility tree / VoiceOver reads the alert's title, message and each answer. *(tree: `Alert` labelled with the title, two `StaticText`s title and message, one `Button` per answer — `discard-alert.txt`, `delete-alert.txt`, `logout-alert.txt`. Spoken output not listened to)*
- [ ] ~~In dark mode the alert is readable and its non-destructive answers Meadow-tinted (screenshot).~~ *(partly skipped: readable in dark mode, observed — `04-dark-discard`, `04-dark-logout` (white text on dark glass, Discard red). The Meadow tint is set (`view.tintColor`), but iOS 26's glass alerts draw non-destructive answers in the label colour whatever the tint (also tried setting it after presentation: no change); only iOS 26.2/27 runtimes are installed, so the tint on iOS 18 could not be seen)*
- [x] The alert texts follow the app language (French screenshot of one alert). *(app switched to Français in Settings: `Alert 'Se déconnecter ?'`, message, "Se déconnecter" / "Annuler" — `05-fr-logout`)*
- [x] On the Android emulator the Meadow dialog with its icon badge is unchanged (screenshot). *(Medium_Phone_37: sage pencil badge, serif "Discard changes?", red outlined Discard, "Keep editing" text button — `07-android-discard`)*

### Quality gates

- [x] `./gradlew :composeApp:testAndroidHostTest` passes.
- [x] `./gradlew :composeApp:compileTestKotlinIosSimulatorArm64` and `iosSimulatorArm64Test` pass. *(901 tests, 0 failures)*
- [x] iPhone Simulator build (Debug and Release, unsigned) passes with no new warning. *(only Xcode's `appintentsmetadataprocessor` note)*
- [x] `./gradlew :androidApp:lintRelease` passes.
- [x] `./gradlew :composeApp:checkTranslations` passes if strings changed. *(no string changed; passes)*
- [x] No compiler warning; the quality-gates text checks (hard-coded text, Crashlytics greps) find nothing. *(hard-coded-text hits are task 01's KDoc only; the iOS Crashlytics grep's `log\(` matches `PlatformConfirmDialog(` — a false positive, no logging)*

## Task [03-native-language-sheet]

On the iPhone, tapping the language in Settings opens a native iOS action sheet listing every
language with the current one marked, and Cancel; choosing one applies it as before. Blocked by: 02.
Built on task 02's alert description and presenter: a choice sheet description marks exactly the current option.
Android keeps its radio-button dialog.

### Implementation steps

- [x] Add the choice-sheet mapping to the shared alert description (options as default actions, the
      current one marked with a check mark in its label, one cancel action last). *(`choiceSheetSpec` in `AlertSpec.kt`, `CURRENT_CHOICE_MARK = "✓ "`; `AlertSpec` gained `style` (`AlertStyle.Alert` / `Sheet`) and a nullable `message`)*
- [x] Unit tests for it: exactly the current option is marked, all options in order, one cancel last. *(`ChoiceSheetSpecTest`, 7 tests: each option as current, first and last pinned, a current outside the options marks nothing, sheet style without message, a confirmation stays an alert)*
- [x] Turn the language dialog into a platform choice dialog; Android side is today's dialog. *(`PlatformChoiceDialog` (generic over the option type); Android actual is the former `AlertDialog` with radio buttons, unchanged; `LanguageDialog` in `SettingsScreen.kt` calls it)*
- [x] iOS side: present the action sheet with task 02's presenter, with a popover anchor so it also
      works on wide screens. *(`presentAlert` maps `AlertStyle.Sheet` to `.actionSheet`; the anchor (screen centre, no arrow) is set on an iPad only — on the iPhone, iOS 26 turned an anchored sheet into a popover without its Cancel answer (first build, observed))*
- [x] Update `screens.md` (Settings). *(and `composeApp/CLAUDE.md`, Confirmation dialogs: the choice sheet)*

### Acceptance criteria

- [x] Choice-sheet unit tests pass on the JVM and the iOS Simulator. *(`ChoiceSheetSpecTest` 7/7 on both; all 908 tests pass on each)*
- [x] On the iPhone Simulator, the language row opens an iOS action sheet with all languages and the
      current one marked (screenshot). *(iPhone 17 Pro / iOS 26.2: `Sheet 'Language'`, "✓ System default", English, Deutsch, Français, Italiano, Cancel — `01-sheet`; iOS 26 shows the iPhone sheet centred)*
- [x] Choosing French switches the app to French at once; Cancel changes nothing (observed). *(Cancel: row still "System default"; Français: at once "Paramètres", row "Français, Modifier la langue" — `03-french`; Annuler in French: unchanged; "Langue du système" restored the system default)*
- [ ] ~~VoiceOver reads each language and identifies the current one as selected (observed; check how
      the check mark is read).~~ *(partly skipped: the accessibility tree has one `Button` per language, labelled as shown, the current one `'✓ System default'` / `'✓ Français'`, and `'Cancel'` / `'Annuler'` — `sheet.txt`, `sheet-fr.txt`; UIAlertAction has no selected trait, so the mark in the label is the only selection cue. Spoken output (how VoiceOver reads "✓") not listened to)*
- [ ] ~~In dark mode the sheet is readable and Meadow-tinted (screenshot).~~ *(partly skipped: readable in dark mode, observed — `05-dark-sheet` (white text on dark glass, French). The Meadow tint is set but, as with task 02's alerts, iOS 26's glass sheets draw answers in the label colour; no iOS 18 runtime installed to see the tint)*
- [x] On the Android emulator the radio-button dialog is unchanged (screenshot). *(Medium_Phone_37: serif "Language", five radio rows, System default checked, Cancel text button — `06-android-dialog`)*

### Quality gates

- [x] `./gradlew :composeApp:testAndroidHostTest` passes. *(908 tests, 0 failures)*
- [x] `./gradlew :composeApp:compileTestKotlinIosSimulatorArm64` and `iosSimulatorArm64Test` pass. *(908 tests, 0 failures)*
- [x] iPhone Simulator build (Debug and Release, unsigned) passes with no new warning. *(only Xcode's `appintentsmetadataprocessor` note)*
- [x] `./gradlew :androidApp:lintRelease` passes.
- [x] `./gradlew :composeApp:checkTranslations` passes if strings changed. *(no string changed; passes)*
- [x] No compiler warning; the quality-gates text checks (hard-coded text, Crashlytics greps) find nothing. *(hard-coded-text hits are KDoc/comments only; the iOS Crashlytics grep's `log\(` matches `PlatformConfirmDialog(` / `PlatformChoiceDialog(` — false positives, no logging)*

## Task [04-native-list-menus]

On the iPhone, the station field (onboarding, Change station, alarm editor) and the diary's station
pill open the native iOS pull-down menu, the current choice ticked; choosing an entry sets it as
before. The fields keep their Meadow look: a shared platform menu anchor wraps the Compose field, on
Android with today's Material menus, on iOS with an invisible native button of the same size over it
that opens the menu. Closes #64.

### Implementation steps

- [x] Add the platform menu anchor (options, selected, option text, on selected, the field as
      content); Android side is today's dropdown menu and exposed dropdown menu, unchanged. *(`PlatformMenuAnchor` + `MenuAnchorStyle` (`Dropdown` / `Exposed`); `content(expanded, anchor)` gets the modifier that makes the field the anchor; `enabled` for the alarm editor's saving state; Android actual holds the former menus and anchor modifiers unchanged)*
- [x] iOS side: a transparent native button over the field, showing its menu on tap, one action per
      option, the selected one ticked, rebuilt when options or selection change, tinted with the
      Meadow primary colour. *(`UIButton` (`showsMenuAsPrimaryAction`, `.fixed` order) in a `UIKitView` with `placedAsOverlay = true`, so the field shows through and Compose's hit testing still routes touches; `UIMenu` of `UIAction`s remembered on labels + selected index, `.on` for the selected one)*
- [x] Use it in the diary's station pill and the station field. *(`DropdownPill` (now takes `selected`), `StationPickerContent`'s and `AlarmEditorScreen`'s `StationDropdown`)*
- [x] Accessibility: the field is announced once, with label and value, and activates the menu. *(Compose content under `clearAndSetSemantics {}`; the button carries `accessibilityLabel` / `accessibilityValue` and the button (+ not enabled) traits, `isNativeAccessibilityEnabled`)*
- [x] Update `screens.md` (onboarding, Diary, alarm editor, Settings' Change station). *(and `composeApp/CLAUDE.md`: the platform-control list, `placedAsOverlay`, `ui/selection`)*

### Acceptance criteria

- [x] On the iPhone Simulator, the station field on onboarding, Change station and the alarm editor
      opens an iOS pull-down menu with the stations and the current one ticked (screenshot of one,
      observed on all three). *(iPhone 17 Pro / iOS 26.2, signed Debug against the local backend, throwaway XCUITest driver: Change station `Button 'Bern', Selected` + checkmark — `01-change-station-menu`; alarm editor Bern ticked — `01-editor-menu`; onboarding before a pick: the menu with no entry ticked — `01-onboarding-menu`; entries top to bottom in list order on all)*
- [x] Choosing a station sets it on each of those screens (observed). *(Change station: Lugano → field `value: Lugano`, Save enabled, reopened menu ticks Lugano — `02-change-station-lugano-ticked`; alarm editor: Lausanne → `value: Lausanne`; onboarding: Luzern → `value: Luzern`, Continue enabled, reopened menu ticks Luzern)*
- [x] The diary's station pill opens the same kind of menu and choosing changes the diary's station
      (screenshot, observed). *(throwaway account on the local backend: pill menu with Bern ticked — `03-diary-menu`; Genève → `value: Genève`, server log `GET /pollen/stations/PGE/history`)*
- [ ] ~~The accessibility tree shows each field once, with label and value (dump); with VoiceOver on,
      activating the field opens the menu (observed).~~ *(partly skipped: the tree has one `Button` per field — `'Station', value: Bern` (Change station, alarm editor, onboarding), `'Station', value: Genève` (Diary pill), no separate Compose text for label or value (`a11y-change-station-menu.txt`, `a11y-diary-geneve.txt`); activating it with VoiceOver not observed — no VoiceOver on the Simulator; needs a check on an iPhone)*
- [x] After switching the app to French in Settings, the menus' texts and accessibility labels are
      French without a restart (screenshot, observed). *(menu entries are station names, never translated; French: `'Station', value: Genève` (the French word is "Station" too), back button `'Retour'` — `05-diary-menu-fr`, `a11y-fr-change-station.txt`; to see the label change, then Italian without restart: `'Stazione', value: Genève` — `a11y-it-diary.txt`)*
- [x] In dark mode and at the largest Dynamic Type size the field and menu are readable and unclipped,
      and scrolling the field under the glass bar shows no artefact (screenshots). *(dark + AX XXXL: pill readable, overlay button the pill's size (163×49.7) — `06-diary-dark-xxxl`; menu entries wrap, none cut — `06-diary-menu-dark-xxxl`; the pill under the top scrim and the editor's field under the Save bar draw dimmed like the content around, no hole — `06-diary-under-scrim`, `06-editor-field-under-glass`. Seen on the way: a tap on the glass bar's margin over the field opens the menu (`06-bar-margin-tap`) — the bar has no pointer input outside its button, so a Compose field there got the same tap before)*
- [x] On the Android emulator both menus are unchanged (screenshot). *(Medium_Phone_37: onboarding's exposed dropdown menu, field-wide above the field, arrow turned up — `07-android-onboarding`; Diary pill's dropdown menu on the raised colour, no tick — `07-android-diary`; the pill keeps its clickable `Role.DropdownList` node with "Station" merged)*

### Quality gates

- [x] `./gradlew :composeApp:testAndroidHostTest` passes. *(908 tests, 0 failures)*
- [x] `./gradlew :composeApp:compileTestKotlinIosSimulatorArm64` passes; `iosSimulatorArm64Test` passes
      if shared logic was added. *(compiles; no shared logic added, so the Simulator test run was not needed)*
- [x] iPhone Simulator build (Debug and Release, unsigned) passes with no new warning. *(only Xcode's `appintentsmetadataprocessor` note)*
- [x] `./gradlew :androidApp:lintRelease` passes.
- [x] `./gradlew :composeApp:checkTranslations` passes if strings changed. *(no string changed; passes)*
- [x] No compiler warning; the quality-gates text checks (hard-coded text, Crashlytics greps) find nothing. *(hard-coded-text hits in the touched files are KDoc only; the iOS Crashlytics grep's `log\(` matches `PlatformConfirmDialog(` / `PlatformChoiceDialog(` — false positives)*

## Task [05-ios-style-switch]

On the iPhone, the alarm card's on/off switch and Settings' crash-reports switch look like iOS
switches — pill track, round thumb with shadow, animated — drawn by the app in the Meadow colours
(primary when on, the highest surface container when off). Toggling works as before, the switch is
announced as a switch with its state. Android keeps the Material switch. Closes #65.

### Implementation steps

- [x] Add a platform switch (checked, optional on-change for rows that are toggleable themselves,
      modifier); Android side is the Material switch. *(`core/ui/platform/PlatformSwitch`; Android actual is `Switch(checked, onCheckedChange, modifier)`)*
- [x] iOS side: the iOS-style switch drawn in Compose, switch role and toggle state in its semantics,
      thumb animated between the ends. *(51×31 dp track, 27 dp white thumb 2 dp inset with a 3 dp shadow; track colour and thumb offset animated; with a callback `toggleable(role = Switch)` without ripple and the 48 dp minimum target; without one no semantics or clicks of its own)*
- [x] Use it on the alarm card and in Settings.
- [x] If a new colour pairing is introduced, add it to `PaletteContrastTest`. *(`switchPairs`: on track `primary` on raised and on the off track (sunken), test `the iPhone switch tells on from off`)*
- [x] Update `screens.md` (Alarms, Settings) and, if colours are added, `theme-and-colours.md`. *(and `composeApp/CLAUDE.md`: the platform-control list; no colour added to the theme, the pairing is recorded in `theme-and-colours.md`)*

### Acceptance criteria

- [x] On the iPhone Simulator, the alarm card and Settings show the iOS-style switch, on and off, in
      light and dark mode (screenshots). *(iPhone 17 Pro / iOS 26.2, signed Debug against the local backend, throwaway XCUITest driver: alarm cards one paused, one on — `01-alarms-light` (on track `#2E5B3B`, off `#E7E8D6`, thumbs `#FFFFFF`), `02-alarms-dark` (`#A6D5A0` / `#0A110C`); Settings dark on and off — `03-settings-dark-on`, `03-settings-dark-off`; light on — `04-settings-light-on`)*
- [x] Toggling an alarm's switch turns the alarm on and off as before; tapping the crash-reports row
      toggles it (observed). *(alarm switch off: card "PAUSED", `value: 0`, server `PUT /devices/me/alarms/…` 200; on again: `value: 1`, another `PUT`; crash-reports row tapped: `value: 1` → `0` → `1`)*
- [x] The accessibility tree shows a switch with its on/off state and the alarm card's description,
      in French when the app is French. *(`Switch 'Alarm for Bern', value: 1` (51×48) beside the card's own button; Settings one `Switch` for the whole row (label + explanation), no second node for the drawn switch; French without restart: `Switch 'Alarme pour Bern', value: 0` / `1`, `Switch 'Envoyer les rapports de plantage, …'` — `05-settings-fr.txt`, `05-alarms-fr.txt`. Spoken output not listened to)*
- [x] At the largest Dynamic Type size the switch stays usable and unclipped (screenshot). *(AX XXXL, French: switch keeps its 51×31 shape beside the wrapped title, whole and toggled by a tap (`value: 0` → `1`) — `06-alarms-xxxl`; crash-reports row — `06-settings-xxxl`)*
- [x] On the Android emulator both switches are the Material switch, unchanged (screenshot). *(Medium_Phone_37: alarm card's Material switch, checkable node, content-desc "Alarm for Bern" — `07-android-alarms`; crash-reports row one checkable clickable node, the switch inside not clickable — `07-android-settings`)*

### Quality gates

- [x] `./gradlew :composeApp:testAndroidHostTest` passes. *(909 tests, 0 failures)*
- [x] `./gradlew :composeApp:compileTestKotlinIosSimulatorArm64` passes; `iosSimulatorArm64Test` passes
      if shared logic was added. *(no shared logic, but the contrast test changed: 909 tests, 0 failures)*
- [x] iPhone Simulator build (Debug and Release, unsigned) passes with no new warning. *(only Xcode's `appintentsmetadataprocessor` note)*
- [x] `./gradlew :androidApp:lintRelease` passes.
- [x] `PaletteContrastTest` passes, with an entry for any new colour pairing. *(on/raised 7.85:1 light, 8.77:1 dark; on/off 6.32:1 light, 11.51:1 dark)*
- [x] `./gradlew :composeApp:checkTranslations` passes if strings changed. *(no string changed; passes)*
- [x] No compiler warning; the quality-gates text checks (hard-coded text, Crashlytics greps) find nothing. *(hard-coded-text hits in the touched files are KDoc/comments only; the iOS Crashlytics grep's `log\(` matches `PlatformConfirmDialog(` / `PlatformChoiceDialog(` — false positives)*

## Task [06-swipe-back]

On the iPhone, swiping from the left edge goes back on every screen that shows a back button, through
the same path as the back button — so the alarm editor's unsaved-changes question (an iOS alert since
task 02) and the delete-account screen's own back handling also catch the swipe. First checked on
the Simulator; only what fails is fixed. Blocked by: 02. Closes #63.

### Implementation steps

- [x] On the Simulator, swipe back from the left edge on each pushed screen (Account, Reset password,
      Alarm editor, Change station, Delete account) and record the result. *(before any change: all five went back — Account → Settings, Reset password → Log in → Settings, Change station → Settings, editor without changes → list, with changes → the discard alert, Delete account → Settings. Failed: a swipe on the Alarms, Settings, Diary and All stations tabs went to Home — Android's back-to-Home rule)*
- [x] Check that the iOS entry point's Compose configuration has the back gesture enabled; enable it
      if not. *(Compose Multiplatform 1.13's `ComposeUIViewControllerConfiguration` has no switch for it: "The start edge pan gestures will always be handled as back navigation events" (KDoc of `endEdgePanGestureBehavior`, default `Disabled`); `MainViewController` unchanged)*
- [x] Fix every screen where the swipe does not go back, or bypasses the screen's own back handling. *(pushed screens needed nothing; the tabs: `navigation/TabBackGuard` — a `NavigationBackHandler` that swallows the event where `systemBackLeavesTab` is `false` (iOS `actual`; Android `true`, so it stays disabled there), in the four non-Home tab destinations, registered after the `NavHost`'s handler and so asked first; a swipe in progress stays with the handler that started it (`NavigationEventProcessor.inProgressHandler`))*
- [x] Update `screens.md` (back navigation on iOS) and `ios-wrapper.md` if the entry point changed. *(`screens.md`: alarm editor and Delete account name the left-edge swipe; `composeApp/CLAUDE.md` Navigation: "System back" with the tab guard; entry point unchanged, so `ios-wrapper.md` untouched)*

### Acceptance criteria

- [x] On the iPhone Simulator, a left-edge swipe goes back on Account, Reset password, Change station
      and Delete account (observed, recorded per screen). *(iPhone 17 Pro / iOS 26.2, signed Debug against the local backend, throwaway XCUITest driver, swipe x 1 → 320 pt; with the fix: Change station → Settings, Account (Log in) → Settings, Reset password → Log in → Settings (one screen per swipe), Delete account → Settings (throwaway account); while the deletion ran (backend paused with `kill -STOP`) the swipe was swallowed — screen stayed, button disabled — and after resuming `DELETE /users/me` 204 → Settings "Not logged in")*
- [x] In the alarm editor with unsaved changes, a left-edge swipe shows the discard question and the
      changes stay until it is confirmed (screenshot, observed). *(minimum level set to High, swipe: `Alert 'Discard changes?'`, Keep editing + red Discard over "Edit alarm" — `ed-dirty-alert`; Keep editing → still the editor, High selected; swipe again → Discard → alarm list; reopened: Any selected, the change not saved)*
- [x] In the alarm editor without changes, a left-edge swipe leaves at once (observed). *(no alert, Alarms list at once)*
- [x] The tab screens are not left by a swipe (observed). *(failed before the fix (all four non-Home tabs went to Home); with it: Alarms, Settings, Diary, All stations and Home each still selected after a swipe — `tab-alarms-after-swipe`)*
- [x] On the Android emulator, system back behaves as before on the same screens (observed). *(Medium_Phone_37, debug build against the local backend: Change station → Settings; Reset password → Log in → Settings; new-alarm editor without changes → list, with changes → Meadow "Discard changes?" dialog, Keep editing stays, Discard → list; Delete account (throwaway account) → Settings; Settings, Alarms, Diary, All stations tabs → Home; Home → leaves the app (launcher))*

### Quality gates

- [x] `./gradlew :composeApp:testAndroidHostTest` passes. *(909 tests, 0 failures)*
- [x] `./gradlew :composeApp:compileTestKotlinIosSimulatorArm64` passes.
- [x] iPhone Simulator build (Debug and Release, unsigned) passes with no new warning. *(only Xcode's `appintentsmetadataprocessor` note)*
- [x] `./gradlew :androidApp:lintRelease` passes if Android or shared code changed.
- [x] No compiler warning; the quality-gates text checks (hard-coded text, Crashlytics greps) find nothing. *(no hard-coded-text hit in the touched files; the iOS Crashlytics grep's `log\(` matches `PlatformConfirmDialog(` / `PlatformChoiceDialog(` — false positives)*
