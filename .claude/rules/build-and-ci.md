---
paths:
  - "**/*.gradle.kts"
  - "gradle/**"
  - "gradle.properties"
  - ".github/**"
  - "androidApp/proguard-rules.pro"
---

# Build, CI and release

- **Swift packages of the iPhone wrapper** (`firebase-ios-sdk`, exact version in
  `iosApp/iosApp.xcodeproj/project.pbxproj`, `Package.resolved` committed under
  `project.xcworkspace/xcshareddata/swiftpm/`) are updated **by hand**: Dependabot does not cover
  them. Raise the version in Xcode (or the project file), run
  `xcodebuild -project iosApp/iosApp.xcodeproj -resolvePackageDependencies`, commit both files, and
  build Debug and Release.
- `gradle-wrapper.jar` is committed (CI validates it); regenerate only with `./gradlew wrapper`.
- CI: every pull request into `develop`/`main` and every push to `develop`/`main` runs the gates of the
  components it changed, decided by `.github/scripts/changed-components.sh` (the one path →
  component mapping; docs-only changes run nothing, shared build files run everything; **change
  it together with its table-driven self-test `changed-components-test.sh`**, which every
  workflow's `changes` job runs first — bash 3.2, run it locally). Server gate:
  `.github/workflows/server.yml` (`Test, build and scan`: server tests, image, Trivy; publishes on
  `main`). **Trivy runs with `cache: false`**: its ~1 GiB-per-day database entries filled the
  repository's 10 GB Actions cache and evicted Gradle's, so every Gradle run started cold and
  failed whenever a package repository hiccuped; keep large caches out of the Actions cache. Android gate: `.github/workflows/android.yml` (`android-tests`: app tests,
  `checkTranslations`, `:androidApp:lintRelease`, debug and unsigned release build, the two
  debug-only merged-manifest `grep`s of
  `composeApp/CLAUDE.md` and `.claude/rules/push-and-crash.md`). iOS gate: `.github/workflows/ios.yml`
  (`ios-tests`, when `iosApp/`, shared app code or shared build files change: `macos-26` with
  Xcode 26.6 pinned via `xcode-select`, `:composeApp:iosSimulatorArm64Test`, unsigned Debug and
  Release Simulator `xcodebuild`s; raise runner and Xcode together, see `deploy/README.md`). Web
  gate: `.github/workflows/web.yml` (`web-check`: `./gradlew :web:check`, when `web/`, `theme/` —
  the site's fonts are `:theme`'s — or shared build files change; publishes nothing, the site goes
  live with `deploy/deploy.sh`). Store gate: `.github/workflows/store.yml` (`store-check`:
  `./gradlew :store:check`, when `store/` or shared build files change; publishes nothing, the texts
  are pasted into the consoles by hand). Required checks: `Test, build and scan`, `android-tests`,
  `ios-tests`, `web-check`, `store-check`. Android release: job `Android release` on a push to `main` that changed the
  app (environment `android-release`, the only job with `contents: write`): signed APK and bundle,
  mapping uploaded, GitHub prerelease `android-v<versionName>-<versionCode>`. Store uploads are manual
  (`deploy/README.md`, "Publishing to Google Play", "Publishing to the App Store", "Cutting a
  release"). Shared setup in
  `.github/actions/setup-jvm`; every action pinned by commit SHA. Rules in `deploy/README.md`.
  **Gradle cache:** one entry per gate (`setup-jvm`'s `cache-name`), restored by `setup-jvm` and
  saved by `.github/actions/save-gradle-cache` after the gate's last Gradle command — only on a
  push to `develop`, the default branch, whose entries every pull request and `main` can read;
  that is why every workflow also runs on a push to `develop`. A new job that runs Gradle gets its
  own `cache-name` and the save step; never let pull request runs save (their entries help no one
  else and evict `develop`'s), and keep `setup-gradle` at `cache-provider: external`.
- **Release signing and version:** the release build is signed only when all four environment
  variables `ANDROID_KEYSTORE_FILE`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`,
  `ANDROID_KEY_PASSWORD` are set (no Gradle property, no `keystore.properties`); otherwise unsigned.
  `versionCode` = `git rev-list --count HEAD` (`providers.exec`, fallback 1; shallow checkouts get
  1); `versionName` is a literal raised by hand. iOS mirrors both: `MARKETING_VERSION` in
  `iosApp/Config/Base.xcconfig` (keep it equal to `appVersionName`) and the build phase "Stamp Build
  Number", which writes the same commit count (fallback 1) into the built `Info.plist` on every
  build. Debug builds are named "PollenInfo (debug)" on both (Android's
  `androidApp/src/debug/res/values/strings.xml`). Never commit a keystore, password or alias.
