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

- **Own iPhone:** both configurations end with `#include? "Local.xcconfig"` (git-ignored;
  `Local.xcconfig.example` documents it): `DEVELOPMENT_TEAM` and, Debug only, an `API_BASE_URL` the
  phone can reach (the Mac's LAN address; `NSAllowsLocalNetworking` covers it). The committed
  `BUNDLE_ID_BASE` (`Base.xcconfig`) is the final `ch.stenzel.tim.polleninfo`, registered to the
  maintainer's paid team; a developer with a free Apple ID ("Personal Team") sets a throwaway
  `BUNDLE_ID_BASE` there instead (a Personal Team install registers its identifier with Apple and
  expires after seven days). Release re-assigns production after the include. Never commit a team, a
  personal identifier or a private address.
- **Configurations:** `Base.xcconfig` (identifier base, `MARKETING_VERSION`, no team), `Debug.xcconfig`
  (`.debug` suffix, "PollenInfo (debug)", local backend, `POLLENINFO_LOCAL_NETWORKING` for the
  `Info.plist` preprocessor), `Release.xcconfig` ("PollenInfo", production). Technical target
  settings stay in the project file.
- **Build phases:** "Compile Kotlin" first (`embedAndSignAppleFrameworkForXcode`, finds a JDK as
  described under Commands), "Stamp Build Number" last (commit count into the built `Info.plist`).
  Both run on every build — Xcode's note about it is expected, not a warning.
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
- **Privacy manifest:** `iosApp/iosApp/PrivacyInfo.xcprivacy` — no tracking, no tracking domains, no
  collected data; required-reason APIs `UserDefaults` (`CA92.1`, the app's own `AppleLanguages`)
  and file timestamps (`C617.1`, DataStore's `stat` on its own files). Re-check it when a dependency
  or a platform API is added (`nm -u` on the built `PollenInfo.debug.dylib` lists the calls).
- Notifications need no key. The backend address comes from the build configuration
  (`API_BASE_URL` in `iosApp/Config/*.xcconfig` → `Info.plist` → `MainViewController(apiBaseUrl)`).
- **Password autofill:** Associated Domains entitlement `webcredentials:api.polleninfo.ch`
  (`?mode=developer` while testing) and `https://api.polleninfo.ch/.well-known/apple-app-site-association`
  serving `{"webcredentials":{"apps":["<TEAM_ID>.<bundle id>"]}}` as `application/json` — a Caddy
  route in `deploy/caddy/Caddyfile`. `CredentialStore` is a no-op on iOS (`NoCredentialStore`).
