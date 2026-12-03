---
paths:
  - "**/*.gradle.kts"
  - "gradle/**"
  - "gradle.properties"
  - ".github/**"
  - "androidApp/proguard-rules.pro"
---

# Build, CI and release

- `gradle-wrapper.jar` is committed (CI validates it); regenerate only with `./gradlew wrapper`.
- CI: every pull request into `develop`/`main` and every push to `main` runs the gates of the
  components it changed, decided by `.github/scripts/changed-components.sh` (the one path →
  component mapping; docs-only changes run nothing, shared build files run everything). Server gate:
  `.github/workflows/server.yml` (`Test, build and scan`: server tests, image, Trivy; publishes on
  `main`). Android gate: `.github/workflows/android.yml` (`android-gate`: app tests,
  `checkTranslations`, `:androidApp:lintRelease`, debug and unsigned release build, the two
  debug-only merged-manifest `grep`s of
  `composeApp/CLAUDE.md` and `.claude/rules/push-and-crash.md`). iOS compile gate: `ios-compile` in the same
  workflow (macOS, `:composeApp:compileTestKotlinIosSimulatorArm64`, when shared app code or shared
  build files change). Android release: job `Android release` on a push to `main` that changed the
  app (environment `android-release`, the only job with `contents: write`): signed APK and bundle,
  mapping uploaded, GitHub prerelease `android-v<versionName>-<versionCode>`. Shared setup in
  `.github/actions/setup-jvm`; every action pinned by commit SHA. Rules in `deploy/README.md`.
- **Release signing and version:** the release build is signed only when all four environment
  variables `ANDROID_KEYSTORE_FILE`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`,
  `ANDROID_KEY_PASSWORD` are set (no Gradle property, no `keystore.properties`); otherwise unsigned.
  `versionCode` = `git rev-list --count HEAD` (`providers.exec`, fallback 1; shallow checkouts get
  1); `versionName` is a literal raised by hand. Never commit a keystore, password or alias.
