---
paths:
  - "composeApp/src/**/feature/**"
---

# Screen behaviour worth knowing

Details live in the ViewModels and their tests; these are the decisions that are easy to break.

- **Home** observes the stored station (station changes only via Settings; the pin icon is
  decorative). The feeling prompt shows once per Swiss day: logged out, a tap sends
  `HomeEvent.OpenAccount` and records nothing; logged in, it waits for `today()` (re-asked on every
  load, refresh and session change) and hides on success or a `SignedOutException`. Dismissal is
  per phone. The card is **inline** (green `primary` card between the gauge card and the tiles; faces
  worst left to best right, `Feeling`'s declaration order), so the list end needs only
  `LocalBottomBarPadding`; a save error shows as a `Banner` inside it. Species are a two-column grid
  of `SpeciesTile`s, worst first. Loading is `HomeSkeleton` (shimmer) under the real station name;
  an error is a `StatusCard` with the existing wording and Retry.
- **All stations** fans out one `/measurements` request per station in parallel (no batch
  endpoint); a failure is `Unavailable` for that row only. Full-screen `Error` only if the station
  list fails or **every** station is `Unavailable`. A refresh replaces all rows at once with the
  round's final result. The map card (with the five-level legend, silent to screen readers) stays
  fixed above the list; only the list (heading "Stations" + "Refreshed …" as its first item, then
  one rounded row per station: dot, name, "level · driving type", reserved stale-icon slot,
  chevron) scrolls and pulls to refresh. Stale rows show a warning icon and "Reading not current"
  in their line. The selected row is `primaryContainer` with a `primary` edge and expands to the
  reading pill and a `SpeciesTileGrid`. Loading is `AllStationsSkeleton`, a full-screen error a
  `StatusCard` with Retry. The overline ("15 stations · MeteoSwiss") shows in every state: the loaded
  count, or `KNOWN_STATION_COUNT` (15) before that. Selection is `Content.selectedAbbr`; the scroll to it is an event
  (`ScrollToStation`, list index offset by the heading item); a row scrolled to the top keeps `ROW_GAP` (the list's top
  padding) to the map card. Never touches the stored station.
- **Map** (`feature/allstations/map/`, border and projection in `core/map/`; pure Kotlin, tested): border `SWISS_BORDER` (Natural Earth
  1:10m, Douglas–Peucker 0.01°), lakes `SWISS_LAKES` (0.003°; Bodensee and Lago Maggiore omitted on
  request; landmarks only), equirectangular projection scaled by cos 46.8° — border, lakes, dots
  and the tab icon all go through the same `project`. Tap = **nearest** dot within `TAP_RADIUS`
  24 dp (`nearestStation`, ties → alphabetically first). One `clearAndSetSemantics` node, no focus
  stop per dot. Land `meadowColors.mapLand`, border `primary` at 55 %, 12 dp dots in a 2 dp ring of
  the card colour; the selected dot is 18 dp in a halo of its colour with a "Name · Level" `primary`
  tag above it (below it when there is no room, kept inside the map sideways).
- **Diary** is gated on a session (`SignedOut` fetches nothing). Each load fetches the history and
  `entries(from, until)` **in parallel**, window computed on the phone with
  `historyWindow(range, swissToday(clock))`; either failing is `Error` (a chart without the feeling
  line would read as "no answers"). Station, range and checked types are ViewModel fields, never
  persisted; the station dropdown never writes the stored station. Feelings share the y-axis via
  `Feeling.level` (higher is worse). The chart never bridges a missing day. The window ends
  **today** (`historyWindow` on both sides): today's answer is drawn, its pollen is a gap (no daily
  mean before the day is over) and today is not marked otherwise. An answer recorded on Home reaches
  the Diary through `DiaryRepository.recorded` (the shared single; no replay, success only): it joins
  a shown chart at once, without a request or `isLoading`; during a load it is kept for that load's
  result (its answers request may already have returned); `Error` and `SignedOut` ignore it (the
  next load asks for it).
  `DiaryChartGeometry` and `diaryChartDescription` are pure. Layout: intro line, `DropdownPill`
  (Android a Material dropdown menu; iOS the native pull-down menu with the diary's station ticked,
  see Onboarding and Change station) + `SegmentedToggle` (wrapping when they don't fit), the chart card titled with
  `DateWording.dateRange` plus the "Your feeling" legend, then one tick chip per type in its line
  colour (unmeasured: disabled, dimmed, "Not measured here"), then the disclaimer. The chart's right
  axis shows the feeling faces (`Feeling.icon()`, 16 dp × font scale, tinted `primary`) instead of
  feeling words, and its left axis short level words (`chartLabelResource()`, `diary_chart_level_*`:
  "Mod.", "V.high"; full words everywhere else), so the plot keeps most of the card's width on small
  phones, and its lines thinner by range (`diaryChartStrokes`: week as before, month thinner, year
  thinnest) so a year stays readable (issue #61, decided with the maintainer; Figma's Diary screens
  match); week ticks are weekdays. Loading is `DiarySkeleton`, the gate a start-aligned neutral
  `StatusCard` with the four points, an error a `StatusCard` with Retry.
- **Alarms**: permission gate first; the list loads only on the first `ENABLED` (no backend
  contact or registration before). `onResume()` reloads quietly. The switch is optimistic (full `PUT`,
  flip back + `ToggleFailed` event on failure). Limit `MAX_ALARMS` = 10 (backend's limit).
  Each alarm is an `AlarmCard` worded from `AlarmSummary`'s parts (`typeSummary`, `daysSummary` —
  spoken for the weekday circles — `speciesSummary`; the minimum tag `alarm_tag_minimum` /
  `alarm_tag_any`); the card is one focus stop, its switch ("Alarm for …") another. The switch is
  `core/ui/platform/PlatformSwitch`: Android Material's switch; iOS an iOS-style switch drawn in
  Compose (51×31 track, `primary` on / `surfaceContainerHighest` off, white thumb with a shadow,
  animated, no ripple, `Role.Switch`), not `UISwitch`. A paused card
  dims only its fill and type tile (`PAUSED_ALPHA`) — dimming its text would break 4.5:1 — and
  shows the `alarm_paused_label` overline. The header carries the `alarm_count` chip ("3 of 10")
  once there are alarms. The gold create button (Material's extended FAB names itself by its icon, so the icon carries `alarm_create`) and the snackbar (inverse colours) float in one
  column above the tab bar, the button above the snackbar — no `Scaffold`. Gate, empty state and
  load error are `StatusCard`s (the empty state's button is the screen's one `Accent`); loading is
  `AlarmsSkeleton`.
- **`AlarmRepositoryImpl` registers lazily** via one `withDevice { }`: no token → push address →
  `POST /devices`. A `401` clears the token, registers once and retries once, behind a `Mutex`
  (a newer stored token is reused). A `404` on a single alarm is `AlarmNotFoundException` — no
  re-registration. `updateToken` is not a `withDevice` call: without a stored token it does nothing.
- **Alarm editor**: leaving goes through `onBack()` (discard dialog when `isDirty`), using
  `NavigationBackHandler` (`navigationevent-compose`) — the back button, Android's back and the
  iPhone's left-edge swipe alike (a swipe with unsaved changes shows the alert and keeps them). The type is two `TypeCards` (one radio
  group); an existing alarm's type is locked — neither card selectable, the other one dimmed with a
  lock. Days are `DayToggles` (one checkbox per circle, spoken by its full name; each circle keeps its size and its `DayLabel` shrinks to fit at a large font size, as on the cards); times are
  `TimeField`s (`core/ui/platform/PlatformTimeField`). Android: a `SelectField` opening the Meadow
  time picker (overline, large hour/minute boxes, 24-hour dial, Cancel/OK). iOS: the Meadow frame
  and label around the native compact `UIDatePicker` pill, which opens the iOS wheel — 24-hour
  (`de_CH` locale), UTC so a time of day is not shifted, Meadow primary tint, the pill's Dynamic
  Type capped at Accessibility Medium so the window's two fields fit side by side; VoiceOver reads
  one button "label, time" in the app language, a disabled field opens nothing. An invalid window
  turns the end field red on both. The discard and delete questions are `ConfirmDialog`s: Android
  the Meadow dialog (discard: sage badge, red `Danger` button; delete: warm badge); iOS a native
  `UIAlertController` alert without icon — the discard and delete answers red (`.destructive`),
  "Keep editing" / Cancel in the cancel role (bold, left of the red answer). A save or delete error sits
  in the action bar above Save. The station is a `SelectField` whose menu is the platform's, as on
  Onboarding and Change station (disabled while saving: no menu opens). Loading is `AlarmEditorSkeleton`, a load error a `StatusCard` with
  Retry. Windows across midnight are out of scope.
- **Account**: `MeadowTextField`/`PasswordField`s, a request error as a `Banner` (red error icon) under the fields (registration has **no** no-recovery caution since a password can be reset), the consent as a raised card with `MeadowCheckbox` (one toggleable `Role.Checkbox` focus stop) holding, under the sentence, a "Read the privacy policy" link (`settings_privacy_policy_url`, its own ≥ 48 dp `clickable` and focus stop with the click label `settings_privacy_policy_action`; its tap never toggles the consent); the log-in form opens with a key badge (`core/ui/layout/KeyBadge`) and has a right-aligned `Text` button "Forgot password?" under the password (log-in mode only, `AccountUiState.showsForgotPassword`; `AccountEvent.ForgotPassword(email)` opens `Screen.ResetPassword` with the trimmed address typed so far, `null` when empty). After a successful login/registration, offer the credentials to `CredentialStore.save`
  (except a login made with the credential the manager just handed over); `Done` follows whatever
  happens. In `LOGIN` mode, `offer()` first. `logout()` clears locally **whatever the server
  answers**. A `401` on an authenticated call → `sessions.clear()` (only if the refused session is
  still stored). `AndroidCredentialStore` follows the current `ComponentActivity` via
  `ActivityLifecycleCallbacks` (weakly) and logs exceptions by type only, never with credentials.
  On iOS `save` shows the system's dialog and `offer()` is always `null` (`ios-wrapper.md`).
- **Reset password** (`feature/passwordreset`, `Screen.ResetPassword(email)`, non-tab, back button
  leaves): overline `settings_section_account`, title "Reset password". **Email step:** key badge,
  intro, the email field pre-filled from the log-in form (`ResetPasswordViewModel.email`, read-only
  while sending), a request error as a red-icon `Banner` in a polite live region
  (`ErrorContext.SEND_RESET_CODE`), "Send code" (`Primary`, enabled for a plausible address). Any
  success moves to the **code step**, which says the same thing for every address: a code was sent
  if an account exists for it, valid for 15 minutes (`RESET_CODE_VALIDITY_MINUTES`, the server's
  `RESET_CODE_TTL`). A failure (`429`, offline) keeps the email step. The language sent is
  `DisplayLanguage` (the chosen one, or the device's if de/fr/it, else `en`). Under the message the
  code step holds the address as a **read-only** email/user-name field (iOS autofill pairs a new
  password only with a user name on screen — a deliberate addition to the Figma frame), the code
  (`MeadowTextField`, digits only up to 6, number keyboard, `ContentType.SmsOtpCode`, a neutral
  "the 6 digits from the email" hint while incomplete), new password and its repetition
  (`PasswordField`s, `ContentType.NewPassword`, the registration's hint/too-long/mismatch texts) — on iOS the three
  have the native previous/next bar above the keyboard (`fieldSteps`; the read-only address is not part of it) —, a
  request error as a red-icon `Banner` in a polite live region (`ErrorContext.RESET_PASSWORD`;
  `AppError.InvalidResetCode` for a wrong/expired code) and "Reset password" (`Primary`, enabled by
  `ResetPasswordFormState.canReset`). Success: the repository stores the session, then
  `CredentialStore.save(address, newPassword)`, then `ResetPasswordEvent.Done` once, whatever the
  password manager does; `AppNavigation` pops back past `Screen.Account` (inclusive), so the screen
  that asked for the login (e.g. the Diary) shows logged in. A failure keeps the code step. Under
  "Reset password" two `Text` buttons in a `FlowRow` (side by side, or stacked where the labels do
  not fit, as in French — never a broken label): **"Send new code"**, disabled for
  `RESEND_WAIT_SECONDS` (60, the server's `RESET_RESEND_INTERVAL`) after each accepted request with
  "(0:42)" in its text and the remaining seconds in words as its accessible label
  (`reset_resend_wait_description`, not a live region — it would talk every second); at zero it asks
  again for `sentTo` and stays on the code step (a failure shows the send error there). **"Change
  email"** returns to the email step with the address kept. The countdown is the ViewModel's
  (`delay` on the main dispatcher, so tests drive it with the test dispatcher's time); the server's
  per-account limits stay silent, so the app cannot tell a dropped email.
- **Settings** observes the station, the session and the crash-report choice; layout: the green account card (email and "Log out" — which asks first in a `ConfirmDialog`: Android the Meadow dialog, iOS a native alert with "Log out" not red (the alert is Meadow-tinted, which iOS 26's glass alerts ignore: label colour) and Cancel — or "Not logged in" and "Log in"; "Logged in as" is split off `settings_account_logged_in_as` only where the address ends the sentence), then one overline + raised card per group (station, language, privacy, data source, impressum, and "Delete account" in red while logged in, opening the `DeleteAccount` screen: the warning, the password field, a request error as a `Banner`, the `Danger` button; `DeleteAccountViewModel` leaves with `DeleteAccountEvent.Done` once — on success, on a `SignedOutException` and on a logout elsewhere; while it deletes, the back button and the system back (Android's back, the iPhone's left-edge swipe) do nothing, and a started deletion runs to its end (`NonCancellable`) even if the screen goes, so a deleted account never leaves its session on the phone), each row an icon tile, title, subtitle (the row's action wording) and a chevron or open-link icon, the deletion note under the impressum card, the version line; the station name falls
  back to the stored one, never an error. The language row opens the choice of every
  `AppLanguage` (`PlatformChoiceDialog`): Android a Material dialog with radio buttons and Cancel; iOS
  a native action sheet titled "Language", the current one prefixed "✓ " (`CURRENT_CHOICE_MARK`:
  action sheets have no checked state, VoiceOver reads the mark as part of the label), Cancel last
  (iOS 26 shows it centred on the iPhone; an iPad gets a popover at the screen centre). Choosing
  applies the language at once. The Privacy section is always shown: first the "Privacy policy" row
  (open-link, `settings_privacy_policy_url` — `https://polleninfo.ch/<lang>/privacy/` per language,
  so "System default" on an unsupported language opens `en`), then the crash-report switch (whole
  row `toggleable` with `Role.Switch`; the `PlatformSwitch` in it takes no clicks — Material on
  Android, the iOS-style switch on the iPhone, as on the alarm card), only when `CrashReporter.isAvailable`; the switch only writes
  `CrashReportingPreferences`, never the reporter; a failed write puts the switch back and sends
  `SettingsEvent.CrashReportsSaveFailed` (snackbar). The MeteoSwiss attribution (`settings_data_source_attribution`) is prescribed
  per language — **do not rephrase** (French keeps "Source:" without the space). Links go through
  `LocalUriHandler` and `core/ui/link/openSafely` (no browser or mail app: the tap does nothing).
- **Onboarding and Change station** share `StationPickerContent`, a block of the screen's scrolling
  content: `SelectField` dropdown, then the tonal "Use my location", a location failure as a
  `Banner` below; a shimmer while loading; a failed list is an inline card with Retry in their place
  (Continue stays disabled, nothing is picked). Change station puts the two on a `surface` card
  (`inCard`). The station menu (here, in the alarm editor and the Diary's pill) is
  `core/ui/platform/PlatformMenuAnchor` around the Meadow field: Android the Material exposed
  dropdown menu (the Diary pill: a dropdown menu); iOS the native pull-down `UIMenu`, opened by an
  invisible `UIButton` laid over the field (`placedAsOverlay`), one entry per station in list order
  (`.fixed`), the current one ticked (`.on`; none before a pick), the field's arrow not turned.
  VoiceOver reads the field once, as that button, "Station, Bern" in the app language. While a menu
  is open on the Simulator, UIKit also raises the software keyboard (any first responder does it;
  Compose always keeps one). Onboarding opens with `OnboardingIllustration` (decorative `Canvas`: outline and
  station dots through `SwissMapProjection`, gold halo on the current pick, grains — dots only once
  the list has loaded) and its own `OnboardingWashes` via `ScreenFrame(washes = …)`.
