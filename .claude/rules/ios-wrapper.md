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

- **Own iPhone (free Apple ID, "Personal Team"):** both configurations end with `#include?
  "Local.xcconfig"` (git-ignored; `Local.xcconfig.example` documents it): `DEVELOPMENT_TEAM`, a
  throwaway `BUNDLE_ID_BASE` (a Personal Team install registers the identifier with Apple — **never**
  the final `ch.stenzel.tim.polleninfo`; until the paid Apple Developer account is ready, the
  committed `BUNDLE_ID_BASE` in `Base.xcconfig` is the placeholder `ch.stenzel.tim.testproject`,
  with a TODO to switch) and, Debug only, an `API_BASE_URL` the phone can reach (the
  Mac's LAN address; `NSAllowsLocalNetworking` covers it). Release re-assigns production after the
  include. Never commit a team, a personal identifier or a private address. A Personal Team install
  expires after seven days — reinstall from Xcode.
- Notifications need no key. The backend address comes from the build configuration
  (`API_BASE_URL` in `iosApp/Config/*.xcconfig` → `Info.plist` → `MainViewController(apiBaseUrl)`).
- **Password autofill:** Associated Domains entitlement `webcredentials:api.polleninfo.ch`
  (`?mode=developer` while testing) and `https://api.polleninfo.ch/.well-known/apple-app-site-association`
  serving `{"webcredentials":{"apps":["<TEAM_ID>.<bundle id>"]}}` as `application/json` — a Caddy
  route in `deploy/caddy/Caddyfile`. `CredentialStore` is a no-op on iOS (`NoCredentialStore`).
