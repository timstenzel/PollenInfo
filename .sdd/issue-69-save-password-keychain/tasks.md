# Tasks: Save the password on the iPhone (issue #69)

Derived from `requirements.md`. The Technical Annex was verified against the codebase on 2026-12-23
(`origin/develop`, `e85cd8c`); no conflict. One task: the domain association and the app's request
are useless without each other.

## Task 01-ask-to-save-the-login

After registering, logging in or resetting the password, the iPhone asks to save the login for
polleninfo.ch, which names the app in its association file; the app goes on whatever the answer.

### Implementation steps

- [x] Serve the association file on the website's address from the server setting; pass the setting to Caddy
- [x] Add the Associated Domains entitlement to the app, developer mode in Debug
- [x] Add the Swift bridge (iOS 26.2 API, older API before) and the credential store over it; remove the no-op store
- [x] Update the runbook, the instruction files and the iPhone checklist

### Acceptance criteria

- [x] With the setting, the association file answers `200`, `application/json`, listing both app ids (running Caddy of the production image) *(`caddy:2.11.9` with `APPLE_TEAM_ID=TEAM123456`: `200`, `application/json`, both ids)*
- [x] Without the setting it answers `404`, and the rest of the website is unchanged (same) *(same container without it: `404`; `/`, `/en/` and an unknown path answer alike in both)*
- [x] The file's app ids, the entitlement's domain and the Swift scope agree with the configuration (automated test) *(DeployFilesTest: `the association file names the iPhone apps that ask for the website's logins`)*
- [x] The built app carries `webcredentials:polleninfo.ch` (Release) and `…?mode=developer` (Debug) *(simulated entitlements of the signed Simulator builds)*
- [x] Without a valid association, registering on the Simulator ends logged in, with no error and no password in the log *(XCUITest, iPhone 17 Simulators iOS 26.2 and 27.0, local backend: account created, Settings shows "Logged in as …"; the bridge logs only `AuthorizationError 1004`, no password in the process log)*
- [ ] ~~iOS shows its save dialog after registering, logging in and resetting~~ *(needs the published file and a signed build: iPhone checklist, by the maintainer after the deploy)*

### Quality gates

- [x] `./gradlew :composeApp:testAndroidHostTest :composeApp:compileTestKotlinIosSimulatorArm64` pass *(943 tests)*
- [x] `./gradlew :server:test` passes *(623 tests)*
- [x] `xcodebuild` Debug and Release for the Simulator succeed without a new warning
- [x] No hard-coded text, no Crashlytics logging added (text checks of `quality-gates`)
