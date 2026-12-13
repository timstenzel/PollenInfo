# `:store` — what goes into Google Play and the App Store

Everything the two consoles ask for besides the build: the listing texts in four locales, the
answers to every questionnaire, the notes for the reviewers and the closed test's feedback log.
Nothing here is uploaded automatically — the maintainer pastes it by hand, following the
publishing steps in [`deploy/README.md`](../deploy/README.md). Keeping it here means every update
declares the same, and `./gradlew :store:check` (CI gate `store-check`,
[`.github/workflows/store.yml`](../.github/workflows/store.yml)) refuses a text the console would
reject.

The module is Kotlin/JVM with **no main code**: only the tests in `src/test/kotlin` that check the
content.

## Listing texts

`listing/<locale>/` for `en-US` (the default listing), `de-DE`, `fr-FR` and `it-IT`. Each file holds
exactly the text to paste (UTF-8, one trailing line break, which is not part of the text).

| File | Console field | Limit |
| --- | --- | --- |
| `play/title.txt` | Play Console → *Grow users* → *Store presence* → *Main store listing* → **App name** | 30 characters |
| `play/short-description.txt` | … → **Short description** | 80 characters |
| `play/full-description.txt` | … → **Full description** | 4000 characters |
| `apple/name.txt` | App Store Connect → the app → *App Information* → **Name** (per localization) | 30 characters |
| `apple/subtitle.txt` | … → *App Information* → **Subtitle** | 30 characters |
| `apple/keywords.txt` | … → the version → **Keywords** | 100 bytes |
| `apple/promotional-text.txt` | … → the version → **Promotional Text** | 170 characters |
| `apple/description.txt` | … → the version → **Description** | 4000 characters |
| `release-notes.txt` | Play: the release → **Release notes** (`<de-DE>` … tags per language); App Store: the version → **What's New in This Version** | 500 characters (Play's, the stricter) |

Play's listings for German, French and Italian are added under *Manage translations* → *Add your
own translations*; App Store Connect's under the language menu of *App Information* (German,
French, Italian; English (U.S.) is the primary language).

**Rules** (each checked by `ListingTest`, shown to bite by `ListingRulesTest`):

- Every file exists in every locale and is not blank.
- Lengths are counted in Unicode code points (an emoji counts once), Apple's keywords in UTF-8
  bytes (an umlaut counts twice); a text exactly at its limit passes.
- Apple keywords: one line, comma-separated, **no space after a comma**, no keyword twice. Words
  already in the name or subtitle are indexed anyway — don't repeat them, and never use another
  company's trademark (no "MeteoSwiss").
- The Play title is "PollenInfo – Swiss Pollen" / "– Pollen Schweiz" / "– Pollen Suisse" /
  "– Pollini Svizzera"; the App Store name is "PollenInfo" everywhere (the name on the phone stays
  "PollenInfo").
- Both full descriptions carry the MeteoSwiss attribution in the app's prescribed form ("Source:
  MeteoSwiss", "Quelle: MeteoSchweiz", "Source: MétéoSuisse", "Fonte: MeteoSvizzera"), say that
  PollenInfo is independent of MeteoSwiss and that it gives no medical advice — in the website's
  words, so the three places say the same.
- No password anywhere in the module, and no email address except the contact
  `app.dev.t3s@gmail.com` and the review account's login.

**Wording:** as the app and the website — German "du" and "ss" (never "ß"), French "vous" with a
narrow no-break space (U+202F) before `:` `;` `?` `!` and inside « », Italian "Lei". Quote the app's
labels exactly ("Use my location", "None"). Write English first, then translate. The App Store
description must not name other platforms (no "Android", "Google Play").

## Forms

`forms/` — the questionnaires, each mapping the console's questions to the answer and the
privacy-policy section it rests on. When the app's data changes, the privacy policy
(`web/src/site/<lang>/privacy/`, new version) and these files change in the same pull request.

| File | Console |
| --- | --- |
| [`data-safety.md`](forms/data-safety.md) | Play Console → *Policy* → *App content* → **Data safety** |
| [`app-privacy.md`](forms/app-privacy.md) | App Store Connect → **App Privacy** (privacy policy URL and the label) |
| [`content-rating.md`](forms/content-rating.md) | Play: *App content* → **Content rating** (IARC); App Store: *App Information* → **Age Rating** |
| [`target-audience.md`](forms/target-audience.md) | Play: *App content* → **Target audience and content**; App Store: "Made for Kids" |
| [`health-declaration.md`](forms/health-declaration.md) | Play: *App content* → **Health apps** |
| [`app-access.md`](forms/app-access.md) | Play: *App content* → **App access**; App Store: the version → **App Review Information** (sign-in) |
| [`other-declarations.md`](forms/other-declarations.md) | Play: privacy policy, ads, advertising ID, government, financial features, news, category, contact; App Store: categories, content rights, support and marketing URLs, copyright |

## Review and testing

- [`review/reviewer-notes.md`](review/reviewer-notes.md) — one block per store, pasted into Play's
  *App access* → "Any other instructions" and App Store Connect's *App Review Information* →
  "Notes": winter readings of "None", alarms without an account, a daily report as a test
  notification, the diary's one answer per day, where the privacy policy and account deletion
  are. If Play's field is shorter than the block, keep the paragraphs about "None", alarms and
  the diary.
- [`testing/feedback-log.md`](testing/feedback-log.md) — the template for the closed test's log
  (copy it per test as `testing/feedback-log-<yyyy-mm>.md`), from which the production-access
  questions are answered. Testers appear as "T1", "T2", never by name.

The review account (`forms/app-access.md`) is registered in production through the real app; its
password lives only in the maintainer's password manager and the two consoles.
