# `:composeApp` conventions

Loaded when working in `composeApp/`. The root `CLAUDE.md` holds the core rules, commands and git
workflow; per-screen decisions are in `.claude/rules/screens.md`, colours in
`.claude/rules/theme-and-colours.md`, push and crash reporting in `.claude/rules/push-and-crash.md`.

## Feature package layout

```
feature/<name>/
├── data/          remote/ (<Name>ApiService + dto/, DTOs never leave data/), mapper/ (XDto.toDomain()), repository/
├── domain/        model/ (no serialization annotations), repository/ (interface), usecase/ (suspend operator fun invoke)
└── presentation/  <Name>Screen.kt, <Name>ViewModel.kt, <Name>UiState.kt
```

**`feature/example` is a reference implementation, not a product feature** — the full layering with
tests at each level, against a fictional `api.example.com` (its screen always lands in `Error`; its
tests pass through `MockEngine`). Mirror it, don't extend it. Its `Error` is the one place an
exception's own text is shown, and its strings are English-only `example_*`.

Real slices to model on: `onboarding` (form, one-shot completion event), `home` (observed selection,
full Loading/Content(isRefreshing)/Error cycle; `HomeViewModelTest` + `FakeStationMeasurementRepository.gate`
for intermediate states), `allstations` (fan-out use case emitting a growing list;
`PerStationMeasurementRepository` fake), `diary` (pure chart geometry + canvas), `alarms` (complete
slice with writes; pure `AlarmFormState`, repository recovering from a lost device), `settings`
(no Loading/Error, text all from resources), `account` (pure `AccountFormState`), `passwordreset`
(pure `ResetPasswordFormState` with `ResetStep`, no data layer of its own — it goes through
`SessionRepository`).

**A feature never imports another feature**; nothing in `core/` imports a feature except the DI
module. Code moves to `core/<area>` (same `data/`/`domain/` layering) once a second feature needs it.

| `core/` package | Contains |
| --- | --- |
| `station`, `species` | `GET /pollen/stations` (sorted by name), `GET /pollen/species` (server order) |
| `measurement` | Reading models, `ReadingAge`, repository, `GetStationMeasurementUseCase` (worst severity, `drivenBy`, display order) |
| `history` | `HistoryRange`, `StationHistory`/`HistoryDay`, `GET …/history` |
| `diary` | `Feeling` (with `level`), `DiaryRepository` (`record`, `today`, `entries`, `recorded`), `swissToday(clock)`, `FeelingPromptPreferences` |
| `session` | `Session`, `SessionRepository` (register/login/requestPasswordReset/resetPassword/logout/deleteAccount/clear; `resetPassword` stores the session as `login` does), `AccountApiService`, `SessionStorage`, `toSessionAppError()`, `isPlausibleEmail` + `MAX_EMAIL_LENGTH` (account and reset forms) |
| `push` | `PushTokenProvider`, `PushTokenUpdater`, `parseAlarmPayload`, `notificationText`, `wordAlarmNotification` (payload + explicit `AppLanguage` + `NotificationWordsLoader` → text; the iPhone extension's path), `NotificationWordsSnapshot` (all `notification_`/`species_`/`severity_`/`date_` texts of one language, JSON, from `Res.allStringResources`); Android channels + messaging service in `androidMain`; `SharedNotificationLanguage` (App Group), `ExtensionNotificationWords`, `IosPushBridge` (Swift's Firebase Messaging), `IosPushTokenProvider` and `forwardPushAddressChanges` in `iosMain` |
| `preferences` | `SelectedStationRepository`, `NotificationPermissionPreferences`, `CrashReportingPreferences`, `DeviceRegistrationRepository` |
| `crashreporting` | `CrashReporter` (platform-bound: `FirebaseCrashReporter` / iOS `IosCrashReporter` over `IosCrashBridge`, Swift's Crashlytics), `CrashReportingSync`; `installKotlinCrashReporting` (CrashKiOS) in `iosMain` |
| `stationpicker` | `StationPicker` state holder + `StationPickerContent`, `FindNearestStationUseCase` |
| `map` | `SWISS_BORDER`, `GeoPoint`, `SwissMapProjection` (All stations' map, the tab icon, onboarding's illustration) |
| `location`, `notifications`, `language`, `credentials`, `appinfo` | Platform-bound interfaces (see below); `language` also has `DisplayLanguage` (`AppDisplayLanguage`: the language the UI shows, `en`/`de`/`fr`/`it`, over `LanguageRepository` and the platform's `DeviceLanguage`) |
| `result`, `network`, `di`, `startup` | `Result`/`AppError`; `API_BASE_URL`, `createHttpClient`, `checkSuccess()`; Koin; startup gate |
| `ui/severity`, `ui/species`, `ui/feeling`, `ui/format`, `ui/error`, `ui/password` | Shared composables and wording: `SeverityBar`, `SeverityGauge`, `SpeciesTile`/`SpeciesTileGrid`/`SpeciesListHeading`, `ReadingAgePill`, `speciesColor`/`speciesName`/`speciesIcon`, `Feeling.label()`/`icon()`, `DateWording`, `ResourceText`, `AppError.message()`, `PasswordField` |
| `ui/layout` | `TabScreenFrame`, `ScreenFrame` (non-tab), `GlassBar`, `ScreenHeader`, `TabCenteredContent`, `TabPullToRefreshBox`, `LocalBottomBarPadding`, `MeadowCard` (raised card with Figma's card shadow), `KeyBadge` (log-in and reset emblem) |
| `ui/selection` | `SegmentedToggle` (single choice as a pill, e.g. Week/Month/Year), `DropdownPill` (compact dropdown in a row of controls over `PlatformMenuAnchor`; its label is only spoken), `MeadowFilterChip` + `ChipLabel` (pill chips, filled `primary` when selected, no check mark), `MeadowCheckbox` (the box only; the row around it is `toggleable` with `Role.Checkbox`) |
| `ui/field` | `SelectField` (label above value on raised with a hairline edge and a trailing icon, for values picked from a menu or picker; red edge and label on error), `MeadowTextField` (the same box for typed text in a `TextFieldState`: `primary` 2 dp edge while focused, hint or error below, `readOnly` dimmed like disabled; with an `obfuscation` mode a `BasicSecureTextField`, which `PasswordField` builds on, its eye switching `Visible`/`Hidden`), `FieldStep`/`fieldSteps(count)` (a field's place in a form: `step = …` gives a field the iPhone's previous/next bar above the keyboard) |
| `ui/status` | `StatusCard` + `StatusTone` (error, empty and gate states; `Neutral` adds pollen-gold grains (`grains = true` on any tone, e.g. Alarms' notifications gate), `centered = false` for a gate that lists points), `Banner` (warning that is not an error; `icon = null` for a caution, `iconTint = error` for a failed action, e.g. Account's log-in error), `ShimmerBox` + `SkeletonBlock`/`SkeletonCanvas` (loading skeletons) |
| `ui/button`, `ui/dialog` | `PillButton` + `PillButtonStyle`; `ConfirmDialog` + `DialogTone` |
| `ui/link` | `UriHandler.openSafely` (opens a web or mail link; nothing to open it with → the tap does nothing) |

Fakes sit next to their subjects in `commonTest` (`FakeStationRepository`, `MeasurementFixtures.kt`,
`HistoryFixtures.kt`, `FakeDiaryRepository` (enforces first-answer-is-final, has gates),
`FakeSessionRepository`, `FakeCredentialStore`, `FakeAppInfo`, `FakeLanguageRepository`, …). Reuse
them before writing new ones.

## Talking to our own backend

The base URL (no trailing slash) comes from the **platform entry point** via
`appModules(apiBaseUrl)`, provided under Koin qualifier `API_BASE_URL`. No constant in `:composeApp`.
**API services take the base URL as a constructor parameter** (`single { StationApiService(get(),
get(API_BASE_URL)) }`) so tests point them at a `MockEngine` host.

| Build | Address |
| --- | --- |
| Android release | `https://api.polleninfo.ch` always |
| Android debug | `http://10.0.2.2:8080`, or Gradle property `polleninfo.apiBaseUrl` (set in `~/.gradle/gradle.properties`, never the project's) |
| iOS debug | `http://localhost:8080` (`iosApp/Config/Debug.xcconfig`), or `API_BASE_URL` in the git-ignored `iosApp/Config/Local.xcconfig` |
| iOS release | `https://api.polleninfo.ch` always (`iosApp/Config/Release.xcconfig`, assigned after the `Local.xcconfig` include) |

- Cleartext (`usesCleartextTraffic`) and `ACCESS_LOCAL_NETWORK` are declared **only** in
  `androidApp/src/debug/AndroidManifest.xml`. Verify with `grep -l 'usesCleartextTraffic\|ACCESS_LOCAL_NETWORK'
  androidApp/build/intermediates/merged_manifest/*/process*MainManifest/AndroidManifest.xml` — only debug matches.
- API 37 emulators: after every fresh install run
  `adb shell pm grant ch.stenzel.tim.polleninfo.debug android.permission.ACCESS_LOCAL_NETWORK`,
  otherwise every request times out while `/health` answers from the host.

## Error handling

- **No exception escapes the data layer.** Repositories wrap calls in `safeCall { }` and return
  `core/result/Result`. ViewModels turn it into UI state, never rethrow.
- `Result` shadows `kotlin.Result`: **always import `ch.stenzel.tim.polleninfo.core.result.Result`
  explicitly**; use `safeCall`, never `runCatching`.
- **Every API service calls `HttpResponse.checkSuccess()` before `body()`** (throws
  `HttpStatusException`). Services map their own statuses to typed exceptions first
  (`AlarmApiService`: 400/401/409/404-on-single-alarm; `AccountApiService`: 409 register, 401 login →
  `InvalidCredentials`, 401 with a session → `SignedOut`, 400 "Invalid or expired code" on the reset
  confirm → `InvalidResetCode` (another 400 stays generic), 429 on register/login/delete/both reset
  calls → `TooManyAttempts`).
- **UI states carry an `AppError`, never a string.** `Throwable.toAppError()`: any
  `kotlinx.io.IOException` → `Network`, 5xx → `ServerUnavailable`, 404 → `NotFound`, else `Unknown`.
  Feature-specific mappers (`toAlarmAppError()`, `toSessionAppError()`) handle their exceptions and
  delegate the rest; feature exceptions stay in the feature.
- **Screens word errors** with `core/ui/error/AppErrorText.kt`: `AppError.message(context)` /
  `loadMessage(context)`; the pure `AppError.text(context)` → `ErrorText(action, reason)` is tested in
  `AppErrorTextTest`. `ErrorContext` is `LOAD` or an action (`SAVE_ALARM`, `REGISTER`, `LOGIN`,
  `SAVE_FEELING`, `DELETE_ACCOUNT`, `SEND_RESET_CODE`, `RESET_PASSWORD`, …) that prefixes "Couldn't …". No exception
  text, host or status ever reaches a screen.

## UI state and events

- One sealed interface per screen, `Loading` / `Content(…, isRefreshing)` / `Error(AppError)`;
  a single `StateFlow`, collected with `collectAsStateWithLifecycle()`. Pull-to-refresh keeps data
  on screen and holds the indicator at least `MIN_REFRESH_INDICATOR`.
- **One-shot actions (navigation, snackbars) are events**, not booleans on state: a
  `Channel<XEvent>(Channel.BUFFERED)` exposed via `receiveAsFlow()`, collected in a `LaunchedEffect`
  calling a lambda from `AppNavigation`. A snackbar that concerns only the screen itself (Alarms'
  `ToggleFailed`, Settings' `CrashReportsSaveFailed`) is shown by the screen's own `SnackbarHost`,
  without a lambda. Anything the screen keeps showing (e.g. `saveError`) is state.
- Form rules belong in a pure, unit-tested state class (`AlarmFormState`, `AccountFormState`);
  field changes are ignored while saving, and a save sends the form as it was when tapped.
- **Typed text lives in a `TextFieldState` owned by the ViewModel** (the state-based text field;
  the `value`/`onValueChange` ones are deprecated since Compose 1.13): `AccountViewModel.email`/
  `password`/`confirmation`, `ResetPasswordViewModel.email`/`code`/`password`/`confirmation`,
  `DeleteAccountViewModel.password`. What may be typed at all is a `MeadowTextField(inputTransformation = …)`
  (the reset code: digits only, `maxLengthReject(6)`). The ViewModel follows the text with
  `snapshotFlow` (into `AccountFormState`, clearing the error on each edit), reads the fields' text
  itself when the user submits, and fills or clears them with `setTextAndPlaceCursorAtEnd`/`clearText`.
  While saving, the fields are `readOnly`. Tests type with `commonTest`'s `TextFieldState.type(text)`
  (an applied snapshot, so `snapshotFlow` sees it) and then advance the dispatcher.
- **Passwords use `BasicSecureTextField`** (through `MeadowTextField(obfuscation = …)`), the
  recommended replacement. Known and **accepted** by the maintainer (2026-12-06): on iOS the secure
  field gives its plain text to the accessibility tree even while hidden, so VoiceOver can read a
  hidden password aloud (the old `PasswordVisualTransformation` gave dots). Don't swap in an
  `OutputTransformation` mask to fix it without asking.

## Persistence on the device

`core/preferences` and friends. All DataStore implementations are **deliberately logic-free and
untested** (a real test needs a platform path, and app tests may not live in `androidUnitTest`);
every consumer is tested against a fake. Keep them trivial; logic belongs in a caller.

- `SelectedStationRepository`: `Flow<SelectedStation?>` (`null` = nothing stored) and
  `select(...): Result<Unit>` — a write can fail and the caller must react.
- `NotificationPermissionPreferences.askedBefore` (Android needs it to tell "never asked" from
  "permanently denied").
- **Secrets in their own DataStore files, excluded from backup and device transfer:** the device
  token (`polleninfo_device`, `DEVICE_DATA_STORE`) and the login (`polleninfo_session`,
  `SESSION_DATA_STORE`), both provided by `platformModule`. Exclusion rules:
  `androidApp/src/main/res/xml/data_extraction_rules.xml` and `backup_rules.xml` — they name exactly
  these two files. On iOS (`PlatformModule.ios.kt`) all stores live in `Library/Application Support/`
  (not Documents), these two in its `secrets/` subdirectory, which is marked
  `NSURLIsExcludedFromBackupKey` on every launch — the **directory**, since DataStore's
  write-and-rename would drop a flag on the file; a failure is logged (`writeToConsole`), not thrown.
- `CrashReportingPreferences.enabled` (key `crash_reports_enabled`, `true` when unset) is an ordinary
  preference in the default DataStore — not a secret, kept in backups.
- `FeelingPromptPreferences` (Home prompt dismissal) stays on the device under the legacy key
  `diary_prompt_dismissed_on`; the orphaned `diary_entries` key is intentionally unread.
- **The app language is not stored here** — it belongs to the platform (see Localization).
- **A day is the Swiss calendar day:** `swissToday(clock)` (`Europe/Zurich`) is the app's only
  definition of "today"; the server uses `SWISS_ZONE`.

## Platform-bound pieces and DI

- Koin in `core/di/AppModule.kt`: `networkModule`, `dataModule`, `domainModule`,
  `presentationModule`, aggregated in `appModules`. ViewModels via `viewModel { }` /
  `koinViewModel()`; use cases `factory`, everything else `single`. Route args reach ViewModels via
  `toRoute` + `parametersOf`.
- Platform-built bindings go in `core/di/PlatformModule.kt` (`expect val platformModule`, first in
  `appModules`): the DataStores, `CoarseLocationProvider`, `PushTokenProvider`, `AppInfo`,
  `LanguageRepository`, `DeviceLanguage`, `CredentialStore`, `CrashReporter`. These are plain platform classes, not `expect`/`actual`
  (only the implementation differs). iOS uses `Dispatchers.Default` (`Dispatchers.IO` is internal on
  Native).
- Things that need an activity-scoped launcher are **`@Composable expect fun`**:
  `rememberCoarseLocationPermissionRequester`, `rememberNotificationPermissionController()`. The
  screen prompts and hands the result to the ViewModel, which never touches a platform API.
- Platform callback APIs are bridged with `suspendCancellableCoroutine` so cancellation reaches the
  platform.
- Platform implementations (permission controllers, `FirebasePushTokenProvider`, messaging service,
  channels, `AndroidCredentialStore`) are checked by hand; on iOS, location, language, notification
  permission, push address, crash reporting, saving a login, version and storage are checked by hand with
  `iosApp/CHECKLIST.md`.
- A Swift-implemented collaborator is a Kotlin interface in `iosMain` taken by
  `MainViewController` and bound in Koin by a module built there (`IosPushBridge`, which
  `platformModule`'s `IosPushTokenProvider` gets; `IosCrashBridge`, which `IosCrashReporter` gets;
  `IosCredentialBridge`, which `IosCredentialStore` gets);
  callbacks, no `suspend`, across the boundary. Its
  members are listed by name in `objc-entry-points.txt` (see root `CLAUDE.md`, Commands).

## Location

- `CoarseLocationResult` has exactly `Success(lat, lon)`, `PermissionDenied`, `Unavailable` —
  every platform failure folds into `Unavailable`.
- Android: `LocationManagerCompat.getCurrentLocation` on `NETWORK_PROVIDER` only. **No Play
  Services, no GPS fallback, no `getLastKnownLocation`** (a stale fix picks the wrong station).
  Manifest has `ACCESS_COARSE_LOCATION` only. Coordinates never leave the device: nearest station
  is `FindNearestStationUseCase`, and no API service takes a coordinate.
- `LOCATION_TIMEOUT` (10 s) lives in `commonMain` and is applied by `StationPicker`, not the actuals.
- `StationPicker` (shared by onboarding and change-station) is a plain state holder owned by each
  ViewModel; it never persists. **Picking from the dropdown cancels an in-flight lookup** — a late fix
  must not re-pick for the user — and clears location errors. `StationPickerTest` pins it.

## Navigation

- Type-safe Compose Navigation: `@Serializable` destinations in `Screen`, registered in
  `AppNavigation`. `Screen.Example` stays registered but unreachable.
- **Startup gate:** `App()` composes nothing until `StartupViewModel` reads the **first** value of
  the selection (`NeedsOnboarding` | `Ready`); `Loading` is an empty `Surface`, not a destination.
  First value only — following the flow would rebuild the graph when onboarding saves. Onboarding
  completes with `popUpTo<Screen.Onboarding> { inclusive = true }`.
- **Tabs** are `navigation/TopLevelDestination` (enum in display order: HOME, ALL_STATIONS, DIARY,
  ALARMS, SETTINGS). Icon-only, so the `nav_*` `contentDescription` is the only name. The bar shows
  exactly when `TopLevelDestination.current(isOnRoute)` is non-null; non-tab screens (`Onboarding`,
  `AlarmEditor`, `ChangeStation`, `Account`, `ResetPassword`, `DeleteAccount`, `Example`) hide it.
- **System back** is Android's back and, on iOS, the swipe from the left screen edge: Compose
  Multiplatform sends it as a back event, always on (1.13 has no switch for the start edge;
  `ComposeUIViewController`'s `endEdgePanGestureBehavior` stays at its default, off). Every pushed
  screen goes back through the `NavHost`, or through its own `NavigationBackHandler` (alarm editor,
  Delete account), so the swipe asks what the back button asks. **Tabs:** Android's back from a tab
  lands on Home, from Home it leaves the app; on iOS the swipe leaves no tab — `navigation/TabBackGuard`
  (in the four non-Home tab destinations, so it is registered after the `NavHost`'s handler and is
  asked first) swallows it where `systemBackLeavesTab` is `false` (iOS). A swipe started on a pushed
  screen stays with the handler that started it. Checked on the Simulator by swipe on every pushed
  screen and every tab (2026-12-20).
- **Glass bar** (`navigation/GlassNavigationBar` on `core/ui/layout/GlassBar`, shared with the
  non-tab action bar): 36 dp upper corners, `meadowColors.glass` tint, `outline` hairline along the
  top; the current tab sits on a 60×44 `primary` pill. Each tab is a `Role.Tab` `selectable` named
  by its `nav_*` description. The blur is Haze (`haze` + `haze-blur`, pinned in the catalog): the
  `NavHost` is the `hazeSource`, the bar the `hazeBlur`; below Android 12 Haze draws the tint alone
  with its alpha boosted, which keeps the icons readable. **No noise** (`noiseFactor(0f)` in
  `Modifier.glass`): Haze's default grain drew speckled copies of the glass edges on a Galaxy A16
  (issue #54).
- **`navigateToTab`**: `popUpTo<Screen.Home> { saveState = true }`, `launchSingleTop`,
  `restoreState`. Pop to `Screen.Home`, **not** `findStartDestination()` — after a fresh install the
  start destination (Onboarding) is already popped and the `popUpTo` would be silently ignored.
  Reselecting the current tab does nothing. Each tab keeps its ViewModel.
- **Insets:** the outer `Scaffold` has `contentWindowInsets = WindowInsets(0)` and does **not** pad
  the `NavHost` — content draws behind the glass bar. Its bottom padding (the bar's height,
  navigation-bar inset included; zero without a bar) reaches the screens as
  `core/ui/layout/LocalBottomBarPadding`. Non-tab screens handle their insets in `ScreenFrame`.
- **Tab screens have no top bar.** `TabScreenFrame` draws the background, the decorative washes and
  a status-bar scrim, and hands its content the padding for the safe top and sides plus
  `LocalBottomBarPadding`; the content starts with `ScreenHeader(overline, title)` (overline
  `labelSmall` upper-cased in code, title `displayMedium`, a heading). Loading/error/message states
  use `TabCenteredContent`, pull-to-refresh under the status bar uses `TabPullToRefreshBox`.
  **Bottom padding rule:** every list end, floating card, FAB and `SnackbarHost` on a tab adds
  `LocalBottomBarPadding`, or it ends up behind the bar.
- **Non-tab screens have no top bar either.** `ScreenFrame(onBack, actionBar)` (Onboarding, Change
  station, Alarm editor, Account, Delete account) draws the same background and washes, a **back button** when
  `onBack` is given — a 44 dp glass circle top-left (48 dp target), `common_back` description, doing
  what the old top-bar arrow did; Onboarding has none — and a scrim under the status bar and the
  back button. The optional **action bar** is a `GlassBar` at the bottom holding the screen's main
  button full width (plus any error said about it, directly above): **only** Onboarding (Continue),
  Change station (Save) and the alarm editor (Save); Account and Delete account keep their button in
  the form. The
  content draws behind both and is handed padding for the back button's row and the bar's measured
  height (or the safe bottom without a bar). The open keyboard **shortens** the content (`imePadding`
  outside the screen's scroll) instead of padding it inside the scroll, so the scroll ends above the
  keyboard and keeps the focused field in view (issue #67); padding inside the scroll would leave a
  field behind the keyboard counting as visible. The overline names where the screen
  belongs (`nav_settings`, `nav_alarms`, `settings_section_account`; Onboarding the untranslated
  "PollenInfo").
- **Buttons** are `core/ui/button/PillButton(style)`: 52 dp pills in `Primary` (main action),
  `Tonal`, `Outline`, `Text` (least emphasis, e.g. Cancel), `Danger` (red outline, destructive) and
  `Accent` (pollen gold, at most one per screen); `busy` shows the progress spinner in the label.
- **Confirmation dialogs** are `core/ui/dialog/ConfirmDialog` (over `core/ui/platform/PlatformConfirmDialog`).
  Android: centred icon badge (`DialogTone.Neutral` sage, `Destructive` warm with a red icon), serif
  title (a heading), centred text, confirm and a `Text` dismiss stacked full width. iOS: a native
  `UIAlertController` alert, no icon, presented from the top-most view controller over
  `LocalUIViewController` and dismissed when it leaves composition; the roles come from the pure,
  tested `confirmAlertSpec` (`AlertSpec.kt`): confirm `Destructive` (red) when the tone is
  `Destructive` or the confirm style `Danger`, else `Default`; dismiss `Cancel`. The alert's view gets the Meadow primary as `tintColor`, which colours
  the default answers up to iOS 18 only — iOS 26's glass alerts draw them in the label colour. Each
  answer calls back once. Used by discard changes, delete alarm and log out. **A choice of one
  option** (the app language) is `PlatformChoiceDialog`: Android a radio-button dialog, iOS the same
  presenter as an action sheet (`AlertStyle.Sheet`) from the tested `choiceSheetSpec` — one `Default`
  answer per option, the current one prefixed `CURRENT_CHOICE_MARK`, one `Cancel` last. The popover
  anchor is set on an iPad only: an iPhone given one shows the sheet as a popover without Cancel. **No text
  field in a dialog:** on iOS, a field in a Compose dialog gets a hidden keyboard and scrambled input —
  typing goes on a screen of its own (the account deletion's password is the `DeleteAccount` screen).
- **Adding a tab:** a `Screen` object, a `TopLevelDestination` entry (icon + `nav_*` string in all
  four languages), its `composable<Screen.X>`, and update `TopLevelDestinationTest`.

## Reading age

`readingAgeOf(measuredAt, now)` (`core/measurement/domain/model/ReadingAge.kt`, pure) at render time:
`< STALE_AFTER` (3 h) → `Fresh(localTime)` caption; otherwise `Stale.Today(localTime)` or
`Stale.Earlier(localDate)` as a warning. Home shows it as `ReadingAgePill` (sage when fresh, the
`meadowColors.warningContainer` colours when stale) plus a `Banner` "These readings are not
current." when stale. All stations' expanded row shows the same pill; its collapsed row says
"Reading not current" in its line beside a warning icon. Device time zone. "Refreshed 10:42"
(`refreshedLabel`) is `Content.refreshedAt` — when the app last *received* a reading, from an
injected `kotlin.time.Clock` — a different fact from `measuredAt`, never a warning.

**Time types:** `Instant` / `Clock` are `kotlin.time`. kotlinx-datetime supplies `LocalDate`,
`TimeZone`, formatters. Never import `kotlinx.datetime.Instant`/`Clock` (deprecated, `-compat`
artifact); the catalog pins kotlinx-datetime **strictly** because Ktor's openapi module asks for
the compat one (see `libs.versions.toml`).

## Localization

- Languages: English (default, `values/`), German, French, Italian. Everything is translated except
  station names, "PollenInfo" and `feature/example`.
- Compose resources in `composeApp/src/commonMain/composeResources/values{,-de,-fr,-it}/strings.xml`,
  accessor `ch.stenzel.tim.polleninfo.resources.Res`. **Positional placeholders only** (`%1$s`).
  Android-only text (channel names) in `composeApp/src/androidMain/res/values*/`. `app_name` is in
  `:androidApp`, untranslatable.
- Keys are `<area>_<thing>`: `nav_`, `settings_`, `error_`, `home_`, `onboarding_`,
  `change_station_`, `station_picker_`, `species_`, `severity_`, `feeling_`, `date_`, `alarm_`,
  `all_stations_`, `diary_`, `account_`, `reset_`, `reading_`, `notification_`, `common_` (shared words).
  `example_` is reserved, `values/` only.
- **Style:** German is Swiss Standard German ("ss", never "ß"), "du". French/Italian formal
  ("vous"/"Lei"); French uses U+202F before `? ! ;` and « ». Typographic apostrophes (’).
- **Vocabulary** has a composable and a `StringResource` form: `speciesName(id, fallback)` /
  `speciesNameResource` (server name as fallback for unknown ids), `PollenSeverity.label()` /
  `labelResource()`, `Feeling.label()`, `minimumLabel()`.
- **Dates:** `core/ui/format/DateWording` (pure; `fullDate`, `shortDate`, `monthOnly`,
  `weekdayShort/Full`, `weekdays` ranges), built from `string-array` resources via
  `rememberDateWording()` / `loadDateWording()`; times are `formatTime` (`HH:mm`). Tested against
  `DateWordingFixtures.kt` (keep in step with resources). **Never use kotlinx-datetime's
  `MonthNames.ENGLISH_*` / `DayOfWeekNames.ENGLISH_*`.**
- **Formatters stay pure:** they take `DateWording` and resolved words as parameters; a translated
  sentence is returned as `ResourceText(resource, args)` and resolved by the screen (`resolve()` /
  `load()`), so tests pin resource + args, not English text.
- **Choosing the language:** Android `AndroidLanguageRepository` over AppCompat per-app locales
  (`MainActivity` is an `AppCompatActivity`; `locales_config.xml` must list exactly `AppLanguage`'s
  languages). Text outside an activity uses `Context.appLanguageContext()`. iOS writes
  `AppleLanguages` in the app's own domain; string resources follow it at once, and
  `MainViewController`'s root provides the language as a **static** composition local, so the
  whole app recomposes in it immediately (state and back stack kept). An app **extension** cannot
  do this: iOS ignores its own `AppleLanguages`, so its resources follow the phone's language. So
  `IosLanguageRepository` shares the choice with the notification extension through the App Group
  (`SharedNotificationLanguage`) — on every change and at start: the language and a
  `NotificationWordsSnapshot` taken in the app; "System default" shares neither. The extension's
  `wordPushNotification` (root package, `iosMain`, exported) words from the snapshot, or from the
  resources (phone language) for "System default" or without a snapshot. Both platforms switch at
  once — there is no "applies next time" note. iOS's own text (the location prompt) keeps the
  device language.
- **The check** `checkTranslations` fails on missing/extra keys, placeholder mismatch, array length,
  blank values, or "ß" in `values-de`.
- **No hard-coded text.** Review with
  `grep -rnE '"[A-Z][a-z]+( [a-z]+)+' composeApp/src/commonMain composeApp/src/androidMain composeApp/src/iosMain --include='*.kt'`
  (ignoring comments and `feature/example`). Allowed hits only: exception messages
  (`HttpStatusException`, `AlarmFailures.kt`, `SessionFailures.kt`, `AlarmApiService` fallback, `AccountApiService`'s `INVALID_RESET_CODE` (the
  backend's `{error}` it matches, never shown), the
  activity `error(...)` in `NotificationPermissionController.android.kt`, the iOS storage
  `requireNotNull`s in `PlatformModule.ios.kt`), log lines (`PollenFirebaseMessagingService`,
  `AndroidCredentialStore`) and the
  lake names in `SwissLakes.kt`.

## Multiplatform gotchas

- **`commonMain` has no `String.format`**, no `java.*`, `UUID`, `SimpleDateFormat` — it compiles
  for Android and breaks iOS. Use `kotlin.math` and kotlinx-datetime's `Format { }` builders.
- **Backtick test names may not contain a comma on Kotlin/Native** ("Name contains illegal
  characters").
- **`Icons.Default.*` is not transitive** for iOS; `material-icons-extended` is an explicit
  `commonMain` dependency — keep it.
- `expect`/`actual` files use `.android.kt` / `.ios.kt` suffixes. A composable `expect fun` works.
- **iOS logging goes through `core/console/writeToConsole(message)`**, never `NSLog` directly: a
  Kotlin `String` handed to `NSLog`'s variadic arguments is no Objective-C object, so `%@` reads
  garbage and the app crashes (issue #71). Build the text in Kotlin; the helper escapes `%`.
  Check: `grep -rn 'NSLog' composeApp/src/iosMain` finds only `WriteToConsole.kt`.
- **Native controls on iOS** live in `core/ui/platform/` as `@Composable expect fun Platform…`
  with the screens' one shared call: the Android `actual` is the Material/Meadow control, the iOS
  `actual` builds the UIKit control from Kotlin (`UIKitView`, no Swift, nothing added to
  `objc-entry-points.txt`), tinted with `Color.toUIColor()` (`UIKitColors.kt`). Anything pure
  (conversions, roles) stays in `commonMain` and is tested there (`TimeOfDay.kt`, `AlertSpec.kt`).
  Today: `PlatformTimeField`, `PlatformConfirmDialog`, `PlatformChoiceDialog`,
  `PlatformMenuAnchor` (a choice from a menu, opened from a Meadow field the caller draws: Android
  Material's dropdown or exposed dropdown menu, iOS a pull-down `UIMenu` from an invisible
  `UIButton` over the field) and `PlatformSwitch` — the one iOS `actual` drawn in Compose instead
  of UIKit (an iOS-style switch in the Meadow colours), so it scrolls and sits under the glass like
  any Compose content; `onCheckedChange = null` inside a `toggleable` row. `rememberFieldToolbarOptions`
  is no control but a field's `PlatformImeOptions`: on iOS a `UIToolbar` with previous/next chevrons as
  the keyboard's `inputAccessoryView` (the number pad has no return key), on Android `null`.
- **A `UIKitView` sits behind Compose's canvas**, in a transparent cut-out: Compose drawn later
  (the glass bars) covers it, but the glass blur cannot sample it, and around the native control the
  cut-out shows the window's colour unless the view's own background is set to the colour under it.
  With `isNativeAccessibilityEnabled` VoiceOver reads the UIKit view, so give it the label and value
  in the app language (UIKit's own texts follow the device language) and hide the Compose label.
  An invisible control over Compose content uses `placedAsOverlay = true` (above the canvas, no
  cut-out); Compose's hit testing still decides whether a touch reaches it. Neither kind gets
  touches a Compose layer above takes — but the glass bars take none outside their buttons, so a tap
  on a bar's margin reaches the control beneath, as it reaches a Compose control there.
- **Always compile an iOS target after touching `commonMain`.**
