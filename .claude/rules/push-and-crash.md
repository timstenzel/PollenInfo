---
paths:
  - "androidApp/**"
  - "composeApp/src/androidMain/**"
  - "composeApp/src/**/core/push/**"
  - "composeApp/src/**/core/crashreporting/**"
  - "server/src/**/alarm/push/**"
---

# Firebase and push (Android)

- FCM is the main Play-services dependency (the others: Firebase Crashlytics and Credential
  Manager's `credentials-play-services-auth`). Location stays Play-free.
- `androidApp/google-services.json` is committed (not a secret) and holds clients for
  `ch.stenzel.tim.polleninfo` and `.debug`; re-download after adding an app id.
- **The push address is the Firebase Installation ID**, not a registration token
  (`firebase_messaging_installation_id_enabled` in the manifest; `getToken()` then throws). The
  "token" names (`fcmToken`, `fcm_token`, `PushTokenProvider`) are kept and carry the FID. A *failed*
  task throws (screen offers Retry); `Unavailable` means "platform cannot receive push" (iOS).
- Channels `daily_report` / `threshold_alert` (= server `PushChannel` ids) are created in
  `PollenInfoApplication` and again in `MainActivity.onCreate` (renames on language change). Both
  set `setShowBadge(true)` — the platform default, made explicit as the counterpart of the iPhone's
  badge (`.claude/rules/ios-wrapper.md`); the launcher's dot or count is the launcher's, and like the
  importance the setting only applies when a channel is first created.
- **Every message is data-only** and reaches `PollenFirebaseMessagingService.onMessageReceived`:
  `parseAlarmPayload` (pure) → `notificationText` (pure) → post. Anything not understood becomes
  `AlarmNotificationContent.Generic` — never a list that silently drops a type. Times in
  `Europe/Zurich`. The service aligns `Locale.getDefault()` with `appLanguageContext()` first.
- `onRegistered(fid)` → `PushTokenUpdater` with `runBlocking` + 20 s timeout (the service may stop
  as soon as it returns). Failures are only logged.
- Testing by hand: the Firebase console can't send data-only messages — run `:server:run` with
  `FCM_CREDENTIALS` and an alarm due in a minute, or POST
  `{"message":{"fid":…,"android":{"priority":"HIGH"},"data":{…}}}` to FCM HTTP v1.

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
