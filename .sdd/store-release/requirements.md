# Store release: Google Play, App Store and polleninfo.ch

## Problem Statement

PollenInfo works on Android and iPhone, but nobody outside the maintainer's own phones can install
it. Publishing on Google Play and the App Store needs much more than a signed build: a public
privacy policy, honest answers to both stores' data-collection questions, a page for deleting an
account without the app, store texts and graphics in the app's four languages, credentials for the
stores' reviewers, and — for a personal Google Play account — a closed test with at least twelve
testers over fourteen days before the app may go public.

Today none of this exists. There is no website: the domain only answers for the API. The app does
not link to any privacy policy, although it asks for consent to store health information (the
diary). It is December, so every real station reads "None", and store screenshots of the live app
would show an empty meadow. The steps in the two consoles are not written down anywhere, so they
would have to be worked out again for every update.

## Solution

PollenInfo gets everything a first public release on both stores needs, in English, German, French
and Italian, with English as the default:

- **A website at polleninfo.ch**, served by the existing backend's front door: a short landing page
  that explains the app and leads to Google Play and the App Store (showing "Coming soon" until
  each store listing is live), the privacy policy, a page explaining how to delete an account, and a
  support page. It sets no cookies, loads nothing from other sites and counts no visitors. It is
  the first part of a later web version of the app.
- **A privacy policy** written from what the app and the backend actually do, following Swiss data
  protection law, dated and versioned, in all four languages.
- **Links to the privacy policy inside the app**: in Settings, and next to the consent when someone
  creates an account.
- **Store texts** for both stores in all four languages (name, subtitle, short and full description,
  keywords, promotional text, release notes), checked against each store's length limits before
  they are pasted into the consoles.
- **The stores' questionnaires, already answered**: what data is collected and why, the content
  rating, the target audience (16 and over), the Play health-app declaration, and notes for the
  stores' reviewers — written down so every later update can repeat them unchanged.
- **Store graphics**: five designed screenshots per language and store — each a short caption over a
  real screen of the app (Home, All stations, Diary, Alarms, alarm editor) — plus the Google Play
  icon and feature graphic. The screens are captured against a local backend that shows a staged
  spring day and a year of diary history, so they can be taken again in any season after any
  design change.
- **A step-by-step guide for publishing** on both stores: Google Play's closed test with external
  testers, the application for production access, and the App Store's TestFlight and review, all
  done by hand this time.

The app is offered in Switzerland only. The Google Play closed test is also open in North
Macedonia, where the hired testers are.

## User Stories

### People looking for the app

1. As a hay-fever sufferer in Switzerland, I want to find PollenInfo on Google Play by searching
   for "Pollen Schweiz", so that I can install it without knowing its name.
2. As a hay-fever sufferer in Switzerland, I want to find PollenInfo on the App Store by searching
   for pollen-related words in my language, so that I can install it without knowing its name.
3. As a French-speaking user, I want the store listing in French, so that I understand what the app
   does before installing it.
4. As an Italian-speaking user, I want the store listing in Italian, so that I understand what the
   app does before installing it.
5. As a German-speaking user, I want the store listing in German, so that I understand what the app
   does before installing it.
6. As a user whose phone is set to another language, I want an English store listing, so that I can
   still understand the app.
7. As a prospective user, I want screenshots that show the app in use with real pollen levels, so
   that I can judge whether it helps me.
8. As a prospective user, I want each screenshot to carry a short caption in my language, so that I
   understand what each screen is for at a glance.
9. As a prospective user, I want the store listing to say clearly that the data comes from
   MeteoSwiss and that PollenInfo is independent of it, so that I know where the numbers come from.
10. As a prospective user, I want the listing to say that PollenInfo gives no medical advice, so
    that I do not mistake it for a medical product.
11. As a prospective user, I want to see in the store's privacy section what the app collects, so
    that I can decide whether I trust it before installing.
12. As a prospective user, I want to see that the app does no tracking and shows no ads, so that I
    install it with confidence.

### Visitors of polleninfo.ch

13. As a visitor of polleninfo.ch, I want a short explanation of what PollenInfo does, so that I
    understand the app in a few seconds.
14. As a visitor, I want buttons that lead to Google Play and the App Store, so that I can install
    the app from the website.
15. As a visitor before the launch, I want to see that the app is coming soon instead of a broken
    store link, so that the website does not look abandoned.
16. As a visitor, I want the website in my browser's language when it is English, German, French or
    Italian, so that I can read it without choosing a language first.
17. As a visitor, I want to switch the website's language on every page, so that I can read it in
    another language.
18. As a visitor, I want polleninfo.ch to work with and without "www", so that either address leads
    to the website.
19. As a visitor, I want the website to set no cookies, load nothing from other companies and count
    no visitors, so that looking at it costs me no privacy.
20. As a visitor, I want the website to look like the app (its colours, fonts, light and dark), so
    that I recognise it.
21. As a visitor using a screen reader, I want every page to have a proper title, language and
    headings, so that I can navigate it.
22. As a visitor on a phone, I want the website to read well on a small screen, so that I do not
    have to zoom.

### Privacy

23. As a user, I want to read a privacy policy that says what PollenInfo stores about me, where,
    for how long and why, so that I can give informed consent.
24. As a user, I want the privacy policy in my language, so that I understand it.
25. As a user, I want the privacy policy to name every company that processes my data on
    PollenInfo's behalf and in which country, so that I know who sees what.
26. As a user, I want the privacy policy to say that my location never leaves my phone, so that I am
    not afraid to use "Use my location".
27. As a user, I want the privacy policy to explain the crash reports and how to switch them off, so
    that I can decide about them.
28. As a user, I want the privacy policy to explain how I can see, correct and delete my data and
    where I can complain, so that I can exercise my rights.
29. As a user, I want to see when the privacy policy last changed and which version I am reading, so
    that I notice changes.
30. As a user, I want to open the privacy policy from the app's Settings, so that I find it when I
    am looking for it.
31. As a person creating an account, I want a link to the privacy policy next to the consent for
    storing my diary answers, so that I know what I agree to.
32. As a user who no longer has the app, I want a web page that explains how to have my account
    deleted, so that I can remove my data without reinstalling.
33. As a user, I want the privacy and deletion pages to open in the app's language when I open them
    from the app, so that I can read them right away.

### Support

34. As a user with a problem, I want a support page with a contact address, so that I can reach the
    developer.
35. As a user, I want the same contact address in the app, on the website and in the stores, so that
    I am not confused about whom to write to.

### The maintainer

36. As the maintainer, I want the website versioned in the repository and checked automatically, so
    that a broken link, a missing translation or a stray external resource never goes live.
37. As the maintainer, I want the website deployed with the same command as the backend, so that I
    have nothing new to learn or forget.
38. As the maintainer, I want the store texts versioned in the repository and checked against each
    store's length limits, so that the consoles never reject a pasted text.
39. As the maintainer, I want the answers to both stores' data-collection questions written down, so
    that every update declares the same and I never re-derive them.
40. As the maintainer, I want the answers to the content rating, target audience and health-app
    questions written down, so that I can repeat them.
41. As the maintainer, I want notes for the stores' reviewers ready to paste, so that a review does
    not fail because a reviewer saw "None" everywhere in winter or could not log in.
42. As the maintainer, I want a local backend that shows a staged spring day and a year of history,
    so that I can capture store screenshots in any season.
43. As the maintainer, I want that staged data to be impossible to switch on in production, so that
    no real user ever sees invented pollen levels.
44. As the maintainer, I want a demo account with a year of diary answers on my local backend, so
    that the Diary screenshot shows a meaningful chart.
45. As the maintainer, I want a written procedure for capturing the screenshots on Android and
    iPhone in all four languages, so that I can redo them after any design change.
46. As the maintainer, I want the store graphics designed in the project's Figma file and exported
    into the repository, so that they are versioned and easy to update.
47. As the maintainer, I want the store graphics checked for the stores' required sizes, so that an
    upload is never rejected.
48. As the maintainer, I want a step-by-step guide for Google Play (signing, closed test, testers,
    production access, production), so that I do not miss a step.
49. As the maintainer, I want a step-by-step guide for the App Store (app record, TestFlight,
    privacy label, review, release), so that I do not miss a step.
50. As the maintainer, I want the release procedure to include the store uploads, so that a release
    of the code and a release in the stores stay in step.
51. As the maintainer, I want a feedback log template for the closed test, so that I can answer
    Google's production-access questions with real findings.
52. As the maintainer, I want the store badges on the website to switch from "Coming soon" to a real
    link with a small, checked edit, so that launching does not need a redesign.
53. As the maintainer, I want the DNS records for polleninfo.ch documented next to the API's, so
    that I can set them up and repair them.

### Testers and reviewers

54. As a closed-test participant in North Macedonia, I want to install the app from Google Play's
    test track, so that I can test it although the app is offered in Switzerland only.
55. As a store reviewer, I want working login details and short notes, so that I can check the
    Diary and understand why winter readings are "None".
56. As a store reviewer, I want to find the privacy policy inside the app, so that the app meets the
    store's rules.
57. As a store reviewer, I want to see that accounts can be deleted inside the app and through a web
    page, so that the app meets the store's rules.

## User Acceptance Tests

### Website

1. Given a browser whose preferred language is German, when the visitor opens `https://polleninfo.ch`,
   then the German landing page is shown.
2. Given a browser whose preferred language is French, Italian or English, when the visitor opens
   `https://polleninfo.ch`, then the landing page in that language is shown.
3. Given a browser whose preferred language is Spanish, when the visitor opens `https://polleninfo.ch`,
   then the English landing page is shown.
4. Given any page of the website, when the visitor chooses another language in its language switch,
   then the same page opens in that language.
5. Given the address `https://www.polleninfo.ch` or `http://polleninfo.ch`, when the visitor opens
   it, then the browser ends up on `https://polleninfo.ch` without a certificate warning.
6. Given the landing page before launch, when the visitor looks at the store buttons, then both show
   "Coming soon" and neither is a link.
7. Given a store listing that is live and its badge switched on, when the visitor taps that store
   button, then the app's page in that store opens.
8. Given any page of the website, when it is loaded with the browser's developer tools open, then no
   cookie is set and no request goes to another host.
9. Given a phone in dark mode, when the visitor opens the website, then it shows the app's dark
   palette.
10. Given a phone-sized screen, when the visitor reads any page, then the text fits the width without
    zooming or horizontal scrolling.
11. Given the website in each of the four languages, when the visitor opens the privacy, deletion
    and support pages from the landing page, then each opens in the same language.
12. Given the API, when the app or `https://api.polleninfo.ch/health` is used after the website went
    live, then the API answers exactly as before.

### Privacy policy

13. Given the privacy policy in any language, when the reader reads it, then it names the developer
    and contact address, every kind of data from the data-collection declaration, its purpose, its
    retention, every processor with its country, the transfer to the USA for Firebase, the explicit
    consent for diary answers, the user's rights, the supervisory authority, that location stays on
    the phone, that the app is not meant for children under 16, and that the website sets no cookies.
14. Given the four privacy policy pages, when they are compared, then all carry the same version
    and effective date.

### App

15. Given the app set to French, when the user taps "Privacy policy" in Settings, then the French
    privacy policy opens in the browser.
16. Given the app set to "System default" on a phone in Spanish, when the user taps "Privacy policy"
    in Settings, then the English privacy policy opens.
17. Given a phone on which crash reports are not available, when the user opens Settings, then the
    "Privacy policy" row is still shown.
18. Given the account registration form, when the user taps the privacy policy link on the consent
    card, then the privacy policy opens in the app's language and the consent checkbox does not
    change.
19. Given a screen reader, when the user moves to the new row and link, then each is announced as a
    link with a meaningful label.
20. Given an iPhone build uploaded to App Store Connect, when the build is processed, then App Store
    Connect does not ask the export-compliance question.

### Store texts and graphics

21. Given the store texts in the repository, when the maintainer pastes them into the Play Console
    and App Store Connect for all four languages, then no field is rejected for its length.
22. Given the store graphics in the repository, when the maintainer uploads them, then both
    consoles accept every image (five screenshots per language and store, the Play icon and the
    feature graphic).
23. Given a screenshot of any language, when it is looked at, then its caption and the app's screen
    are both in that language and the screen shows realistic spring pollen levels.

### Demo backend

24. Given the local backend started with the demo switch on, when the app shows Home and All
    stations, then the stations show a spring day with high birch and grass levels and a current
    reading time.
25. Given the local backend with the demo switch on and the demo data seeded, when the maintainer
    logs in with the demo account and opens the Diary, then a year of answers is drawn against the
    pollen levels.
26. Given the production configuration, when the demo switch is set, then the backend refuses to
    start and says why.

### Publishing

27. Given the publishing guide, when the maintainer follows it, then a signed build reaches Google
    Play's closed test, testers in Switzerland and North Macedonia can install it, and the app is
    later released to production in Switzerland only.
28. Given the publishing guide, when the maintainer follows it, then an iPhone build reaches
    TestFlight and is submitted for review with the privacy label, age rating, review account and
    reviewer notes, and is offered in Switzerland only.
29. Given the review account and the reviewer notes, when a reviewer follows them, then they can
    log in and see the Diary.

## Definition of Done

- All user acceptance tests that can be run before launch pass; the store-side ones (27–29) are
  documented and their repository parts are ready.
- `https://polleninfo.ch` is live in production with all pages in English, German, French and
  Italian, and the API still answers as before.
- The privacy policy is published in all four languages with one version and effective date.
- The app links to the privacy policy from Settings and from the registration consent, on Android
  and on iPhone, in all four languages, designed in Figma first in light and dark.
- Store texts, data-collection answers, content-rating and target-audience answers, the health-app
  declaration, reviewer notes and a closed-test feedback log template are in the repository.
- Store graphics for both stores and all four languages are designed in Figma, exported into the
  repository and pass the size checks.
- The demo backend and demo data produce the five screenshot screens, and production cannot switch
  the demo on.
- The guides for DNS, deploying the website, capturing screenshots and publishing on both stores
  are written, and the release procedure includes the store uploads.
- The website's and store texts' automated checks run in continuous integration for every pull
  request that touches them.
- All existing quality gates pass (app tests, server tests, iOS compile, translations, lint, Xcode
  builds); no new compiler warning and no new build deprecation.
- The project's instruction files and the README describe the two new modules and the new rules.

## Out of Scope

- Automatic uploads to Google Play and App Store Connect, and signing iPhone builds in continuous
  integration (the next feature).
- The web version of the app; the website module only prepares its place.
- Offering the app outside Switzerland (the closed test's North Macedonia access excepted).
- A legal review of the privacy policy.
- Paid features, in-app purchases, ads.
- iPad and other device classes (the iPhone app stays iPhone-only).
- An email address on the polleninfo.ch domain; the existing contact address is used everywhere.
- A postal address in the Impressum or the privacy policy.
- The clicks in the consoles, the DNS records, recruiting the testers, creating the review account
  and the submissions themselves — they are the maintainer's, guided by the written procedures.
- Push notifications in screenshots (the alarm editor is shown instead).
- Promotional videos, App Store in-app events, custom product pages.

## Further Notes

- **Personal Google Play account:** production access requires a closed test with at least 12
  testers opted in for 14 consecutive days. The maintainer hires 15 testers through Fiverr; a few
  real testers and a feedback log strengthen the production-access questionnaire, where Google asks
  how testers were recruited and what changed. The website and privacy policy are on the critical
  path, because the closed test already needs the privacy policy address.
- **Store names:** Google Play "PollenInfo – Swiss Pollen" / "– Pollen Schweiz" / "– Pollen
  Suisse" / "– Pollini Svizzera"; App Store "PollenInfo" with a localized subtitle. The name on the
  phone stays "PollenInfo".
- **Categories:** Google Play *Weather*; App Store *Weather* (primary) and *Health & Fitness*
  (secondary).
- **Audience and rating:** target audience 16 and over, not designed for children; content rating
  answered honestly (expected: Everyone / PEGI 3 on Play, 4+ on the App Store).
- **Data-collection declaration (agreed):**

  | Data | Google Play | App Store |
  | --- | --- | --- |
  | Email address (account) | Personal info → Email address; optional; not shared; Account management | Contact Info → Email Address; linked; App Functionality |
  | Diary answers | Health and fitness → Health info; optional; not shared; App functionality | Health & Fitness → Health; linked; App Functionality |
  | Alarm settings | App activity → Other user-generated content; optional; not shared; App functionality | User Content → Other User Content; not linked; App Functionality |
  | Device token, push address / Firebase Installation ID | Device or other IDs; optional (alarms only); not shared; App functionality | Identifiers → Device ID; not linked; App Functionality |
  | Crash reports | App info and performance → Crash logs, Diagnostics; optional; not shared; Analytics | Diagnostics → Crash Data, Other Diagnostic Data; not linked; App Functionality |
  | Location | not collected (stays on the phone) | not collected |

  Nothing is used for tracking or advertising; data is encrypted in transit; users can delete
  their data in the app and request it through the website.
- **Processors named in the privacy policy:** Infomaniak (server and database, Switzerland), Google
  Firebase (push delivery and crash reports, USA, Swiss-US Data Privacy Framework), Brevo (password
  reset emails, France), Apple (push delivery to iPhones). MeteoSwiss, Hostpoint (DNS only) and
  GitHub receive no user data.
- **Review account:** `app.dev.t3s+review@gmail.com`, registered through the real app in
  production; its password lives only in the maintainer's password manager and the two consoles,
  never in the repository. The maintainer answers the diary on a few days before the first
  submission.
- **Contact:** `app.dev.t3s@gmail.com` everywhere; no postal address.
- **Swiss law:** the privacy policy follows the revised Swiss Federal Act on Data Protection; the
  GDPR does not apply because the app is offered in Switzerland only.
- The maintainer reads the privacy policy closely; the assistant is not a lawyer.

---

## Technical Annex
> Written against codebase as of: 2026-12-11

### Architectural Decisions

#### New module `:web` — the website, its content and its checks

- `settings.gradle.kts` gains `include(":web")`. `web/build.gradle.kts` applies `kotlinJvm`
  (`jvmToolchain(21)`, `allWarningsAsErrors`), like `:server`. No main code: the module is content
  plus tests. Later it becomes the browser host of a Compose Multiplatform `wasmJs` target of
  `:composeApp` (as `:androidApp` and `iosApp` are hosts today); nothing of that now.
- Content in `web/src/site/` (served as is, no build step):

  ```
  web/src/site/
  ├── index.html              fallback for a client without Accept-Language handling: links to /en/
  ├── 404.html                English, links to the four landing pages
  ├── css/site.css            Meadow palette, light + dark via prefers-color-scheme
  ├── fonts/                  Fraunces SemiBold, Plus Jakarta Sans Regular/Medium/SemiBold/Bold
  │                           (copies of :theme's composeResources/font/*.ttf) + OFL licence text
  ├── img/                    app icon, store badges per language (official artwork, local copies)
  └── {en,de,fr,it}/
      ├── index.html          landing: what PollenInfo does, MeteoSwiss attribution, store badges
      ├── privacy/index.html  privacy policy, version + effective date
      ├── delete-account/index.html
      └── support/index.html
  ```

- Pages are hand-written HTML + CSS: **no `<script>`**, no external fonts, images or styles, no
  cookies, no analytics. Every page: `<html lang>`, `<title>`, `<meta name="description">`, a
  viewport meta, `<link rel="alternate" hreflang>` for the four languages plus `x-default` → `en`, a
  language switch linking the same page in the other languages, footer with Impressum (name,
  contact address) and links to privacy and support.
- **Store badges:** each landing page holds one badge per store in exactly one of two states: a
  non-link element marked "Coming soon" (`data-store="play" data-state="soon"`), or a link
  `data-state="live"` to the official URL — Play
  `https://play.google.com/store/apps/details?id=ch.stenzel.tim.polleninfo`, App Store
  `https://apps.apple.com/ch/app/id<digits>`. All four languages must be in the same state per
  store (checked).
- **Privacy policy** structure (all languages, same version and effective date in a
  `data-version` / `data-effective` attribute on one element): controller and contact; overview (no
  tracking, no ads, location stays on the phone); what is processed per function (readings — no
  personal data; alarms — device token hash, push address, alarm settings; account — email, Argon2id
  password hash, sessions; diary — health data with explicit consent; password reset — email, code
  hash, send log; crash reports — stack trace, device model, OS and app version, Firebase
  Installation ID; opt-out in Settings); retention (sessions 90 days after last use, reset codes 15
  minutes, inactive devices and the notification log pruned daily per the server's rules, account
  and diary until deleted — immediately and completely, crash reports per Firebase's retention);
  processors and countries (Infomaniak CH, Google Firebase USA with Swiss-US DPF, Brevo FR,
  Apple); rights and the FDPIC; children; website (no cookies, no access log); changes. The exact
  retention values are taken from `server/CLAUDE.md` and the code when writing, not from memory.
- **Delete-account page:** in-app path (Settings → Delete account) and the email path (contact
  address, from the account's email address), what is deleted (account, sessions, diary) and that
  alarms belong to the install and go with uninstalling / deleting the alarms.

#### Serving the website (deploy)

- `deploy/caddy/Caddyfile` gets a second site block for `polleninfo.ch` (env `WEB_SITE_ADDRESS`,
  default `polleninfo.ch`; `compose.local.yaml` sets a local name) with `root * /srv/site`,
  `file_server`, the same security headers as the API block plus a `Content-Security-Policy`
  (`default-src 'self'; img-src 'self'; style-src 'self'; font-src 'self'; script-src 'none';
  object-src 'none'; base-uri 'none'; form-action 'none'; frame-ancestors 'none'`), `-Server`/`-Via`,
  `handle_errors` → `/404.html`, and for exactly `/`: matchers on `Accept-Language` (first listed
  language prefix `de`/`fr`/`it`/`en`) → `redir /<lang>/ 302`, else `/en/`, with
  `Vary: Accept-Language`. `www.polleninfo.ch` → permanent redirect to `https://polleninfo.ch{uri}`;
  plain HTTP of both names → HTTPS (written out, as for the API). The API block is unchanged.
- `deploy/compose.yaml`: caddy mounts `./site:/srv/site:ro` and gets `WEB_SITE_ADDRESS`. Still only
  Caddy publishes ports.
- `deploy/deploy.sh`: also packs `../web/src/site` as `site/` into `/opt/polleninfo/deploy/site`
  (the uncommitted-changes check covers it), replacing the remote folder's content so deleted pages
  disappear; after the API health check it checks `https://polleninfo.ch/en/` answers 200
  (`POLLENINFO_WEB_URL` overrides). Website-only changes go live with
  `deploy/deploy.sh <currently deployed sha>`. A changed Caddyfile still needs the documented
  `docker compose restart caddy`.
- DNS at Hostpoint: `A`/`AAAA` for `polleninfo.ch` and `www.polleninfo.ch` → the VPS, added to the
  table in `deploy/README.md`, "DNS at Hostpoint" (they override the wildcard for those names). The
  Brevo records on the apex stay.

#### New module `:store` — store texts, graphics and their checks

- `settings.gradle.kts` gains `include(":store")`; `kotlinJvm`, `jvmToolchain(21)`,
  `allWarningsAsErrors`, no main code.
- Content:

  ```
  store/
  ├── README.md                   what each file is, where it goes in which console, capture procedure
  ├── listing/{en-US,de-DE,fr-FR,it-IT}/
  │   ├── play/title.txt                ≤ 30
  │   ├── play/short-description.txt    ≤ 80
  │   ├── play/full-description.txt     ≤ 4000
  │   ├── apple/name.txt                ≤ 30
  │   ├── apple/subtitle.txt            ≤ 30
  │   ├── apple/keywords.txt            ≤ 100 bytes, comma-separated, no space after commas
  │   ├── apple/promotional-text.txt    ≤ 170
  │   ├── apple/description.txt         ≤ 4000
  │   └── release-notes.txt             ≤ 500 (Play's limit, the stricter of the two)
  ├── forms/                      data-safety.md, app-privacy.md, content-rating.md,
  │                               target-audience.md, health-declaration.md, app-access.md
  ├── review/reviewer-notes.md    per store, no password
  ├── testing/feedback-log.md     closed-test log template
  └── graphics/
      ├── play/icon-512.png                    512×512
      ├── play/feature-graphic.png             1024×500, no alpha
      ├── play/{lang}/01-home.png … 05-alarm-editor.png      1080×1920
      └── apple/{lang}/01-home.png … 05-alarm-editor.png     1320×2868, no alpha
  ```

- Limits are counted in Unicode code points (bytes for Apple keywords), trailing newline ignored.
  The full description and the listing mention the MeteoSwiss source with the prescribed
  attribution wording of each language (as `settings_data_source_attribution` in the app) and that
  the app gives no medical advice.
- Graphics source: the Figma redesign file, a new page "Store" (feature graphic, Play icon export
  of the "App Icon" page, one frame per screenshot × language × store: caption in Fraunces over the
  Meadow background, the captured screen in a simple device outline). Exported at 1× into
  `store/graphics/`.

#### Demo fixture in `:server` (development only)

- `DemoPollenService(clock: Clock) : PollenService` in `pollen/upstream/` (or `pollen/demo/`):
  generates CSV bytes in MeteoSwiss's format (ISO-8859-1, `;`, the parser's expected header) —
  `hourlyNow`: today's Swiss date up to the current hour, a spring profile per station (birch and
  grasses High/Very high at most stations, some Moderate/Low, varied by station, deterministic);
  `dailyRecent`: 1 January to yesterday; `dailyHistorical`: earlier years, ending 31 December of
  last year — seasonal curves per species (hazel/alder early, birch/ash/oak/beech spring, grasses
  May–July), deterministic from date and station. Values chosen against `PollenThresholds` so the
  intended severities result.
- `ServerConfig`: new variable `POLLENINFO_DEMO` (`true`/unset), field `demo: Boolean`; in
  `Environment.PRODUCTION` a set value is a reported problem (the server refuses to start, like
  every other config problem). `Application.module` picks `DemoPollenService` instead of
  `meteoSwissPollenService()` when `demo`, and logs a startup warning (as `LoggingEmailSender`
  does). Everything above the seam (cache, history, scheduler) is unchanged.
- Demo data seeding: `deploy/demo/seed-demo.sh` (never copied by `deploy.sh`) — registers
  `demo@polleninfo.invalid` with a documented dev password through `POST /users` on the local
  server (so the Argon2id hash is real), then inserts one `diary_entries` row per day for the past
  365 days (a feeling pattern following the demo pollen curve) via `docker compose -f
  deploy/compose.dev.yaml exec postgres psql` as the owner role; idempotent (`ON CONFLICT DO
  NOTHING`). Only against the dev database.
- Capture procedure (`store/README.md`): debug app against the local demo backend; light mode;
  Android emulator Pixel-class 1080×1920-ratio device with System UI demo mode (clean status bar);
  iPhone 17 Pro Max-class Simulator (6.9″) with `xcrun simctl status_bar override`; app language
  switched in-app for each of the four languages; screens: Home (default station Zürich or Bern),
  All stations map, Diary (demo account, "Year"), Alarms list with three demo alarms, alarm editor.

#### App changes (`:composeApp`, `iosApp`)

- New string resources in `values`, `values-de`, `values-fr`, `values-it`:
  `settings_privacy_policy` (row title), its action/subtitle, `settings_privacy_policy_url`
  (`https://polleninfo.ch/<lang>/privacy/`, per language like `settings_meteoswiss_url`, so Compose
  resources resolve it from the app language, "System default" falling back to `values` = `en`),
  and `account_privacy_policy_link` for the consent card. `checkTranslations` covers them.
- Settings: the Privacy section is **always** shown; the crash-report switch inside it keeps its
  `CrashReporter.isAvailable` condition. New row: icon tile (shield / policy icon), title,
  subtitle, `RowTrailing.OpenLink`, `onClickLabel`, `uriHandler.openSafely(url)`. Update
  `.claude/rules/screens.md` ("Settings") accordingly.
- Account registration: under the consent text on the consent card, a separate `Text` button /
  link (own touch target, ≥ 48 dp) opening the same URL; the card's `toggleable` must not swallow
  it or toggle the checkbox.
- Figma first: "Screens" page frames "Settings" and "Account · Create account" (light and dark) get
  the row and the link before the code.
- `iosApp/iosApp/Info.plist`: `ITSAppUsesNonExemptEncryption` = `false` (HTTPS only, exempt);
  documented in `.claude/rules/ios-wrapper.md`'s key table.

#### CI

- `.github/scripts/changed-components.sh`: new outputs `web=` and `store=`; mapping `web/**`,
  `.github/workflows/web.yml` → web; `store/**`, `.github/workflows/store.yml` → store; root Gradle
  files, `gradle/**`, `.github/actions/**`, `.github/scripts/**` → also web and store.
  `deploy/caddy/**` stays server (the site block is part of the stack). Pinned in
  `changed-components-test.sh`.
- New workflows `web.yml` (`./gradlew :web:check`) and `store.yml` (`./gradlew :store:check`), on
  the same triggers, permissions (`contents: read`), concurrency and composite setup as the others;
  nothing published.
- `.claude/rules/build-and-ci.md` and `deploy/README.md` → "CI" describe both.

#### Documentation

- `web/CLAUDE.md` (module rules: no script, no external hosts, four languages in step, badge
  states, privacy-policy versioning — raise version and date in all four on any content change,
  fonts are copies of `:theme`'s), `store/README.md`.
- Root `CLAUDE.md` (modules list, commands `:web:check`, `:store:check`, "Where the other rules
  live"), `README.md` (modules table, website, architecture diagram: Caddy also serves
  polleninfo.ch).
- `deploy/README.md`: DNS table, "The website" (serving, deploying), replace "Before a public Play
  release" with "Publishing to Google Play" (Play App Signing with the existing keystore as upload
  key, app creation, store listing from `store/`, App content forms from `store/forms/`, closed
  track with countries Switzerland + North Macedonia, tester list, 14-day rule, feedback log,
  production-access application, production for Switzerland only, R8 mapping upload) and add
  "Publishing to the App Store" (app record, App Privacy from `store/forms/app-privacy.md` — keeps
  "iPhone: crash reporting"'s label in step —, age rating, Archive → Distribute from Xcode,
  TestFlight, review information with the review account, availability Switzerland only, release);
  extend "Cutting a release" with the store uploads and the release notes from `store/`.

### Automated Testing Decisions

- Good tests check what a user or a console would see — a page, a link, a length, an image size,
  a parsed reading — never how the checker or the generator is written.
- **`:web` (`web/src/test/kotlin`, `kotlin("test")` + jsoup, new catalog entry):** a test class
  walks `src/site/` and asserts, each as its own backtick-named test with every offending file
  listed in the failure:
  - each language folder has exactly the same set of pages;
  - every internal `href`/`src` resolves to a file in `src/site/` (directory links to its
    `index.html`);
  - no `<script>`, no inline event handlers, no `style` attribute;
  - every absolute URL's host is on an allow-list (the two store hosts, the MeteoSwiss domains, the
    FDPIC's site, the processors' privacy pages) and `mailto:` only to the contact address;
  - every page has `lang` matching its folder, a non-blank `<title>` and description, hreflang
    alternates for all four languages and `x-default`, and a language switch reaching the same
    page;
  - the four privacy pages share one `data-version` and `data-effective`;
  - per store, all four landing pages have the same badge state, and a live badge links exactly to
    the official URL pattern;
  - the fonts in `src/site/fonts` are byte-identical to `:theme`'s.
  Pin boundaries from both sides where a rule has one (an allowed and a refused host; a matching
  and a mismatched version).
- **`:store` (`store/src/test/kotlin`, `kotlin("test")`, `javax.imageio`):** every listing file
  exists for all four locales and is non-blank; each is within its limit — with a test at the
  limit and one over it, using small in-test strings for the boundary and the real files for
  compliance; Apple keywords have no space after a comma and no duplicate; every graphic exists per
  store and language with exactly the required pixel size, and the ones that must not have alpha
  have none.
- **`:server`:** `DemoPollenServiceTest` — bytes from each method parse with the real
  `PollenCsvParser`; the hourly file's last row is today's Swiss date with a current hour under a
  `MutableClock`; classification yields the intended spring severities (birch and grasses High or
  above at the chosen stations); output is deterministic for a fixed clock; the daily files end on
  the right day (yesterday / 31 December of last year). `ServerConfig` tests (extend the existing
  config test) — `POLLENINFO_DEMO=true` is accepted in development and reported as a problem in
  production; unset is off. `DeployFilesTest` extended — caddy mounts the site read-only, the
  website block carries the CSP, only caddy publishes ports (existing), `deploy.sh` packs the site.
  No test contacts MeteoSwiss; none sleeps.
- **`:composeApp`:** no new unit test (a string resource and two links); `checkTranslations` covers
  the new strings, `:androidApp:lintRelease` the Android side; visual evidence (Settings and
  registration, light/dark, emulator and Simulator) through the `verify-acceptance` skill.
- **CI script:** `changed-components-test.sh` gains cases for `web/**`, `store/**`, the two
  workflows and the shared paths.
- **Manual:** Caddy redirects and headers on the local production stack (`compose.local.yaml`),
  then once in production; DNS; console uploads; the screenshot capture; the iOS export-compliance
  question disappearing on the first upload.
- Prior art: `DeployFilesTest` (reading committed files from a test), `CheckTranslationsTask` (a
  repository-content gate listing every problem at once), `SpeciesThresholdsTest` (boundaries from
  both sides), the existing `ServerConfig` tests, `PollenCsvParser` tests with checked-in CSV
  samples.
