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
| `NSLocationWhenInUseUsageDescription` | A sentence | **Mandatory** — without it `CLLocationManager` silently never prompts |
| `NSLocationDefaultAccuracyReduced` | `true` | Coarse location only |
| `CFBundleLocalizations` | `en`, `de`, `fr`, `it` | `IosLanguageRepository` |
| `CFBundleDevelopmentRegion` | `en` | English fallback |
| `CFBundleShortVersionString` / `CFBundleVersion` | e.g. `1.0.0` / `1` (whole number) | `IosAppInfo` (version line hidden otherwise) |

- Notifications need no key. The backend address comes from the build configuration
  (`API_BASE_URL` in `iosApp/Config/*.xcconfig` → `Info.plist` → `MainViewController(apiBaseUrl)`).
- **Password autofill:** Associated Domains entitlement `webcredentials:api.polleninfo.ch`
  (`?mode=developer` while testing) and `https://api.polleninfo.ch/.well-known/apple-app-site-association`
  serving `{"webcredentials":{"apps":["<TEAM_ID>.<bundle id>"]}}` as `application/json` — a Caddy
  route in `deploy/caddy/Caddyfile`. `CredentialStore` is a no-op on iOS (`NoCredentialStore`).
