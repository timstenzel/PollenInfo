## Task [01-state-based-text-fields]

Move the app's text fields to the state-based API while still on Compose Multiplatform 1.12.2: the
account form's email, password and repeated password and the account deletion's password become
`TextFieldState`s owned by `AccountViewModel` and `DeleteAccountViewModel`. `MeadowTextField` takes a
`TextFieldState`; `PasswordField` builds on `BasicSecureTextField` with the eye switching its
obfuscation. Every account and deletion rule keeps working; fields are read-only while a submit or
deletion runs. Nothing changes for users.

### Implementation steps

- [ ] `MeadowTextField`: take `state: TextFieldState` (plus `readOnly`) instead of `value`/`onValueChange`/`visualTransformation`; `BasicTextField(state, lineLimits = SingleLine, decorator = …)` with the same box, label, supporting text, focus and error colours and semantics
- [ ] `PasswordField`: take `state: TextFieldState`; `BasicSecureTextField` with `textObfuscationMode` `Visible`/`Hidden` from `visible`, the same Meadow box (share the decoration with `MeadowTextField` rather than copying it), the eye button with its labels and state description, `contentType` and keyboard options as today
- [ ] `AccountViewModel`: `email`, `password`, `confirmation` as `TextFieldState`s; observe their text with `snapshotFlow` into `AccountFormState` and clear the error on every edit; `submit()` reads the text at the tap; `onModeChanged` keeps the email and clears both passwords; the saved login fills the fields; drop `onEmailChanged`/`onPasswordChanged`/`onConfirmationChanged`
- [ ] `AccountFormState` keeps its rules over strings; drop the `with…` text helpers that no caller needs any more
- [ ] `DeleteAccountViewModel`: `password` as a `TextFieldState`; `canDelete` and error clearing from its text; the deletion sends the text at the tap; `finish()` clears it; drop `onPasswordChanged` and `DeleteAccountUiState.password` if nothing needs it
- [ ] `AccountScreen` and `DeleteAccountScreen`: pass the states; fields `readOnly` while submitting/deleting (keeping today's disabled look)
- [ ] Tests: `AccountViewModelTest`, `DeleteAccountViewModelTest` and `AccountFormStateTest` drive the states (a `commonTest` helper that types into a `TextFieldState` inside a snapshot); add tests that a submit and a deletion send the text as tapped even when it changes afterwards
- [ ] `composeApp/CLAUDE.md`: UI state rule (form text in ViewModel-owned `TextFieldState`s, read-only while saving) and the `ui/field` row (`MeadowTextField` takes a `TextFieldState`)

### Acceptance criteria

- [ ] `grep -rn 'VisualTransformation\|onValueChange: (String)' composeApp/src/commonMain` finds nothing in `ui/field`, `ui/password`, `feature/account`, `feature/settings`
- [ ] Tests pin: register sends what was typed; text changed after the tap is not sent (account and deletion); any edit clears the error; mode switch keeps the email and clears both passwords; a picked saved login fills the fields and is sent; deletion end clears the password
- [ ] On an Android emulator: registering, logging out, logging in and deleting a throwaway account against the local backend work with the keyboard; the eye shows and hides the password; the fields look as before (screenshots of the register form, an error, and the eye open)
- [ ] TalkBack/accessibility tree: the email and password fields are named by their labels, the eye states "Password shown"/"Password hidden", a field error is reported as the field's error
- [ ] On the iOS Simulator: `iosApp/CHECKLIST.md` rows 25, 27 and 28 pass again (typing as typed, fields above the keyboard)

### Quality gates

- [ ] `./gradlew :composeApp:testAndroidHostTest` passes
- [ ] `./gradlew :composeApp:compileTestKotlinIosSimulatorArm64` and `./gradlew :composeApp:iosSimulatorArm64Test` pass
- [ ] `./gradlew :androidApp:lintRelease` passes
- [ ] The unsigned Debug and Release iOS Simulator `xcodebuild`s succeed with no new warning

## Task [02-compose-1-13]

Move the project to Compose Multiplatform 1.13.0 and Material 3 1.13.0 together, fixing what they
break: import `ExposedDropdownMenu` (now an extension function) in the station picker and the alarm
editor, and use the time picker's renamed colour parameters. The build has no new warning or
deprecation; nothing changes for users.

### Implementation steps

- [ ] In `gradle/libs.versions.toml`, raise `composeMultiplatform` to 1.13.0 and `composeMaterial3` to 1.13.0
- [ ] Import `androidx.compose.material3.ExposedDropdownMenu` in `StationPickerContent.kt` and `AlarmEditorScreen.kt`
- [ ] In `AlarmEditorParts.kt`, rename `clockDialUnselectedContentColor` → `clockDialContentColor`, `timeSelectorUnselectedContainerColor` → `timeSelectorContainerColor`, `timeSelectorUnselectedContentColor` → `timeSelectorContentColor` (same colours)
- [ ] Fix whatever else 1.13 forces (new deprecations, lint findings)
- [ ] Check that Compose 1.13 still has no `iosX64` target; update the root `CLAUDE.md` ("no `iosX64` in CMP 1.12") and `README.md` ("Compose Multiplatform 1.12") to 1.13
- [ ] For the handover: Dependabot's #27 and #29 can be closed after the merge

### Acceptance criteria

- [ ] The catalog declares `composeMultiplatform = "1.13.0"` and `composeMaterial3 = "1.13.0"`
- [ ] `./gradlew help --warning-mode all --no-configuration-cache` (fresh daemon) prints no deprecation other than KGP's `KotlinNativeBundleArtifactsTypes`
- [ ] On an Android emulator: the station picker dropdown (Change station) and the alarm editor's station dropdown and time picker open and work, colours as before in light and dark (screenshots)
- [ ] The debug APK installs and starts and shows Home (screenshot or accessibility tree)
- [ ] `grep -rn 'CMP 1.12\|Compose Multiplatform 1.12' CLAUDE.md README.md composeApp/CLAUDE.md .claude` finds nothing

### Quality gates

- [ ] `./gradlew :composeApp:testAndroidHostTest :server:test` passes
- [ ] `./gradlew :composeApp:iosSimulatorArm64Test` passes
- [ ] `./gradlew :composeApp:checkTranslations` passes
- [ ] `./gradlew :androidApp:lintRelease` passes
- [ ] `./gradlew :androidApp:assembleDebug` and `./gradlew :androidApp:assembleRelease -Ppolleninfo.uploadCrashlyticsMapping=false` succeed
- [ ] The unsigned Debug and Release iOS Simulator `xcodebuild`s succeed with no new warning
- [ ] Both debug-only merged-manifest `grep -l` commands list only debug manifests
