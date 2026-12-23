---
paths:
  - "iosApp/**"
  - "composeApp/src/iosMain/**"
---

# iOS wrapper configuration

The Xcode wrapper is `iosApp/` (configurations in `iosApp/Config/`, hand-written preprocessed
`iosApp/iosApp/Info.plist`, manual checks in `iosApp/CHECKLIST.md`). Its `Info.plist` needs:

| `Info.plist` key | Value | Needed by |
| --- | --- | --- |
| `NSAppTransportSecurity.NSAllowsLocalNetworking` | `true` (debug only) | Cleartext dev backend |
| `NSLocalNetworkUsageDescription` | English sentence (debug only, not translated — developer-facing) | iOS's Local Network prompt when an iPhone reaches the Mac's LAN backend |
| `NSLocationWhenInUseUsageDescription` | English sentence; de/fr/it in `iosApp/iosApp/InfoPlist.xcstrings` (outside `checkTranslations`, reviewed by hand). iOS words the prompt in the **device** language, not the app language chosen in Settings (accepted limitation) | **Mandatory** — without it `CLLocationManager` silently never prompts |
| `NSLocationDefaultAccuracyReduced` | `true` | Coarse location only |
| `CFBundleLocalizations` | `en`, `de`, `fr`, `it` | `IosLanguageRepository` |
| `CFBundleDevelopmentRegion` | `en` | English fallback |
| `CFBundleShortVersionString` / `CFBundleVersion` | e.g. `1.0.0` / `1` (whole number) | `IosAppInfo` (version line hidden otherwise) |
| `APP_GROUP` | `$(APP_GROUP)` (app and extension) | `IosLanguageRepository` (mirror), `NotificationService` (reads the language) |
| `FirebaseMessagingInstallationIdEnabled` | `true` (app) | FCM addresses the app by its Firebase Installation ID, as on Android |
| `FirebaseAppDelegateProxyEnabled` | `false` (app) | No swizzling: the app delegate hands the APNs token to Firebase itself |
| `FirebaseCrashlyticsCollectionEnabled` | `false` (Debug only, `POLLENINFO_DEBUG_BUILD`) | Debug builds never report crashes |
| `ITSAppUsesNonExemptEncryption` | `false` (app) | App Store Connect: the app uses only exempt encryption (HTTPS through the system), so no export-compliance question per build |

- **Own iPhone:** both configurations end with `#include? "Local.xcconfig"` (git-ignored;
  `Local.xcconfig.example` documents it): `DEVELOPMENT_TEAM` and, Debug only, an `API_BASE_URL` the
  phone can reach (the Mac's LAN address; `NSAllowsLocalNetworking` covers it). The committed
  `BUNDLE_ID_BASE` (`Base.xcconfig`) is the final `ch.stenzel.tim.polleninfo`, registered to the
  maintainer's paid team with **explicit** App IDs (push and App Groups need them; portal steps in
  `deploy/README.md`, "iPhone: developer portal setup"). A free Apple ID ("Personal Team") can no
  longer sign the app. Release re-assigns production after the include. Never commit a team, a
  personal identifier or a private address.
- **Configurations:** `Base.xcconfig` (identifier base, `MARKETING_VERSION`, no team), `Debug.xcconfig`
  (`.debug` suffix, "PollenInfo (debug)", local backend, `POLLENINFO_LOCAL_NETWORKING` and
  `POLLENINFO_DEBUG_BUILD` for the `Info.plist` preprocessor), `Release.xcconfig` ("PollenInfo",
  production, `POLLENINFO_UPLOAD_DSYMS = YES` before the `Local.xcconfig` include, which may set
  `NO`). Both set
  `APP_BUNDLE_IDENTIFIER` (the app's id; `PRODUCT_BUNDLE_IDENTIFIER` of the app, plus
  `.NotificationService` for the extension), `APP_GROUP` (`group.<base>[.debug]`) and
  `APS_ENVIRONMENT` (`development` / `production`). Technical target settings stay in the project
  file.
- **Entitlements** (`iosApp/Config/Entitlements/`, build settings expanded by Xcode):
  `PollenInfo.entitlements` (app: `aps-environment` = `$(APS_ENVIRONMENT)`, App Group
  `$(APP_GROUP)`, Associated Domains `$(ASSOCIATED_DOMAIN)`) and `NotificationService.entitlements` (extension: the App Group). An unsigned
  build (`CODE_SIGNING_ALLOWED=NO`) drops them; checks that need them use a signed build — on the
  Simulator Xcode's local signing applies them as simulated entitlements.
- **Notification Service Extension** (target `NotificationService`, folder `iosApp/NotificationService/`,
  embedded in the app's `PlugIns/`): links the same static `ComposeApp` framework and gets its own
  copy of the Compose resources through its own "Compile Kotlin" phase (the Gradle task puts them in
  the bundle of the target that runs it). It calls `wordPushNotification` (exported) with the App
  Group's name and replaces title and body, keeping everything else (`thread-id`, sound). It links
  no Firebase; `CrashlyticsLinkStub.swift` satisfies the one Crashlytics symbol CrashKiOS's interop
  in the framework forces (`.claude/rules/push-and-crash.md`, "Crash reporting on iPhone"). **iOS
  ignores an extension's own `AppleLanguages`**, so its resources always answer in the phone's
  language: for a chosen app language the Kotlin side words from the snapshot of the notification
  texts the app shares in the App Group (`SharedNotificationLanguage`, keys `appLanguage` and
  `notificationWords`); for "System default", or before the app has shared a snapshot, from the
  resources. On a failure or
  `serviceExtensionTimeWillExpire` it delivers the push as it came: the alert's `title-loc-key` /
  `loc-key` `alarm_fallback_title` / `alarm_fallback_body` from `iosApp/iosApp/Localizable.xcstrings`
  (en/de/fr/it, outside `checkTranslations`, reviewed by hand), which iOS words in the **device**
  language. **Badge:** the extension sets it to the app's notifications still in Notification
  Center (`getDeliveredNotifications`; the app posts none of its own, so all are pollen
  notifications) plus one — "arrived since the app was last opened" — also on the fallback; if the
  count is not known before the timeout, the push's own `badge` stays. `xcrun simctl push` does not launch the extension (it shows the fallback); wording checks
  need a real sandbox push (`iosApp/CHECKLIST.md`). Measured peak memory while wording: 4.0 MB on an
  iPhone 16 Pro (iOS 26.5.2, Debug; 161 MB still available to the extension), about 21–23 MB on the
  Simulator.
- **Build phases:** "Compile Kotlin" first (`embedAndSignAppleFrameworkForXcode`, finds a JDK as
  described under Commands), "Stamp Build Number" last (commit count into the built `Info.plist`) —
  in both targets, so the extension carries the app's build number. All run on every build — Xcode's
  note about it is expected, not a warning. The app target also has "Copy Firebase Config" (copies
  `iosApp/Config/Firebase/$(CONFIGURATION)/GoogleService-Info.plist` into the bundle under that
  name; fails the build if it is missing), "Embed Foundation Extensions", and, after "Stamp Build
  Number", "Upload dSYMs" (Crashlytics' `upload-symbols --build-phase`, in the foreground; Release only,
  skipped with `POLLENINFO_UPLOAD_DSYMS = NO`, with `CI` set or unsigned), and depends on the
  extension. `DEBUG_INFORMATION_FORMAT` is `dwarf-with-dsym` in Release.
- **Swift packages:** `firebase-ios-sdk` (exact version, `FirebaseMessaging`,
  `FirebaseInstallations` and `FirebaseCrashlytics`, app target only), `Package.resolved` committed; updated by hand
  (`.claude/rules/build-and-ci.md`). Push details: `.claude/rules/push-and-crash.md`, "iPhone".
- **App delegate** (`AppDelegate` in `PollenInfoApp.swift`, via `@UIApplicationDelegateAdaptor`):
  `FirebaseApp.configure()` (also starts Crashlytics), the Messaging delegate (`PushBridge.swift`,
  which implements the shared `IosPushBridge` and is passed to `MainViewController`, like
  `CrashBridge.swift` for `IosCrashBridge` and `CredentialBridge.swift` for `IosCredentialBridge`), `registerForRemoteNotifications()`
  at every launch with the APNs token (or the failure) handed to `PushBridge`, and
  `UNUserNotificationCenterDelegate.willPresent` → banner, list, sound. Whenever the scene becomes active
  (`scenePhase`, `PollenInfoApp`), `setBadgeCount(0)`; the notifications stay in Notification
  Center (removing them is out of scope).
- **Host:** `iosApp/iosApp/PollenInfoApp.swift` shows `MainViewController` full screen and ignores the
  safe areas — Compose pads itself for them and for the keyboard. Its background is the launch
  colour, so nothing else shows before Compose draws. Storage on the device: see
  "Persistence on the device".
- **App icon:** the source is the Figma redesign file, page "App Icon", section "iOS" — three
  1024×1024 frames (Default, Dark, Tinted) built from the Android icon's gauge. Change it there, then
  re-export each frame at 1× into `iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/` (`AppIcon.png`,
  `AppIcon-Dark.png`, `AppIcon-Tinted.png`); Default and Dark must be saved **without an alpha
  channel** (App Store rule; `sips -g hasAlpha` says `no`), Tinted keeps its transparency. The target
  setting `ASSETCATALOG_COMPILER_APPICON_NAME = AppIcon` is in the project file.
- **Launch screen:** `UILaunchScreen` → `UIColorName` `LaunchBackground` (asset catalog colour set,
  `#FBFAF3` / `#16211A` = the theme's `surface`, the colour of the startup gate's empty `Surface`).
  Change it together with `surfaceLight` / `surfaceDark` in `:theme`. `Info.plist` is preprocessed:
  no apostrophe in a comment there (the C preprocessor warns about an unterminated character).
- **Privacy manifest:** `iosApp/iosApp/PrivacyInfo.xcprivacy` — no tracking, no tracking domains;
  collected data: Crash Data (not linked, not for tracking, App Functionality); required-reason APIs `UserDefaults` (`CA92.1`, the app's own `AppleLanguages`;
  `1C8F.1`, the App Group) and file timestamps (`C617.1`, DataStore's `stat` on its own files). The
  extension has its own `iosApp/NotificationService/PrivacyInfo.xcprivacy` with the same reasons (it
  links the whole framework, so `stat` is in its binary too). Re-check both when a dependency or a
  platform API is added (`nm -u` on the built `PollenInfo.debug.dylib` and
  `PlugIns/NotificationService.appex/NotificationService.debug.dylib` lists the calls). The Firebase
  packages ship their own manifests in their resource bundles (`Firebase_*.bundle`,
  `GoogleUtilities_*.bundle`), which cover their calls (e.g. `NSURLCreationDateKey`, `C617.1` in
  `GoogleUtilities-Network`) and declare what Messaging and Crashlytics collect — the App Store
  privacy label must include it (`deploy/README.md`, "iPhone: crash reporting").
- Notifications need no `Info.plist` key of their own (only Firebase's two above). The backend address comes from the build configuration
  (`API_BASE_URL` in `iosApp/Config/*.xcconfig` → `Info.plist` → `MainViewController(apiBaseUrl, pushBridge, crashBridge, credentialBridge)`).
- **Saving and filling in passwords:** the login belongs to the website **polleninfo.ch** (not the
  API's name). Three places must agree, checked by `DeployFilesTest`: the entitlement
  `com.apple.developer.associated-domains` = `$(ASSOCIATED_DOMAIN)` (xcconfig:
  `webcredentials:polleninfo.ch`, in Debug with `?mode=developer`, app target only), the host in
  `CredentialBridge.swift`, and `https://polleninfo.ch/.well-known/apple-app-site-association`,
  which the Caddyfile's website block answers with both app ids. The team ID in it is the server
  setting `APPLE_TEAM_ID`, never committed; unset, the file is a 404. `CredentialBridge` (the shared
  `IosCredentialBridge`, wrapped by `IosCredentialStore`) asks iOS to save after a registration,
  log-in or reset: `ASCredentialDataManager` from iOS 26.2 (Swift-only API), before that
  `SecAddSharedWebCredential`. Without a valid association iOS shows nothing, the error is logged by
  domain and code only, and the app goes on. `offer()` stays `null`: iOS offers a saved login above
  the keyboard.
