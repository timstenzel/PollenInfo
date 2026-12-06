# Compose Multiplatform 1.13 — Requirements

## Problem Statement

Dependabot proposes Compose Multiplatform 1.13.0 (#27) and its Material 3 1.13.0 (#29) as two
separate pull requests, and both fail CI. Material 3 1.13.0 depends on Compose foundation 1.13.0, so
the two only work together. On their own:

- **Compose 1.13** deprecates every text field that takes a `value` and an `onValueChange` (and with
  them `VisualTransformation` and `PasswordVisualTransformation`). Compiler warnings fail the build,
  so the app's two text components — `MeadowTextField` and `PasswordField`, used for the account's
  email and passwords and for the password that confirms deleting the account — no longer compile.
  The replacement is the state-based text field: the text lives in a `TextFieldState`.
- **Material 3 1.13** no longer compiles two of the app's screens: `ExposedDropdownMenu` became an
  extension function that has to be imported (station picker, alarm editor), and the time picker's
  colours renamed `clockDialUnselectedContentColor`, `timeSelectorUnselectedContainerColor` and
  `timeSelectorUnselectedContentColor` to names without "Unselected" (alarm editor).

## Solution

The text of the account form (email, password, repeated password) and of the account deletion
(password) moves into `TextFieldState`s owned by the two ViewModels, decided with the maintainer on
2026-12-06. `MeadowTextField` takes a `TextFieldState` instead of a value and a change callback; its
look, its label, hint and error, and what a screen reader says stay as they are. `PasswordField`
builds on the secure text field, and its eye button switches between hidden and visible text as
before. The ViewModels keep every rule they have today: a password manager's login fills the fields
and is submitted; switching between logging in and registering keeps the email and clears both
passwords; every edit clears the last error; a submit sends the text as it was when tapped; leaving
the account deletion forgets the password. While a submit or deletion runs the fields are read-only,
which replaces "changes are ignored while submitting". The pure rules of the account form (password
length in code points, plausible email, mismatch, when the button is enabled) stay in
`AccountFormState`, fed with the fields' current text.

Then the project moves to Compose Multiplatform 1.13.0 and Material 3 1.13.0 in one step, with the
dropdown import and the renamed time picker colours. Nothing changes for users.

## User Stories

1. As the maintainer, I want the project on Compose Multiplatform 1.13 and Material 3 1.13, so that the UI libraries are current and Dependabot's two failing pull requests can be closed.
2. As the maintainer, I want the app's text fields on the state-based API, so that the build has no deprecated text field left and keeps "warnings fail the build".
3. As the maintainer, I want the move to the new text fields and the version update as separate steps, so that a problem can be traced to one of them.
4. As a user creating an account, I want the email, password and repeated-password fields to look and behave as before, so that nothing changes for me.
5. As a user, I want the eye button to still show and hide my password, and a screen reader to still say whether the password is shown, so that I can check what I typed.
6. As a user, I want my password manager to still fill and save my login, so that I need not type it.
7. As a user switching between "Log in" and "Create account", I want my email kept and the passwords cleared, as before.
8. As a user, I want an error to disappear as soon as I edit a field, as before.
9. As a user, I want the fields to stay unchanged while my login, registration or deletion is being sent, so that what is sent is what I confirmed.
10. As a user deleting my account, I want the password to be forgotten once I leave the screen, as before.
11. As a user, I want the station picker and the alarm editor's dropdowns and time picker to look and work as before.
12. As a screen-reader user, I want the fields' labels, hints and errors read as before.
13. As an iPhone user, I want typing into the account and deletion fields to keep working (keyboard above, text as typed), as before.

## User Acceptance Tests

1. Given the updated project, when the maintainer builds and tests the apps, then they build without a deprecation warning, and all app tests pass on the JVM and on the iOS Simulator.
2. Given the account form in "Create account", when the user types an email, a password and the same password again and agrees, then "Create account" is enabled, and registering sends exactly what was typed.
3. Given a registration in progress, when the user tries to type into a field, then the field does not change, and the request carries the text as it was when tapped.
4. Given a failed login, when the user edits any field, then the error banner disappears.
5. Given the account form with an email and passwords, when the user switches between "Log in" and "Create account", then the email stays and both passwords are empty.
6. Given a login saved in the password manager, when the login form opens and the user picks it, then the fields are filled and the login is sent.
7. Given a password field, when the user taps the eye, then the password is shown in clear text and the screen reader states "Password shown"; tapping again hides it.
8. Given the account deletion, when the deletion ends (or the user is logged out elsewhere), then the password field is empty.
9. Given the station picker and the alarm editor, when the user opens a dropdown or the time picker, then they look and work as before (same colours in light and dark).
10. Given an iPhone (Simulator), when the user registers, logs in and deletes the account with the keyboard, then every field takes the text as typed and stays above the keyboard (`iosApp/CHECKLIST.md`, rows 25, 27, 28).

## Definition of Done

- All user acceptance tests pass.
- No deprecated text field API is left in the app; no compiler warning or new Gradle deprecation.
- The version catalog names Compose Multiplatform 1.13.0 and Material 3 1.13.0.
- All local quality gates for a shared build change pass: app tests (JVM and iOS Simulator), translation check, Android lint, Android debug and release builds, iPhone Debug and Release Simulator builds.
- `composeApp/CLAUDE.md`, `README.md` and the root `CLAUDE.md` match the code (text fields, form rules, versions).
- All required CI checks pass on the pull request; Dependabot's #27 and #29 can be closed.

## Out of Scope

- Other dependency updates (Haze #26, navigation 2.10, lifecycle) unless Compose 1.13 forces them.
- Kotlin 2.5 or any other build tool update.
- Changing the look or wording of any field, or the account rules themselves.
- Input filtering (`InputTransformation`) beyond what the read-only rule needs.

## Further Notes

- The state-based text field (`BasicTextField(state: TextFieldState, …)`, `BasicSecureTextField`,
  `TextFieldDecorator`, `TextObfuscationMode`) already exists in Compose 1.12.2, without
  deprecation; the text field task runs before the version update so each task leaves a green build.
- Changing a `TextFieldState` in code (`setTextAndPlaceCursorAtEnd`, `clearText`) bypasses input
  transformations; the ViewModels observe the text with `snapshotFlow`. Tests that type into a state
  outside composition apply the change in a snapshot so `snapshotFlow` sees it.
- Compose 1.13's AndroidX libraries require compileSdk 37.1 (found by the AAR metadata check during
  the update): the three Android modules compile against 37.1; targetSdk stays 37.
- **Accepted iOS bug (maintainer, 2026-12-06):** on iOS (Compose 1.12.2 and 1.13.0)
  `BasicSecureTextField` gives its plain text to the accessibility tree even while hidden, so
  VoiceOver can read a hidden password aloud; the old `PasswordVisualTransformation` gave dots. A mask
  through an `OutputTransformation` avoids it, but the maintainer chose the secure text field as the
  recommended replacement and accepts the bug.
- `iosApp/CHECKLIST.md` rows 25, 27 and 28 cover typing on iOS (a Compose dialog once scrambled
  input there; the deletion is a screen of its own since).
