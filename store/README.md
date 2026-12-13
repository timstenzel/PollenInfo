# `:store` — what goes into Google Play and the App Store

Everything the two consoles ask for besides the build: the listing texts in four locales, the
answers to every questionnaire, the notes for the reviewers and the closed test's feedback log.
Nothing here is uploaded automatically — the maintainer pastes it by hand, following
[Publishing to Google Play](../deploy/README.md#publishing-to-google-play),
[Publishing to the App Store](../deploy/README.md#publishing-to-the-app-store) and, for every
update, [Cutting a release](../deploy/README.md#cutting-a-release) in `deploy/README.md`. Keeping it here means every update
declares the same, and `./gradlew :store:check` (CI gate `store-check`,
[`.github/workflows/store.yml`](../.github/workflows/store.yml)) refuses a text the console would
reject.

The module is Kotlin/JVM with **no main code**: only the tests in `src/test/kotlin` that check the
content, and one build task that prepares exported graphics (`flattenGraphics`, see
[Store graphics](#store-graphics)).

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
  "– Pollini Svizzera"; the App Store name is "PollenInfo" in English and Italian, "PollenInfo - Schweiz"
  and "PollenInfo - Suisse" (plain hyphen) in German and French, as saved in App Store Connect
  (the name on the phone stays "PollenInfo").
- Both full descriptions carry the MeteoSwiss attribution in the app's prescribed form ("Source:
  MeteoSwiss", "Quelle: MeteoSchweiz", "Source: MétéoSuisse", "Fonte: MeteoSvizzera"), say that
  PollenInfo is independent of MeteoSwiss and that it gives no medical advice — in the website's
  words, so the three places say the same.
- No password anywhere in the module, and no email address except the contact
  `app.dev.t3s@gmail.com`, the review account's login and the local demo account
  (`demo@polleninfo.invalid`, development only).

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

## Store graphics

`graphics/` — every image both consoles ask for, checked by `GraphicsTest` (rules shown to bite by
`GraphicsRulesTest`): exactly this pixel size, PNG, no alpha channel where marked, within the size
cap.

| File | Console field | Size |
| --- | --- | --- |
| `play/icon-512.png` | Play: *Main store listing* → **App icon** | 512 × 512, ≤ 1 MB |
| `play/feature-graphic.png` | … → **Feature graphic** | 1024 × 500, no alpha |
| `play/<locale>/01-home.png` … `05-alarm-editor.png` | … → **Phone screenshots** (per translation) | 1080 × 1920, ≤ 8 MB |
| `apple/<locale>/01-home.png` … `05-alarm-editor.png` | App Store Connect → the version → *Product Page Information* → **iPhone with Dynamic Island (medium display)** (per localization) | 1206 × 2622, no alpha, ≤ 8 MB |
| `apple/<locale>/header.png` | … → *Product Page Information* → *Header and Search Results* → **Header** (per localization) | 3840 × 1646, no alpha, ≤ 8 MB |
| `apple/<locale>/search-results.png` | … → *Header and Search Results* → **Search Results** (per localization) | 1920 × 1280, no alpha, ≤ 8 MB |

The five screens, in this order: Home, All stations, Diary, Alarms, alarm editor. The App Store
screenshots are the 6.3-inch size: since October 2026 the medium-display slot (iPhone 6.1" and
6.3", 1179 × 2556 or 1206 × 2622) is the one App Store Connect asks for; a 6.9-inch set
(1320 × 2868) is offered only for the large-display slot under *View All Sizes in Media Manager*. The
header (Apple also takes 5244 × 2950) and the search-results image (also 5244 × 2950 or
3840 × 2560) are optional; with a search-results image, search shows it instead of the first
screenshots. The header carries no text, since the store lays the app's name over it. The feature
graphic carries no words besides "PollenInfo", so one serves every language; the App Store has no
icon upload (it takes the build's).

**Source:** the [Figma redesign file](https://www.figma.com/design/naeELzkiFSdMuXsnmZVKnW), page
**Store**:

- `play/feature-graphic` — the app icon and the wordmark in Fraunces on the Meadow background.
- `play/icon-512` — the approved iOS icon ("App Icon" page, section "iOS", *Default*) at half size,
  square (Play rounds the corners itself).
- Two components, `Store shot / Google Play` (1080 × 1920) and `Store shot / App Store`
  (1206 × 2622): the Meadow background, the **Caption** (text property, Fraunces SemiBold, two
  balanced lines) and the capture in a simple device outline (layer `Screen`, image fill).
- A component `Store device` (the same device outline, its `Screen` layer an image fill) and, in
  each `App Store · <locale>` section after the five shots, the frames `apple/<locale>/header`
  (three devices: All stations, Home raised in the middle, Diary) and
  `apple/<locale>/search-results` (the icon and wordmark on the left, Home and All stations on
  the right), each device showing that locale's capture.
- One section per store and locale (`Google Play · en-US`, …, `App Store · it-IT`) with five
  instances, each named by its path (`play/en-US/01-home`, …). Captions are written in English
  first and translated with the app's wording (German "du", French "vous" with U+202F before
  `?` `!` `:` `;`, Italian "Lei").

**After a new capture:** select the instance's `Screen` layer and replace its image fill (Fill →
image → *Choose image*, mode **Fill**) — in the shot and in the `Store device` instances of that
locale's header and search-results frames.

**Export:**

1. On the Store page select `play/feature-graphic`, `play/icon-512`, all 40 screenshot
   instances and the eight `apple/<locale>/header` and `apple/<locale>/search-results` frames;
   each has an export setting PNG at 1×. *Export* writes them into folders by their
   layer names (`play/en-US/01-home.png`, …) — export into `store/graphics/`.
2. `./gradlew :store:flattenGraphics` — Figma writes every PNG with an alpha channel, which the
   App Store images and the feature graphic must not have; the task rewrites those as RGB
   (the pixels stay the same) and changes nothing on a second run.
3. `./gradlew :store:check` — fails on a missing image, a wrong size, a leftover alpha channel or
   a file over its cap.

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

## Capturing the screenshots

The five screens per language and platform are captured from the debug app against a local
backend that shows a staged spring day — in winter every real station reads "None". They are then
placed in the Store frames of the Figma redesign file and exported into `store/graphics/`.

**1. Demo backend and demo account** (development only — production refuses to start with the
switch set):

```sh
docker compose -f deploy/compose.dev.yaml up -d
POLLENINFO_DEMO=true ./gradlew :server:run     # warns "POLLENINFO_DEMO is set" at start
deploy/demo/seed-demo.sh                       # in a second terminal, once the server answers
```

`POLLENINFO_DEMO=true` swaps MeteoSwiss for generated files (`DemoPollenService`): today's
readings are a spring day — birch and grasses High or Very high at most lowland stations (Zürich,
the screenshots' station, High), lower in Davos and La Chaux-de-Fonds — stamped with the current
hour. The history follows seasonal curves counted from today as 18 April, so the month before
today always shows the birch season climbing. `seed-demo.sh` registers
**`demo@polleninfo.invalid`** with the password **`polleninfo-demo`** (development only, never
used in production) and gives it one diary answer per day for the 365 days ending yesterday,
following the same curve. Because the curve moves with today, each run replaces those answers:
**run it on the day of the screenshots**.

**2. Android** — emulator of a Pixel-class phone (1080 × 2400 or similar, 9:16 or taller), debug
build (`./gradlew :androidApp:installDebug`, which talks to `http://10.0.2.2:8080`), **light
mode**, and System UI demo mode for a clean status bar:

```sh
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm $(date +%H%M)
adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false
adb shell am broadcast -a com.android.systemui.demo -e command network -e wifi show -e level 4 -e mobile hide
adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false
adb exec-out screencap -p > home-en.png                     # one per screen and language
adb shell am broadcast -a com.android.systemui.demo -e command exit
```

The clock shows the current time, so it fits Home's "Data from …" (a fixed 9:41 would read before
the reading's hour). Demo mode hides new notification icons but not those already in the status
bar: clear them first (pull down the shade → *Clear all*). On an Android 17 emulator, grant
local-network access after installing (`README.md`, "Run the Android app").

**3. iPhone** — Simulator of a 6.9-inch iPhone (iPhone 17 Pro Max class, 1320 × 2868), Debug
configuration (talks to `http://localhost:8080`), **light mode**, status bar overridden. If your
`iosApp/Config/Local.xcconfig` points Debug at your Mac's network address (for a real iPhone), the
Simulator cannot reach the backend that way — override the address on the build line instead of
editing the file. Build **signed** (Xcode's local signing applies the push entitlement on the
Simulator): an unsigned build (`CODE_SIGNING_ALLOWED=NO`) gets no push address, cannot register the
install, and Alarms shows "could not be loaded".

```sh
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug \
    -destination 'platform=iOS Simulator,name=iPhone 17 Pro Max' -derivedDataPath build/ios-capture \
    -allowProvisioningUpdates 'API_BASE_URL=http:/$()/localhost:8080' build
xcrun simctl install booted build/ios-capture/Build/Products/Debug-iphonesimulator/PollenInfo.app
xcrun simctl status_bar booted override --time "$(date +%H:%M)" --batteryState charged --batteryLevel 100 \
    --cellularMode active --cellularBars 4 --wifiBars 3 --dataNetwork wifi
xcrun simctl ui booted appearance light
xcrun simctl io booted screenshot home-en.png                # one per screen and language
xcrun simctl status_bar booted clear
```

**4. The five screens**, in each of the four languages — switch the language in the app's
Settings (not the phone's), and go through all five before switching:

1. **Home** — default station Zürich: the gauge on **High** (not Very high), the tiles below.
2. **All stations** — the map with its coloured dots (let the list finish filling in).
3. **Diary** — logged in as the demo account, range **Month** (the Year chart is too full),
   station as on Home, only **birch** and **grasses** ticked. The app keeps the ticked types across
   language switches: set them once, then check them before each capture.
4. **Alarms** — three alarms, created once in the app (they belong to the install, not the
   account): a daily report for Zürich Mon–Fri (Sat and Sun unticked), a threshold alert for birch
   and grasses from High at Zürich, and a daily report for Bern sent only from Moderate.
5. **Alarm editor** — the threshold alert opened.

Name each file as in `graphics/` (`01-home.png` … `05-alarm-editor.png`), one folder per platform
and locale; they go into the Figma frames, not into the repository.

Push notifications are not captured; the alarm editor stands in for them.
