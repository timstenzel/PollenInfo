## Task [01-state-based-text-fields]

Move the app's text fields to the state-based API while still on Compose Multiplatform 1.12.2: the
account form's email, password and repeated password and the account deletion's password become
`TextFieldState`s owned by `AccountViewModel` and `DeleteAccountViewModel`. `MeadowTextField` takes a
`TextFieldState`; `PasswordField` builds on `BasicSecureTextField` with the eye switching its
obfuscation. Every account and deletion rule keeps working; fields are read-only while a submit or
deletion runs. Nothing changes for users.

### Implementation steps

- [x] `MeadowTextField`: take `state: TextFieldState` (plus `readOnly`) instead of `value`/`onValueChange`/`visualTransformation`; `BasicTextField(state, lineLimits = SingleLine, decorator = …)` with the same box, label, supporting text, focus and error colours and semantics *(`BasicTextField(state, lineLimits = SingleLine, decorator = TextFieldDecorator { … })`; the decoration is the old `decorationBox` unchanged)*
- [x] `PasswordField`: take `state: TextFieldState`; `BasicSecureTextField` with `textObfuscationMode` `Visible`/`Hidden` from `visible`, the same Meadow box (share the decoration with `MeadowTextField` rather than copying it), the eye button with its labels and state description, `contentType` and keyboard options as today *(through `MeadowTextField(obfuscation = Visible/Hidden)`, one shared decoration; an `OutputTransformation` mask was tried because of the iOS VoiceOver issue and dropped on the maintainer's decision — see requirements, Further Notes)*
- [x] `AccountViewModel`: `email`, `password`, `confirmation` as `TextFieldState`s; observe their text with `snapshotFlow` into `AccountFormState` and clear the error on every edit; `submit()` reads the text at the tap; `onModeChanged` keeps the email and clears both passwords; the saved login fills the fields; drop `onEmailChanged`/`onPasswordChanged`/`onConfirmationChanged` *(`snapshotFlow` → `form.withText`, error cleared unless submitting; `submit()` reads `currentText()`)*
- [x] `AccountFormState` keeps its rules over strings; drop the `with…` text helpers that no caller needs any more *(kept the `with…` helpers: the ViewModel copies the fields' text in with them, and `AccountFormStateTest` stays unchanged)*
- [x] `DeleteAccountViewModel`: `password` as a `TextFieldState`; `canDelete` and error clearing from its text; the deletion sends the text at the tap; `finish()` clears it; drop `onPasswordChanged` and `DeleteAccountUiState.password` if nothing needs it *(`DeleteAccountUiState.password` replaced by `hasPassword`, so the password no longer sits in UI state)*
- [x] `AccountScreen` and `DeleteAccountScreen`: pass the states; fields `readOnly` while submitting/deleting (keeping today's disabled look) *(`readOnly` instead of `enabled = false`; a read-only field keeps its focus, so on Android the keyboard stays up after a failed request where the disabled field closed it)*
- [x] Tests: `AccountViewModelTest`, `DeleteAccountViewModelTest` and `AccountFormStateTest` drive the states (a `commonTest` helper that types into a `TextFieldState` inside a snapshot); add tests that a submit and a deletion send the text as tapped even when it changes afterwards *(`commonTest/…/core/ui/field/TextFieldTyping.kt`: `TextFieldState.type`)*
- [x] `composeApp/CLAUDE.md`: UI state rule (form text in ViewModel-owned `TextFieldState`s, read-only while saving) and the `ui/field` row (`MeadowTextField` takes a `TextFieldState`) *(also the accepted iOS VoiceOver bug, so nobody swaps the field back silently)*

### Acceptance criteria

- [x] `grep -rn 'VisualTransformation\|onValueChange: (String)' composeApp/src/commonMain` finds nothing in `ui/field`, `ui/password`, `feature/account`, `feature/settings` *(no match: exit 1)*
- [x] Tests pin: register sends what was typed; text changed after the tap is not sent (account and deletion); any edit clears the error; mode switch keeps the email and clears both passwords; a picked saved login fills the fields and is sent; deletion end clears the password *(AccountViewModelTest: `a registration sends the text as it was when tapped`, `typed text reaches the form and enables the button`, `the error is cleared by the next edit`, `an edit to either password clears the error`, `switching to log in keeps the email and clears both passwords`, `an offered login fills the form and logs in with it`, `isSubmitting holds while the login is in flight`; DeleteAccountViewModelTest: `isDeleting is set while the deletion runs and later text and repeated taps are not sent`, `a successful deletion forgets the password and is done once`, `logging out elsewhere is done and forgets the password`)*
- [x] On an Android emulator: registering, logging out, logging in and deleting a throwaway account against the local backend work with the keyboard; the eye shows and hides the password; the fields look as before (screenshots of the register form, an error, and the eye open) *(Medium_Phone_37 against the local backend, final code: register 201, logout 204, wrong login 401 with banner cleared by the first edit, login 201, wrong deletion 403 with banner, deletion 204 → "Not logged in"; eye shows/hides; `captures/compose-1-13/01-state-based-text-fields/02-register-mismatch.png`, `03-register-valid-eye-open.png`, `07-delete-wrong-password.png`, `09-register-dark.png`, `13-final-secure.png`)*
- [ ] ~~TalkBack/accessibility tree: the email and password fields are named by their labels, the eye states "Password shown"/"Password hidden", a field error is reported as the field's error~~ *(partly: the iOS tree names the fields "Email address", "Password, At least 8 characters", "Repeat password" and the eye "Hide password" with value "Password shown"/"Password hidden"; Android's dump has the eye's "Show password"/"Hide password" and `password="true"` on hidden fields, but no state description or error attribute — spoken output needs a manual TalkBack/VoiceOver listen. Known and accepted: iOS gives a hidden secure field's plain text to the accessibility tree)*
- [x] On the iOS Simulator: `iosApp/CHECKLIST.md` rows 25, 27 and 28 pass again (typing as typed, fields above the keyboard) *(iPhone 17 / iOS 26.2, XCUITest runner outside the repo, final code: all six fields above the keyboard, values as typed, register/logout/login/wrong delete 403/delete 204; build with `API_BASE_URL=http://localhost:8080` on the command line since `Local.xcconfig` points at the LAN address; rows 25, 27, 28 updated)*

### Quality gates

- [x] `./gradlew :composeApp:testAndroidHostTest` passes *(`--rerun-tasks`: 824 tests, 0 failures)*
- [x] `./gradlew :composeApp:compileTestKotlinIosSimulatorArm64` and `./gradlew :composeApp:iosSimulatorArm64Test` pass *(824 tests, 0 failures)*
- [x] `./gradlew :androidApp:lintRelease` passes *(no finding)*
- [x] The unsigned Debug and Release iOS Simulator `xcodebuild`s succeed with no new warning *(both BUILD SUCCEEDED; only Xcode's `appintentsmetadataprocessor` note)*

## Task [02-compose-1-13]

Move the project to Compose Multiplatform 1.13.0 and Material 3 1.13.0 together, fixing what they
break: import `ExposedDropdownMenu` (now an extension function) in the station picker and the alarm
editor, and use the time picker's renamed colour parameters. The build has no new warning or
deprecation; nothing changes for users.

### Implementation steps

- [x] In `gradle/libs.versions.toml`, raise `composeMultiplatform` to 1.13.0 and `composeMaterial3` to 1.13.0 *(`composeMultiplatform = "1.13.0"`, `composeMaterial3 = "1.13.0"`)*
- [x] Import `androidx.compose.material3.ExposedDropdownMenu` in `StationPickerContent.kt` and `AlarmEditorScreen.kt`
- [x] In `AlarmEditorParts.kt`, rename `clockDialUnselectedContentColor` → `clockDialContentColor`, `timeSelectorUnselectedContainerColor` → `timeSelectorContainerColor`, `timeSelectorUnselectedContentColor` → `timeSelectorContentColor` (same colours)
- [x] Fix whatever else 1.13 forces (new deprecations, lint findings) *(no new deprecation or lint finding; the compileSdk raise below)*
- [x] Raise compileSdk from 37 to 37.1 (`compileSdk { version = release(37) { minorApiLevel = 1 } }`) in `:androidApp`, `:composeApp` and `:theme`, forced by Compose 1.13's AndroidX libraries (AAR metadata check); targetSdk stays 37; README names it *(AGP installed SDK Platform 37.1 by itself on the first build)*
- [x] Check that Compose 1.13 still has no `iosX64` target; update the root `CLAUDE.md` ("no `iosX64` in CMP 1.12") and `README.md` ("Compose Multiplatform 1.12") to 1.13 *(`ui-1.13.0.module` lists `ios_arm64`, `ios_simulator_arm64`, `macos_arm64` only)*
- [x] For the handover: Dependabot's #27 and #29 can be closed after the merge

### Acceptance criteria

- [x] The catalog declares `composeMultiplatform = "1.13.0"` and `composeMaterial3 = "1.13.0"` *(`gradle/libs.versions.toml:4,6`)*
- [x] `./gradlew help --warning-mode all --no-configuration-cache` (fresh daemon) prints no deprecation other than KGP's `KotlinNativeBundleArtifactsTypes` *(fresh daemon: only `KotlinNativeBundleArtifactsTypes`; BUILD SUCCESSFUL)*
- [x] On an Android emulator: the station picker dropdown (Change station) and the alarm editor's station dropdown and time picker open and work, colours as before in light and dark (screenshots) *(Medium_Phone_37: Change station's dropdown opens under the field and picks Bern, light and dark (`captures/compose-1-13/02-compose-1-13/02-station-dropdown-light.png`, `03-station-dropdown-dark.png`); the alarm editor's station dropdown opens (`04-alarm-station-dropdown.png`); its time picker in light and dark (`05-time-picker-light.png`, `06-time-picker-dark.png`): hour box `#CFE3BF`/`#25442E` = `primaryContainer`, minutes box and dial `#E7E8D6`/`#0A110C` = `surfaceContainerHighest`, as the renamed parameters set them)*
- [x] The debug APK installs and starts and shows Home (screenshot or accessibility tree) *(installed, Home shows Basel, no app entry in `logcat -b crash`: `01-home-light.png`/`.xml`)*
- [x] `grep -rn 'CMP 1.12\|Compose Multiplatform 1.12' CLAUDE.md README.md composeApp/CLAUDE.md .claude` finds nothing *(exit 1, no output)*

### Quality gates

- [x] `./gradlew :composeApp:testAndroidHostTest :server:test` passes *(`--rerun-tasks`, Docker up: app 824 + server 517 tests, 0 failures)*
- [x] `./gradlew :composeApp:iosSimulatorArm64Test` passes *(824 tests, 0 failures)*
- [x] `./gradlew :composeApp:checkTranslations` passes
- [x] `./gradlew :androidApp:lintRelease` passes *(no finding)*
- [x] `./gradlew :androidApp:assembleDebug` and `./gradlew :androidApp:assembleRelease -Ppolleninfo.uploadCrashlyticsMapping=false` succeed
- [x] The unsigned Debug and Release iOS Simulator `xcodebuild`s succeed with no new warning *(both BUILD SUCCEEDED; only Xcode's `appintentsmetadataprocessor` note)*
- [x] Both debug-only merged-manifest `grep -l` commands list only debug manifests *(each lists only `merged_manifest/debug/…`)*
