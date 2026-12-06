# iOS push and crash reporting — feature parity with Android

## Problem Statement

PollenInfo runs on Android and iOS from one shared app, but the iPhone app is missing two things
Android users have:

- **Alarms do nothing on iPhone.** An iPhone user can open the Alarms tab and allow notifications,
  but is then told that push notifications are not available on this device yet. There is no alarm
  list and no way to create a daily report or a threshold alert, which is one of the app's main
  promises ("daily reports and threshold alarms as push notifications").
- **iPhone crashes are invisible.** When the Android app crashes in a release build, the maintainer
  sees it in the crash console with a readable stack trace, and users can switch this off in
  Settings. On iPhone, crashes go unreported: the maintainer learns about them only if a user
  complains, and Settings has no privacy section at all.

Everything else (readings, all stations, the map, the diary, accounts, language, location, dark
mode, the icon and the launch screen) already behaves the same on both platforms. Saving and offering
passwords is already covered on iPhone by the system's password autofill.

## Solution

The iPhone app gets the same alarms and the same crash reporting as the Android app.

**Alarms on iPhone.** After allowing notifications, the iPhone user sees the alarm list and can
create, edit, switch off and delete daily reports and threshold alerts exactly as on Android. The
notifications arrive reliably, also when the app has been closed or swiped away. Their text is
worded on the phone in the language chosen in the app, with the same words, levels and times as on
Android. The server still sends what happened rather than finished text. If the phone cannot word a
notification in time, a short generic notification ("PollenInfo: New pollen notification" in the
phone's language) appears instead, so no alarm is silently lost.

On iPhone, notifications:
- show as a banner with sound, also while the app is open,
- are grouped by type (daily reports, threshold alerts) in Notification Center,
- open the app when tapped,
- raise a badge number on the app icon (how many notifications arrived since the app was last
  opened), which goes back to zero when the app is opened, while the notifications themselves stay
  in Notification Center.

On Android, the app icon's notification dot or count (managed by the phone's launcher) stays as it
is and is now switched on deliberately for both notification types.

The "not available on this device" message disappears from the app on both platforms, because every
supported platform can now receive alarms.

**Crash reporting on iPhone.** Release builds of the iPhone app report fatal crashes to the same
crash console as Android, with readable stack traces for both the shared and the iPhone-specific
code. Like on Android, nothing else is reported: no handled errors, no logs, no user, no station, no
location. Settings on iPhone now shows the privacy switch for crash reports, on by default, and
switching it off stops all reporting. Development builds never report.

**For the maintainer.** The developer-portal and Firebase setup that push and crash reporting need
is done once by hand and documented step by step. The manual iPhone checklist gains rows for every
part that no automated test can reach. Building the iPhone app now requires the maintainer's paid
developer team; a free Apple ID can no longer sign it.

## User Stories

### Alarms on iPhone

1. As an iPhone user, I want to see the alarm list after allowing notifications, so that I can use alarms just like on Android.
2. As an iPhone user, I want to create a daily report alarm, so that I learn the pollen situation at my station at a time I choose.
3. As an iPhone user, I want to create a threshold alert, so that I am warned when the pollen types I react to reach my chosen level.
4. As an iPhone user, I want to edit, switch off and delete my alarms, so that I can adapt them to the season.
5. As an iPhone user, I want the same limit of ten alarms as on Android, so that the app behaves the same on both platforms.
6. As an iPhone user, I want my alarms to arrive even when I have swiped the app away, so that I can rely on them.
7. As an iPhone user, I want my alarms to arrive even when my phone is in Low Power Mode, so that I don't miss a warning on a busy day.
8. As an iPhone user, I want the notification to say the station and the pollen levels ("Pollen in Zürich", "Grasses: High · Birch: Moderate"), so that I know the situation without opening the app.
9. As an iPhone user, I want the notification worded in the language I chose in the app, even when my phone is set to another language, so that the app speaks one language consistently.
10. As an iPhone user who chose "System default" as the app language, I want notifications in my phone's language, so that the setting means the same everywhere.
11. As an iPhone user, I want notifications about missing or old readings ("No current reading — last from 15:00", "No pollen data for today") worded the same as on Android, so that I understand them the same way.
12. As an iPhone user, I want times in notifications in Swiss time, so that they match the alarm times I set, even when I travel.
13. As an iPhone user, I want a generic notification if the app cannot word the message in time, so that I still know something happened and can open the app.
14. As an iPhone user, I want notifications to appear as a banner with sound while I am using the app, so that I notice an alert even then.
15. As an iPhone user, I want daily reports and threshold alerts grouped separately in Notification Center, so that I can tell them apart at a glance.
16. As an iPhone user, I want tapping a notification to open the app, so that I can see the full reading.
17. As an iPhone user, I want a badge number on the app icon for notifications I haven't seen, so that I know there is news while the app is closed.
18. As an iPhone user, I want the badge to go back to zero when I open the app, so that it doesn't show a number that never goes away.
19. As an iPhone user, I want the notifications themselves to stay in Notification Center after I open the app, so that I can still read one I haven't seen.
20. As an iPhone user who has denied notifications, I want the Alarms tab to lead me to the system settings, so that I can turn them on later.
21. As an iPhone user, I want my alarms to keep working after the push address changes (reinstall, restore, system refresh), so that I don't have to set them up again.

### Alarms on Android

22. As an Android user, I want the notification dot or count on the app icon for unread pollen notifications, so that I see there is news, the same way the iPhone shows a badge.
23. As an Android user, I want everything else about alarms to stay as it is, so that this change doesn't disturb me.

### Crash reporting on iPhone

24. As an iPhone user, I want a privacy switch for crash reports in Settings, so that I can decide whether my phone sends them.
25. As an iPhone user, I want crash reports switched on by default with the same switch as on Android, so that both platforms treat my privacy the same way.
26. As an iPhone user, I want crash reports never to contain my location, station, account, email, diary or push address, so that reporting a crash reveals nothing about me.
27. As an iPhone user who switched crash reports off, I want no report sent from then on, also after restarting the app, so that my choice is respected.
28. As the maintainer, I want fatal crashes of the iPhone release app in the same crash console as Android, so that I find and fix problems on both platforms in one place.
29. As the maintainer, I want readable stack traces for crashes in the shared code as well as in the iPhone-specific code, so that I can find the failing line.
30. As the maintainer, I want development builds never to report crashes, so that the console only shows what real users experience.
31. As the maintainer, I want to build a release without uploading debug symbols when I'm offline, so that a missing network doesn't stop a build.
32. As the maintainer, I want unsigned CI builds never to upload anything, so that CI needs no Firebase access.

### Maintainer setup and documentation

33. As the maintainer, I want a step-by-step guide for the developer-portal setup (app identifiers, notification extension, app groups, push key), so that I can do the one-time setup without guessing.
34. As the maintainer, I want a guide for the Firebase setup (iOS apps, configuration files, push key upload), so that push and crash reporting reach the right project.
35. As the maintainer, I want the development and release builds to use separate push environments and separate Firebase app configurations, so that tests never reach real users.
36. As the maintainer, I want the development and release builds to stay installable side by side, so that I can compare them on one iPhone.
37. As the maintainer, I want the iPhone checklist to cover every push and crash-reporting behaviour no automated test reaches, so that I can verify a release by hand.
38. As the maintainer, I want the measured memory use of the notification wording on a real iPhone recorded, so that the design choice is backed by evidence.
39. As the maintainer, I want the privacy manifest and the App Store privacy disclosure to name crash data, so that the app's declarations match what it does.
40. As the maintainer, I want the project rules and the README updated, so that future work does not rely on "iOS has no push".
41. As a developer, I want the server to keep one push sender for both platforms, so that alarm delivery has one code path and one set of tests.
42. As a developer, I want the notification text to come from the same translated strings and the same tested wording on both platforms, so that the texts never drift apart.
43. As a developer, I want code that only served the "push not available" state removed, so that nothing stale is left to maintain or translate.

## User Acceptance Tests

### Alarms on iPhone

1. Given a fresh install of the iPhone app, when the user opens Alarms and taps "Allow notifications" and allows, then the alarm list (empty) and the button to create an alarm are shown, and no "not available on this device" message appears.
2. Given notifications are allowed on the iPhone, when the user creates a daily report for a station due in the next minute, then a notification "Pollen in <station>" with the current levels arrives at that minute.
3. Given a daily report due in the next minute, when the user has swiped the app away before that minute, then the notification still arrives on time.
4. Given a threshold alert whose window is open and whose pollen type has reached the chosen level, when the server's next check runs, then exactly one notification arrives for that type that day.
5. Given the phone's language is German and the app language is English, when a notification arrives, then its title and text are in English.
6. Given the app language is "System default" and the phone is in French, when a notification arrives, then its title and text are in French.
7. Given each kind of message (levels, no pollen, not reported, no current reading today / yesterday / earlier, station unavailable, threshold alert), when it arrives on the iPhone, then its wording is identical to the Android notification for the same message.
8. Given a message the app cannot understand (unknown kind or unknown pollen type), when it arrives, then the generic pollen notification for that station is shown and no pollen type is silently dropped.
9. Given the notification wording on the iPhone is deliberately prevented from running, when a message arrives, then "PollenInfo" / "New pollen notification" in the phone's language is shown.
10. Given the app is open on any screen, when a notification arrives, then it appears as a banner with sound.
11. Given two daily reports and one threshold alert arrived, when the user opens Notification Center, then the daily reports and the threshold alert are in separate groups.
12. Given a notification in Notification Center, when the user taps it, then the app opens.
13. Given the app is closed and three notifications arrive, when the user looks at the home screen, then the app icon shows the badge 3.
14. Given the app icon shows a badge, when the user opens the app, then the badge disappears and the notifications are still in Notification Center.
15. Given the app icon showed a badge that was reset by opening the app, when another notification arrives while the earlier ones are still in Notification Center, then the badge counts every PollenInfo notification currently in Notification Center plus the new one.
16. Given notifications were denied, when the user opens Alarms, then the tab offers to open the system settings, and after allowing there and returning, the alarm list is shown.
17. Given an install with alarms, when the push address changes (e.g. after restoring the phone from a backup), then the alarms keep arriving without the user doing anything.
18. Given the development build and the release build are installed side by side, when an alarm of each fires, then each build gets only its own notification.

### Alarms on Android

19. Given an Android phone with a launcher that shows notification dots, when a pollen notification of either type is in the notification shade, then the app icon shows the dot; when it is swiped away, the dot disappears.
20. Given an Android user with existing alarms, when they update to this version, then their alarms, notifications and notification settings behave as before.

### Crash reporting on iPhone

21. Given the iPhone release app, when the user opens Settings, then a privacy section with the crash-report switch, on by default, is shown.
22. Given a release build with a deliberate test crash in the shared code, when the crash happens and the app is reopened, then the crash appears in the crash console within minutes with readable function names and line numbers of the shared code.
23. Given the same with a crash in the iPhone-specific code, then that crash also appears with readable frames.
24. Given the crash-report switch is off, when a crash happens and the app is reopened, then nothing appears in the crash console, also after another restart.
25. Given a development build, when a crash happens, then nothing appears in the crash console.
26. Given any reported crash, when the maintainer inspects it in the console, then it carries no location, station, account, email, diary entry, push address or custom data.
27. Given the maintainer builds a release with the symbol upload switched off, when the build runs without network, then it succeeds.
28. Given a CI run, when the iPhone app is built unsigned, then no symbols are uploaded and no Firebase access is needed.

### Setup, documentation and privacy

29. Given the documented setup guide, when the maintainer follows it on a fresh developer-portal and Firebase configuration, then both builds sign, install and receive notifications.
30. Given the built release app, when the maintainer inspects its privacy manifest, then crash data is declared as collected, not linked to the user and not used for tracking, alongside the existing declarations.
31. Given the iPhone checklist, when the maintainer reads it, then there is a row for each push and crash-reporting behaviour above that no automated test covers, each with a result recorded on the Simulator and on the iPhone (or a reason why not).

## Definition of Done

- All user acceptance tests pass, recorded in the iPhone checklist on the Simulator and a real iPhone where they apply.
- The memory use of the notification wording on a real iPhone is measured and recorded, and stays within the system's limit for notification extensions.
- iPhone notifications are worded from the same translated texts as Android's, in all four languages.
- The "push not available" state, its message and its translations are gone from the app.
- The server sends one message shape that both platforms understand, and still sends no human-readable text, only data and the names of fallback texts.
- Crash reporting on iPhone sends fatal crashes only, honours the Settings switch, and never runs in development builds.
- The developer-portal, Firebase and App Store privacy steps are documented in the operations runbook.
- The project rules, the README and the iPhone checklist describe the new behaviour; nothing still says that iOS has no push or no crash reporting.
- All automated quality gates pass: app tests on the JVM and on an iOS Simulator, server tests, translations check, Android Lint, iOS compile, and unsigned Debug and Release builds of the iPhone app.
- No regression in Android alarms, notifications or crash reporting.

## Out of Scope

- Opening a particular screen or station when a notification is tapped (no deep links, as on Android).
- A per-type switch for notifications inside iOS settings (iOS has no notification channels); users switch individual alarms off in the app.
- An expiry for notifications that arrive late; both platforms keep the push service's default.
- Building or uploading signed iPhone releases in CI, and App Store submission itself.
- Signing the iPhone app with a free Apple ID (Personal Team); it is no longer supported.
- Reporting handled errors, logs, custom keys or user identifiers, on either platform.
- Wording the fallback text in the app language (it uses the phone's language, an iOS limitation).
- Removing pollen notifications from Notification Center or the Android shade when the app is opened.
- Automatic dependency updates for the iPhone wrapper's Swift packages (updated by hand).
- Any other platform (desktop, web).

## Further Notes

- The design keeps the rule that the server sends what happened and the phone words it. On iPhone,
  this works through a small extension that runs before a notification is shown. The only text-like
  content the server adds is the **name** of a fallback text stored in the iPhone app, never the
  text itself.
- The notification wording on iPhone reuses the shared app code. The first push task measures its
  memory on a real iPhone; if it exceeds the limit for notification extensions, the wording moves
  into a small separate shared module before anything else builds on it.
- Whether the push service accepts the same kind of push address on iPhone as on Android is checked
  in the first push task. The server already accepts both kinds, so the outcome changes only the
  phone's side.
- Push work comes first, crash reporting second.

---

## Technical Annex
> Written against codebase as of: 2026-12-05

### Architectural Decisions

#### Transport and server

- **FCM for both platforms** (Firebase iOS SDK via APNs). No second sender, no `platform` column, no
  migration. `/devices` and `/devices/me/fcm-token` unchanged.
- **Push address:** Firebase Installation ID (FID) preferred, as on Android. If FCM HTTP v1 does not
  deliver by `fid` to an iOS app, iOS sends a classic FCM registration token instead; `FcmPushSender`
  already routes by `isInstallationId` (22 base64url chars → `fid`, else `token`). Verified in the
  first push task.
- **`FcmPushSender.toFcm`** adds an `apns` block to every message (FCM ignores it for Android, as it
  ignores `android` for iOS). `data` stays unchanged and arrives as top-level `userInfo` keys:

  ```json
  "apns": {
    "headers": { "apns-push-type": "alert", "apns-priority": "10" },
    "payload": { "aps": {
      "alert": { "title-loc-key": "alarm_fallback_title", "loc-key": "alarm_fallback_body" },
      "mutable-content": 1,
      "sound": "default",
      "thread-id": "<PushMessage.channel id: daily_report | threshold_alert>",
      "badge": 1
    } }
  }
  ```

  No `apns-expiration` (FCM default). The serialisable model gets `FcmApns(headers, payload)` with
  `aps` keys spelled as above (`@SerialName` for the hyphenated ones).
- **Rule change:** "push without text" now explicitly allows **key names** (`loc-key`,
  `title-loc-key`); the `grep` check in `server/CLAUDE.md` stays valid (it looks for wording, not
  keys). Update the root `CLAUDE.md` core rule ("iOS has no push leg" goes) and
  `server/CLAUDE.md` "Alarm delivery".

#### Shared app code (`:composeApp`)

- **Deep module: notification wording for a given language** (`core/push`, `commonMain`). One
  function combining `parseAlarmPayload` and `notificationText`, with the language chosen
  explicitly instead of taken from the process locale:

  ```kotlin
  suspend fun wordAlarmNotification(
      data: Map<String, String>,
      language: AppLanguage,          // SYSTEM → device language
      clock: Clock,
      strings: NotificationStrings,   // test fake, or resources resolved for `language`
  ): NotificationText
  ```

  The production `NotificationStrings` resolves Compose resources for an explicit language (verify
  in the spike how: a `ResourceEnvironment` for the language if the API allows it, otherwise setting
  the extension process's own `AppleLanguages` before the call). `DateWording` for that language
  likewise. **Decided in task 01 (2026-12-05):** neither works — `ResourceEnvironment`'s constructor
  is internal, and iOS ignores an extension's own `AppleLanguages`. The app shares a
  `NotificationWordsSnapshot` (every `notification_`, `species_`, `severity_`, `date_` text of its
  language) in the App Group on every change and at start; the extension words from it, and from
  the resources (phone language) for "System default". After an app update the snapshot is the old
  version's until the app is opened (a text it lacks gives the fallback). Android's `PollenFirebaseMessagingService` may keep its current path; moving it onto the
  same function is welcome if it simplifies, but it is not required.
- **Exported entry point for the NSE** (`iosMain`), added to `composeApp/objc-entry-points.txt`:
  a Swift-callable function taking `userInfo` as `Map<Any?, *>` (string values only kept), the
  language tag (`String?`, `nil` = system) and a completion with title and body. It must not start
  Koin or Compose UI.
- **NSE framework (option A, decided):** the NSE target links the same `ComposeApp` framework and
  bundles its Compose resources. **Spike in the first push task:** measure peak memory of the NSE on
  a real iPhone (Xcode memory gauge / Instruments) against the extension limit (~24 MB); record it in
  `iosApp/CHECKLIST.md`. **Fallback B:** a new small KMP module (e.g. `:alarmtext`) holding the
  parser, wording and their strings, depended on by `:composeApp` and linked alone into the NSE;
  `checkTranslations` then covers it too. Decide before any further task builds on the NSE.
- **Remove the unavailable path:** `PushTokenResult.Unavailable` (then `PushTokenResult` may collapse
  to the token itself — keep whichever is simpler), `UnavailablePushTokenProvider`,
  `AppError.PushUnavailable`, string `error_push_unavailable` (all four languages), the branch in
  `AlarmsScreen` / `AlarmsUiState`, and the cases in `AlarmRepository(Impl)`, `AlarmFailures`,
  `AlarmAppError`, `AppErrorText`.
- **iOS adapters (thin, `iosMain`):**
  - `IosPushBridge` (Kotlin interface, implemented in Swift):
    `fun installationId(completion: (String?, String?) -> Unit)` (address or error message) and
    `fun setOnAddressChanged(listener: (String) -> Unit)`; exact shape decided in the task, keeping it
    Swift-friendly (no `suspend` across the boundary). `IosPushTokenProvider : PushTokenProvider`
    adapts it (`suspendCancellableCoroutine`; a failure throws, as on Android). Address changes go to
    the existing `PushTokenUpdater` on an app-lifetime scope (Android: `onNewToken`/`onRegistered`).
  - `IosCrashBridge` (Swift): `fun setCollectionEnabled(enabled: Boolean)`.
    `IosCrashReporter(bridge) : CrashReporter`, `isAvailable = true`. `CrashReportingSync` started
    after Koin in `MainViewController`, as `PollenInfoApplication` does on Android.
  - **CrashKiOS** (`co.touchlab.crashkios:crashlytics`) in `iosMain`: `enableCrashlytics()` and
    `setCrashlyticsUnhandledExceptionHook()` at start-up; only the unhandled-exception hook — no
    `recordException`, keys or logs. It links against the Crashlytics SDK the wrapper provides (check
    the linker flags CrashKiOS needs in the KMP framework, e.g. `-ObjC` / undefined-symbol handling).
  - `MainViewController(apiBaseUrl: String, pushBridge: IosPushBridge, crashBridge: IosCrashBridge)`;
    both bridge interfaces exported via `objc-entry-points.txt`.
  - `IosLanguageRepository.set` also writes the tag to the App Group defaults
    (`NSUserDefaults(suiteName = "group.<bundle id base>[.debug]")`, key e.g. `appLanguage`;
    removed for `SYSTEM`), and mirrors the current value at start so an existing choice is shared
    after the update. The group name comes from `Info.plist` (`APP_GROUP`, set from the xcconfig).
- **Android:** `createAlarmNotificationChannels` sets `setShowBadge(true)` on both channels
  (already the platform default; made explicit and documented).

#### iOS wrapper (`iosApp/`)

- **App delegate** (`@UIApplicationDelegateAdaptor` in `PollenInfoApp.swift`):
  `FirebaseApp.configure()`, `registerForRemoteNotifications` at every launch (APNs token handed to
  `Messaging`), `MessagingDelegate` → bridge listener; `UNUserNotificationCenterDelegate.willPresent`
  → `[.banner, .list, .sound]`; on becoming active, badge → 0
  (`UNUserNotificationCenter.setBadgeCount(0)`), notifications kept. Implements `IosPushBridge` and
  `IosCrashBridge` (`Crashlytics.crashlytics().setCrashlyticsCollectionEnabled`).
- **Notification permission:** unchanged — `IosNotificationPermissionController` keeps requesting
  alert + sound + badge (the badge is wanted).
- **Notification Service Extension** (new target, e.g. `NotificationService`, bundle id
  `<app id>.NotificationService`): reads the language from the App Group, calls the Kotlin entry
  point, replaces title and body; sets `badge` = delivered PollenInfo notifications + 1
  (`getDeliveredNotifications`); keeps `thread-id`. On any failure or `serviceExtensionTimeWillExpire`
  it delivers the original content (fallback `loc-key` text, `badge 1`).
- **Fallback texts:** `iosApp/iosApp/Localizable.xcstrings` with `alarm_fallback_title`
  ("PollenInfo") and `alarm_fallback_body` ("New pollen notification") in en/de/fr/it — outside
  `checkTranslations`, reviewed by hand like `InfoPlist.xcstrings`.
- **Signing:** explicit App IDs `ch.stenzel.tim.polleninfo`, `.debug` and their `.NotificationService`
  ids, with Push Notifications and App Groups; groups `group.ch.stenzel.tim.polleninfo` and
  `.debug`. Entitlements per configuration: `aps-environment` `development` (Debug) / `production`
  (Release), the App Group on app and NSE. Personal Team no longer supported (update
  `Local.xcconfig.example`, README "Getting started", checklist row 5).
- **Firebase SDK via Swift Package Manager** (`firebase-ios-sdk`: `FirebaseMessaging`,
  `FirebaseCrashlytics`), version pinned, `Package.resolved` committed; updated by hand (note in
  `.claude/rules/build-and-ci.md`; Dependabot does not cover it).
- **Config files:** `iosApp/Config/Firebase/Debug/GoogleService-Info.plist` and
  `…/Release/…`, committed (not secret). Build phase "Copy Firebase Config" copies the
  configuration's file into the app bundle under its fixed name.
- **Crashlytics:** `FirebaseCrashlyticsCollectionEnabled = NO` in the Debug `Info.plist` (preprocessed
  like `NSAllowsLocalNetworking`); release collection then follows the user's switch via the bridge.
  Build phase "Upload dSYMs" (Crashlytics `upload-symbols` / `run`), Release only, includes the
  Kotlin framework's dSYM; skipped when `POLLENINFO_UPLOAD_DSYMS = NO` (git-ignored
  `Local.xcconfig`) or when `CI` is set. Debug information format `dwarf-with-dsym` in Release.
- **Privacy manifest:** add collected data type Crash Data (not linked, no tracking, purpose App
  Functionality); add the App Group `UserDefaults` reason (`1C8F.1`) next to `CA92.1`; re-check with
  `nm -u`. The NSE gets its own `PrivacyInfo.xcprivacy` if it uses required-reason APIs.
- **Privacy rule:** the Crashlytics grep check in `.claude/rules/push-and-crash.md` is extended to
  `iosApp/` and `composeApp/src/iosMain` (`recordError|setCustomValue|setUserID|log\(`).

#### Documentation

Update: root `CLAUDE.md`, `server/CLAUDE.md`, `composeApp/CLAUDE.md` (push/crash rows, `iosMain`
bindings, the entry-points list), `.claude/rules/push-and-crash.md` (both platforms; widen its
`paths` to `iosApp/**`), `.claude/rules/ios-wrapper.md` (entitlements, NSE, App Group, build phases,
Firebase files, Personal Team), `.claude/rules/build-and-ci.md` (SPM), `README.md` (Alarms "on
Android" → both; Getting started), `deploy/README.md` (portal, APNs key, Firebase iOS apps, privacy
label, manual checks), `iosApp/CHECKLIST.md` (rewrite row 31, new rows).

### Automated Testing Decisions

- **Good tests here** check observable behaviour: which title and body a given payload and language
  produce, which JSON the server sends, which state the Alarms screen shows — never internals such as
  which resource object was looked up. Fakes are hand-written; no mocking framework; test names are
  backtick sentences without commas.
- **Notification wording for a language** (`commonTest`, new or extended next to
  `AlarmNotificationTextTest` / `AlarmPayloadParserTest`, using their marker-string fakes): every
  `kind`, unknown kind / species / severity → generic, missing station name → abbreviation,
  `no_current_reading` today / yesterday / earlier judged in Swiss time with a fixed `Clock`,
  each of the four languages and `SYSTEM` reaching the strings lookup. Runs on the JVM and on the
  iOS Simulator (`iosSimulatorArm64Test`).
- **Unavailable path removal:** adjust `AlarmsViewModelTest`, `AlarmRepositoryImplTest`,
  `AlarmAppErrorTest`, `AppErrorTextTest` and `FakePushTokenProvider` so no test knows the state.
- **Server:** extend `FcmPushSenderTest` (MockEngine, prior art in the same file) to pin the whole
  `apns` block, `thread-id` per channel, and that `data` and `android` are unchanged.
- **Not automated (manual, `iosApp/CHECKLIST.md`):** `IosPushTokenProvider`, `IosCrashReporter`,
  the App Group mirror, the Swift app delegate and the NSE, the wrapper configuration, and Android's
  `setShowBadge`. There is no `iosTest` source set; these adapters stay thin so the logic lives in
  common code. Simulator rows use `xcrun simctl push booted <bundle id> <payload>.apns` with sample
  payloads per `kind` and language, plus one with the NSE disabled (fallback text); iPhone rows cover
  end-to-end delivery from production with the app swiped away, the badge, grouping, the NSE memory
  spike and a deliberate test crash in a local build (never committed).
