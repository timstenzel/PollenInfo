# The consoles' other short declarations

The remaining questions of Play Console's *App content* page and App Store Connect's *App
Information*, answered once here so every update repeats them.

## Google Play: App content

| Item | Answer |
| --- | --- |
| Privacy policy | `https://polleninfo.ch/en/privacy/` |
| Ads — Does your app contain ads? | **No** |
| Advertising ID — Does your app use advertising ID? | **No** (no `AD_ID` permission in the release manifest, no ads or analytics SDK) |
| Government apps | **No** (independent of MeteoSwiss and every authority) |
| Financial features | **My app doesn't provide any financial features** |
| News apps | **No** |
| Data safety | `data-safety.md` |
| Content rating | `content-rating.md` |
| Target audience and content | `target-audience.md` |
| Health apps | `health-declaration.md` |
| App access | `app-access.md` |
| App category (*Store settings*) | **Weather**; tags as offered, closest to pollen, allergy and weather |
| Store listing contact details | Email `app.dev.t3s@gmail.com`; website `https://polleninfo.ch`; no phone |

## App Store: App Information

| Item | Answer |
| --- | --- |
| Primary category | **Weather** |
| Secondary category | **Health & Fitness** |
| Content rights — Does your app contain, show, or access third-party content? | **Yes**, and the rights to use it: MeteoSwiss's open pollen data, used under MeteoSwiss's terms of use with the attribution "Source: MeteoSwiss" in the app, the listing and the website |
| Age rating | `content-rating.md` |
| App Privacy | `app-privacy.md` |
| Export compliance | Not asked: `ITSAppUsesNonExemptEncryption` is `false` in `iosApp/iosApp/Info.plist` (HTTPS only) |
| Support URL | `https://polleninfo.ch/en/support/` (per localization `…/de/support/`, `…/fr/support/`, `…/it/support/`) |
| Marketing URL | `https://polleninfo.ch/en/` (per localization likewise) |
| Copyright | `2026 Tim Stenzel` |
| Price | Free |
