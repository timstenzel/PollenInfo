# Tasks: Save the password on the iPhone (issue #69)

Derived from `requirements.md`. The Technical Annex was verified against the codebase on 2026-12-23
(`origin/develop`, `e85cd8c`); no conflict. One task: the domain association and the app's request
are useless without each other.

## Task 01-ask-to-save-the-login

After registering, logging in or resetting the password, the iPhone asks to save the login for
polleninfo.ch, which names the app in its association file; the app goes on whatever the answer.

### Implementation steps

- [ ] Serve the association file on the website's address from the server setting; pass the setting to Caddy
- [ ] Add the Associated Domains entitlement to the app, developer mode in Debug
- [ ] Add the Swift bridge (iOS 26.2 API, older API before) and the credential store over it; remove the no-op store
- [ ] Update the runbook, the instruction files and the iPhone checklist

### Acceptance criteria

- [ ] With the setting, the association file answers `200`, `application/json`, listing both app ids (running Caddy of the production image)
- [ ] Without the setting it answers `404`, and the rest of the website is unchanged (same)
- [ ] The file's app ids, the entitlement's domain and the Swift scope agree with the configuration (automated test)
- [ ] The built app carries `webcredentials:polleninfo.ch` (Release) and `…?mode=developer` (Debug)
- [ ] Without a valid association, registering on the Simulator ends logged in, with no error and no password in the log
- [ ] ~~iOS shows its save dialog after registering, logging in and resetting~~ *(needs the published file and a signed build: iPhone checklist, by the maintainer after the deploy)*

### Quality gates

- [ ] `./gradlew :composeApp:testAndroidHostTest :composeApp:compileTestKotlinIosSimulatorArm64` pass
- [ ] `./gradlew :server:test` passes
- [ ] `xcodebuild` Debug and Release for the Simulator succeed without a new warning
- [ ] No hard-coded text, no Crashlytics logging added (text checks of `quality-gates`)
