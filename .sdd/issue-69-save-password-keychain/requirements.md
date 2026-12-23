# Requirements: Save the password on the iPhone (issue #69)

## Problem Statement

On the iPhone, creating an account or setting a new password never asks whether the password should
be saved. The user has to remember it or save it by hand; on Android the app already asks.

## Solution

After an account was created, a log-in succeeded or a forgotten password was reset, the iPhone asks
whether to save the login, in the system's own dialog. Whatever the user answers, the app goes on as
before. The saved login belongs to the website polleninfo.ch, and iOS offers it back in the log-in
form.

Decided with the maintainer on 2026-12-23:

1. **Domain:** the login is saved for `polleninfo.ch`, not `api.polleninfo.ch`.
2. **Team ID:** the association file's Apple Team ID comes from a setting on the server
   (`APPLE_TEAM_ID`); it is not committed.
3. **Prompt:** the app asks iOS explicitly after a success instead of relying on iOS noticing it.

## User Stories

1. As an iPhone user creating an account, I want to be asked to save the password, so that I need not remember it.
2. As an iPhone user resetting a forgotten password, I want the new password saved, so that the old one is not offered again.
3. As an iPhone user logging in with a typed password, I want to be asked to save it, so that the next log-in is quicker.
4. As an iPhone user, I want to decline and carry on, so that saving stays my choice.
5. As an iPhone user, I want the saved login offered above the keyboard in the log-in form, so that I can use it.
6. As an iPhone user, I want to find the login under "polleninfo.ch", so that I recognise it.
7. As a user, I want a failure to save never to block or undo my log-in.
8. As an Android user, I want nothing to change.
9. As the maintainer, I want no Team ID in the repository and no password in any log.

## User Acceptance Tests

1. Given a signed app and the published association file, when an account is created, then iOS asks to save the password, and after either answer the screen the user came from shows them logged in.
2. Given the same, when a forgotten password is reset, then iOS asks to save the new password.
3. Given a saved login, when the log-in form's email field is tapped, then iOS offers the login.
4. Given an app without a valid association (unsigned build), when an account is created, then the app continues logged in without a dialog or an error.
5. Given the server setting is present, when the association file is requested from polleninfo.ch, then it lists both apps as JSON; given it is missing, then the answer is "not found".

## Definition of Done

- Acceptance tests 4 and 5 pass before the pull request; 1 to 3 need the file published on polleninfo.ch and a signed build, and are rows in the iPhone checklist for the maintainer.
- Android's behaviour is unchanged.
- The runbook lists the steps in the Apple portal and on the server.

## Out of Scope

- The app offering a saved login by itself when the log-in form opens (as on Android): iOS does this above the keyboard.
- Passkeys and Sign in with Apple.
- Removing the saved login when the account is deleted.

## Further Notes

- The association must be deployed before an app with it is installed: iOS fetches the file at install time, through Apple's cache.

---

## Technical Annex
> Written against codebase as of: 2026-12-23 (`origin/develop`, `e85cd8c`)

### Architectural Decisions

- `IosCredentialBridge` (`iosMain/core/credentials`): `fun save(email: String, password: String, onAnswered: () -> Unit)`, implemented in Swift (`iosApp/iosApp/CredentialBridge.swift`), member listed in `objc-entry-points.txt`, passed to `MainViewController` like the other bridges. Swift is needed because `ASCredentialDataManager` has no Objective-C interface.
- `IosCredentialStore(bridge)` replaces `NoCredentialStore`: `save` suspends until answered (`suspendCancellableCoroutine`), `offer` stays `null`. The view models already call `save` and are unchanged.
- Swift: iOS 26.2+ `ASCredentialDataManager().save(password:for:title:anchor:)` with scope `https` / `polleninfo.ch`; earlier `SecAddSharedWebCredential` (deprecated at 26.2, deployment target 18.5). Errors are logged by domain and code only.
- Entitlement `com.apple.developer.associated-domains` = `$(ASSOCIATED_DOMAIN)` from the xcconfig: `webcredentials:polleninfo.ch`, in Debug with `?mode=developer`. App target only.
- Caddy's website block answers `/.well-known/apple-app-site-association` with `application/json` listing `<team>.ch.stenzel.tim.polleninfo` and `….debug`; without `APPLE_TEAM_ID` it falls through to the 404. `compose.yaml` passes `APPLE_TEAM_ID` with an empty default, so a deploy without it still works.

### Automated Testing Decisions

- No iOS-only test source set exists and platform bridges are checked by hand (`composeApp/CLAUDE.md`); the view models' save-then-done behaviour is already covered by `AccountViewModelTest` and `ResetPasswordViewModelTest`.
- The Caddy route is checked against a running Caddy of the production image, with and without the setting.
