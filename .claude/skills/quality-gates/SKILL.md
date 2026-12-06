---
name: quality-gates
description: Which local checks to run before committing a task, chosen by what changed (app, server, theme, build, strings). Use before every task commit or when asked to verify a change.
---

# Quality gates

Run what the change touched, in this order; report each command with its result. Prefer these
targeted tasks over `./gradlew check`.

| Changed | Run |
| --- | --- |
| `composeApp/` or `theme/` | `./gradlew :composeApp:testAndroidHostTest` |
| anything under `commonMain` | `./gradlew :composeApp:compileTestKotlinIosSimulatorArm64` (always — iOS breaks silently otherwise); `./gradlew :composeApp:iosSimulatorArm64Test` when shared logic changed |
| `iosApp/` or `iosMain` | `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug -destination 'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO build` (and `Release`), no new warning |
| strings (`composeResources/values*`) | `./gradlew :composeApp:checkTranslations` |
| Android code, resources, manifests (`androidApp/`, `androidMain`, `theme/`) | `./gradlew :androidApp:lintRelease` |
| `server/` or `deploy/` | `./gradlew :server:test` (needs Docker; without it run only the non-database tests, e.g. `--tests '*PollenRoutesTest'`, and say so) |
| Gradle files, catalog | all of the above, and `./gradlew :androidApp:assembleRelease -Ppolleninfo.uploadCrashlyticsMapping=false` |

Then the text checks of `CLAUDE.md` for what changed (the edit hook flags most of them per file,
this is the full sweep):

```sh
# no hard-coded text (allowed hits are listed in composeApp/CLAUDE.md, Localization)
grep -rnE '"[A-Z][a-z]+( [a-z]+)+' composeApp/src/commonMain composeApp/src/androidMain composeApp/src/iosMain --include='*.kt'
# Crashlytics: fatal crashes (and Android's ANRs) only — both must find nothing
grep -rnE 'setCustomKey|setUserId|recordException|Crashlytics.*\.log\(' composeApp/src androidApp/src
grep -rnE 'recordError|record\(error|record\(exceptionModel|setCustomValue|setCustomKeysAndValues|setUserID|sendHandledException|logMessage|log\(' iosApp composeApp/src/iosMain --include='*.swift' --include='*.kt' 
# alarm/ carries no text — must find nothing
grep -rnE '"[^"]*(Pollen in|No current reading|yesterday|No pollen of)' server/src/main/kotlin/ch/stenzel/tim/polleninfo/server/alarm
```

After an Android build that touched manifests, the debug-only checks — each must list **only**
debug manifests:

```sh
grep -l 'usesCleartextTraffic\|ACCESS_LOCAL_NETWORK' androidApp/build/intermediates/merged_manifest/*/process*MainManifest/AndroidManifest.xml
grep -l 'firebase_crashlytics_collection_enabled' androidApp/build/intermediates/merged_manifest/*/process*MainManifest/AndroidManifest.xml
```

Compiler warnings fail the build: fix them, never suppress one without asking the maintainer. A new
colour pairing needs an entry in `PaletteContrastTest`.

The task's **Acceptance criteria** are verified, with evidence, by the `verify-acceptance` skill.
