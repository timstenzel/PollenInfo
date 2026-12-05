---
paths:
  - "androidApp/**"
  - "composeApp/src/androidMain/**"
  - "composeApp/src/**/core/push/**"
  - "composeApp/src/**/core/crashreporting/**"
  - "server/src/**/alarm/push/**"
  - "iosApp/**"
---

# Firebase and push (Android and iPhone)

- FCM is the main Play-services dependency (the others: Firebase Crashlytics and Credential
  Manager's `credentials-play-services-auth`). Location stays Play-free.
- `androidApp/google-services.json` is committed (not a secret) and holds clients for
  `ch.stenzel.tim.polleninfo` and `.debug`; re-download after adding an app id.
- **The push address is the Firebase Installation ID**, not a registration token
  (`firebase_messaging_installation_id_enabled` in the manifest; `getToken()` then throws). The
  "token" names (`fcmToken`, `fcm_token`, `PushTokenProvider`) are kept and carry the FID. A *failed*
  task throws (screen offers Retry). Every supported platform can receive push, so there is no
  "unavailable" answer.
- Channels `daily_report` / `threshold_alert` (= server `PushChannel` ids) are created in
  `PollenInfoApplication` and again in `MainActivity.onCreate` (renames on language change). Both
  set `setShowBadge(true)` — the platform default, made explicit as the counterpart of the iPhone's
  badge (`.claude/rules/ios-wrapper.md`); the launcher's dot or count is the launcher's, and like the
  importance the setting only applies when a channel is first created.
- **Android: every message is data-only for it** (FCM drops the `apns` block) and reaches
  `PollenFirebaseMessagingService.onMessageReceived`: `parseAlarmPayload` (pure) → `notificationText` (pure) → post. Anything not understood becomes
  `AlarmNotificationContent.Generic` — never a list that silently drops a type. Times in
  `Europe/Zurich`. The service aligns `Locale.getDefault()` with `appLanguageContext()` first.
- `onRegistered(fid)` → `PushTokenUpdater` with `runBlocking` + 20 s timeout (the service may stop
  as soon as it returns). Failures are only logged.
- Testing by hand: the Firebase console can't send data-only messages — run `:server:run` with
  `FCM_CREDENTIALS` and an alarm due in a minute, or POST
  `{"message":{"fid":…,"android":{"priority":"HIGH"},"data":{…}}}` to FCM HTTP v1.

## iPhone

- **Same Firebase project, same sender.** The backend's message (`FcmPushSender`, see
  `server/CLAUDE.md`) carries an `apns` block: a visible alert push whose alert holds only the
  fallback text **key names**, `mutable-content` so the notification extension words it from the
  data keys (top-level `userInfo`), `thread-id` = channel id (grouped by type), sound, `badge`.
  Console setup (APNs key upload, the two iOS apps, their config files): `deploy/README.md`,
  "iPhone: Firebase setup". Config files `iosApp/Config/Firebase/<Debug|Release>/GoogleService-Info.plist`
  (committed, not secret), copied into the app by the build phase "Copy Firebase Config".
- **SDK:** `firebase-ios-sdk` through Swift Package Manager in the Xcode project, exact version,
  products `FirebaseMessaging` and `FirebaseInstallations` (app target only — the extension links no
  Firebase). Updated by hand (`.claude/rules/build-and-ci.md`).
- **The push address is the Firebase Installation ID here too**: `FirebaseMessagingInstallationIdEnabled`
  in `Info.plist` (FCM then issues no registration token; the token APIs are deprecated and would
  warn). Whether FCM HTTP v1 delivers to the iOS app by `fid` is checked end to end
  (`iosApp/CHECKLIST.md`, row "Push address kind").
- **Bridge:** `IosPushBridge` (`iosMain/core/push`, Kotlin interface, its two members listed in
  `composeApp/objc-entry-points.txt`, taken by `MainViewController(apiBaseUrl, pushBridge)`) is implemented by `PushBridge.swift`:
  `requestAddress` = `Messaging.register` → `Installations.installationID`, waiting for the APNs
  token first (`FirebaseAppDelegateProxyEnabled` is off; the app delegate hands the token over);
  `setOnAddressChanged` gets every `messaging(_:didReceiveRegistration:)` (at each launch and after
  a change; the latest one replayed when the listener is set). `IosPushTokenProvider` adapts the
  first (a failure or no answer within 30 s throws → Retry); `forwardPushAddressChanges` sends the
  second to `PushTokenUpdater` on an app-lifetime scope (so a registered iPhone sends its address
  once per launch, which also repairs a failed update). Failures only logged, without the address.
- **Presentation:** in the foreground a banner with sound and list entry
  (`UNUserNotificationCenterDelegate.willPresent`); a tap opens the app (no deep link). Notification
  permission: the shared code's prompt (alert, sound, badge). Wording, fallback and badge: the
  extension (`.claude/rules/ios-wrapper.md`).
- **Testing by hand:** a signed build against `:server:run` with `FCM_CREDENTIALS`; the Simulator of
  an Apple-silicon Mac receives real APNs pushes (iOS 26.2; `xcrun simctl push` skips the extension).

# Crash reporting (Android)

- **Firebase Crashlytics, release builds only**, same Firebase project and `google-services.json`;
  no new secret. Library in `:composeApp`'s `androidMain` (BoM version), Gradle plugin in
  `:androidApp`. iOS has none yet (needs the native SDK, dSYM upload and a Kotlin bridge).
- **Fatal crashes and ANRs only.** No `recordException`, no custom keys, no logs, no user id —
  nothing that could carry a location, station, account, email, diary or token. Check:
  `grep -rnE 'setCustomKey|setUserId|recordException|Crashlytics.*\.log\(' composeApp/src androidApp/src`
  finds nothing. Crashlytics identifies the install by the FID (the same one push uses).
- **Debug builds never report:** `firebase_crashlytics_collection_enabled=false` in
  `androidApp/src/debug/AndroidManifest.xml`. Verify with `grep -l 'firebase_crashlytics_collection_enabled'
  androidApp/build/intermediates/merged_manifest/*/process*MainManifest/AndroidManifest.xml` — only debug matches.
- **Readable traces:** the plugin uploads the R8 mapping of every release (see Commands for the
  `polleninfo.uploadCrashlyticsMapping` switch); `proguard-rules.pro` keeps `SourceFile,LineNumberTable`
  and exception class names (the library's consumer rules do not).
- **Opt-out:** the user's switch (`CrashReportingPreferences`, on by default) is the **single source
  of truth**. `CrashReportingSync` (`core/crashreporting`, tested) applies every distinct stored value
  to `CrashReporter.setEnabled` — nothing else calls it — and swallows read failures (Firebase keeps
  its persisted value). `PollenInfoApplication.onCreate` starts it after Koin on a process-lifetime
  scope, so FCM-started processes honour it too. `FirebaseCrashReporter(collectionAllowed)` gets
  `!FLAG_DEBUGGABLE` from `platformModule` and then always disables: a runtime call overrides the
  debug manifest flag, so it must never pass `true` in a debug build.
- No NDK plugin (no native code of our own). Manual end-to-end check and the release disclosures
  (Data safety, privacy policy): `deploy/README.md`, "Crash reporting manual check".
