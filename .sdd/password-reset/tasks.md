# Tasks: password-reset

Requirements: `requirements.md` in this folder. Tasks are numbered in implementation order; each
depends on the ones before it. Tasks 02–04 build the app UI from the frames approved in task 01.

Manual checks against a local dev server: start it with a higher `RATE_LIMIT_ACCOUNT_PER_HOUR`
(e.g. `100`), since reset, log-in and registration share one bucket of 10 per hour per address.

## Task [01-figma-reset-design]

Approved by the maintainer on 2026-12-11

Draw the password-reset flow in the redesign Figma file (file `naeELzkiFSdMuXsnmZVKnW`, page
"Screens", light row and dark row) before any app UI is built, so the maintainer can approve it:
the reset screen's email step, code step and error state, the "Forgot password?" button on the
log-in frames, and the registration frames without the no-recovery warning. Built only from the
existing components, text styles and the Light/Dark colour collections. Tasks 02–04 start only after
the maintainer has approved these frames.

### Implementation steps

- [x] Load the `figma:figma-use` skill, open a session on the file, and inspect the existing Account (log-in and registration) frames, components and colour collections.
- [x] Add "Reset password · Email · Light/Dark": title, intro text, email field (pre-filled), "Send code" primary button, back navigation.
- [x] Add "Reset password · Code · Light/Dark": neutral "code sent if an account exists, valid for 15 minutes" text with the address, six-digit code field, new password and confirmation fields, "Reset password" primary button, "Send new code" with a running countdown (disabled look), "Change email" link.
- [x] Add "Reset password · Error · Light/Dark": the code step with the red error `Banner` "invalid or expired code".
- [x] Add the "Forgot password?" text button under the password field in the log-in frames (light and dark).
- [x] Remove the no-recovery banner from the registration frames (light and dark) and close the gap.
- [x] Run a check script over the new and changed frames (variable-bound paints, text styles, instances of existing components only).
- [x] Show screenshots of all new and changed frames to the maintainer and record the approval as a line `Approved by the maintainer on <date>` directly under this task's heading.

### Acceptance criteria

- [x] The "Screens" page holds "Reset password · Email", "Reset password · Code" and "Reset password · Error", each in light (light row) and dark (dark row).
- [x] The check script reports every fill, stroke and text in the new frames bound to a variable of the Light or Dark collection and to a project text style (no raw hex colours, no unstyled text).
- [x] The log-in frames (light and dark) show "Forgot password?" under the password field; the registration frames (light and dark) contain no no-recovery banner.
- [x] The approval line is present under this task's heading.

### Quality gates

- [x] The check script finds no new local or detached component; the new frames use instances of existing components.
- [x] Screenshots of every new or changed frame are included in the report to the maintainer.

## Task [02-request-reset-code]

A logged-out user taps "Forgot password?" on the log-in form, lands on the new reset screen with the
typed address pre-filled, and requests a code. The server always answers `202`; for a registered
address it creates a six-digit code (stored only as a hash, valid 15 minutes, replacing any earlier
code) and sends it through the `EmailSender` in the app's language. In this task only the
development `LoggingEmailSender` exists and is wired unconditionally — a temporary state until task
05, whose `PasswordResetFlowLoggingTest` guards production. The app then shows the code step's
neutral "if an account exists…" message with back navigation; the code and password fields come in
task 03.

### Implementation steps

- [x] Server: migration `V3__password_reset.sql` (`add-migration` skill) with `password_reset_codes` and `password_reset_sends`, both cascading from `users`; mirror them in `AccountTables.kt`.
- [x] Server: `PasswordResetStore` interface and `ExposedPasswordResetStore` with issuing (replace previous code and record the send) and reading the current code.
- [x] Server: new `email/` package with `EmailSender`, `EmailMessage` (`toString` without body) and `LoggingEmailSender` (logs the code, marked development only, never the address); wired in `Application.module`.
- [x] Server: `ResetEmailTemplates` with plain-text templates in en/de/fr/it in resources (first line subject with the code; body with the code, 15 minutes, "ignore if not requested", no links), unknown or missing language → en.
- [x] Server: `PasswordResetService.request(email, language)` (normalise email, unknown → nothing, 6-digit code from `SecureRandom`, hash, issue, render, send synchronously; a send failure is logged without address or code and swallowed).
- [x] Server: `POST /users/password-reset` inside the existing `ACCOUNT_LIMIT` block (`202` always, `400` only for a malformed body), DTO without field printing; `configureAccountRouting` takes the service.
- [x] App: an injectable source of the language the UI shows, so `AppLanguage.SYSTEM` resolves to the device language when it is de/fr/it, else `en` (common code via Compose's `Locale.current`, or expect/actual if needed).
- [x] App: `AccountApiService.requestPasswordReset` and `SessionRepository.requestPasswordReset(email)` sending email and resolved language; `429` → `TooManyAttemptsException`.
- [x] App: `feature/passwordreset` slice (`add-feature-slice` skill): `ResetPasswordFormState`, `ResetPasswordViewModel` (email step → code step on success, errors), `ResetPasswordScreen` per the approved Figma frames, the error `Banner` wrapped as a polite live region like on the Account screen, `Screen.ResetPassword(email)` route without bottom bar.
- [x] App: "Forgot password?" text button under the password field in log-in mode only, opening the reset screen with the typed email.
- [x] Strings for the button, the email step and the sent message in en/de/fr/it.
- [x] Docs: `server/CLAUDE.md` (package list with `email/`, REST row, Accounts reset rules, Persistence tables list, email wording lives on the server, accepted timing limitation); `CLAUDE.md` core rule on push wording gets the note that reset emails are worded on the server; `composeApp/CLAUDE.md` (`SessionRepository` methods, `feature/passwordreset`); `.claude/rules/screens.md` (Account button, new Reset password entry).
- [x] Tests listed in the acceptance criteria.

### Acceptance criteria

- [x] `POST /users/password-reset` answers `202` with the same body for a registered and an unregistered address; only the registered one causes exactly one email, to that address, containing a six-digit code (route test with a recording fake sender). *(AccountRoutesTest: `a reset request is 202 with the same body for a registered and an unregistered address`, plus `a malformed reset request is 400 and sends nothing`, `a reset request for an address that cannot be one is 202 and sends nothing`)*
- [x] For each of de, fr, it and en the rendered email's subject contains the code, its body contains the code and "15", and neither contains `http`, `www` or `://` or an unresolved placeholder; a missing or unknown language renders English (template unit test). *(ResetEmailTemplatesTest: `each language renders the code in subject and body with 15 minutes and no link or placeholder`, `a missing blank or unknown language renders English`)*
- [x] The store holds one code per account and a second request replaces the first; the stored hash differs from the code; it expires 15 minutes after issuing; after `UserStore.delete` neither `password_reset_codes` nor `password_reset_sends` has rows for the account (database test with `TestPostgres`; `MigrationTest` covers V3). *(ExposedPasswordResetStoreTest on TestPostgres: `a second code replaces the first and both sends are recorded`, `a request through the service stores a hash that is not the code and expires 15 minutes later`, `deleting the account deletes its code and its sends`; MigrationTest: `V1 to V3 apply to an empty database and create every table`, `V3 adds the reset tables to a database at V2 and keeps its accounts`)*
- [x] A sender that throws still yields `202` and a warning in the log without the address or the code (service test). *(PasswordResetServiceTest: `a sender that throws still returns and keeps the code and logs a warning without address or code`; AccountRoutesTest: `a reset request answers 202 even when the email cannot be sent`)*
- [x] The repository sends `de`, `fr` or `it` for that chosen language, the device language for `SYSTEM` when supported, and `en` for `SYSTEM` with an unsupported device language (repository test on `MockEngine` with a fake language source); a `429` maps to too many attempts. *(SessionRepositoryImplTest: `requestPasswordReset sends the chosen language whatever the device language`, `… sends the device language for the system setting when the app has it`, `… sends English for the system setting with another device language`, `a 429 on requestPasswordReset is TooManyAttempts`; DisplayLanguageTest)*
- [x] "Forgot password?" appears in log-in mode only and opens the reset screen with the typed address; sending moves to the code step's message, and a `429` or network failure shows its error and stays on the email step (ViewModel tests with fake gates). *(AccountViewModelTest: `forgot password is offered in log-in mode only`, `forgot password opens the reset with the typed address trimmed`; ResetPasswordViewModelTest: `sending asks for a code for the trimmed address and moves to the code step`, `too many attempts shows its error and stays on the email step`, `a network failure shows its error and stays on the email step`, gate test `while sending the button is busy and a second tap sends nothing`)*
- [ ] ~~On a dev server and the Android emulator, requesting a code for a registered account shows the sent message, prints the code in the server log marked development only and without the address, and the accessibility tree shows a labelled email field and the error banner as a polite live region (`verify-acceptance`: screenshot, log excerpt, accessibility tree).~~ *(skipped in part: Medium_Phone_37 against `:server:run` — `captures/password-reset/02/`: 01 log-in form with "Forgot password?", 02 email step pre-filled with the typed address, 03 code step "If an account exists for anna@example.ch, we’ve sent a six-digit code to it. The code is valid for 15 minutes.", 04/05 network error banner light and dark staying on the email step; server log `LoggingEmailSender - Email (development only, not sent): Your PollenInfo code: 197043`, address found 0 times in the log; accessibility tree: the EditText holds the "Email address" label node and the banner text is one merged node. The polite live region is set in code (`liveRegion = LiveRegionMode.Polite`) but `uiautomator dump` does not expose it — a TalkBack listen is needed to confirm the announcement)*

### Quality gates

- [x] `./gradlew :server:test` passes (with Docker). *(Docker: 543 tests, 0 failures)*
- [x] `./gradlew :composeApp:testAndroidHostTest`, `:composeApp:compileTestKotlinIosSimulatorArm64` and `:composeApp:iosSimulatorArm64Test` pass. *(JVM: 853 tests, 0 failures; iOS compile OK; Simulator run BUILD SUCCESSFUL, new test classes included)*
- [x] If `iosMain` changed: `xcodebuild … -configuration Debug` and `Release` (unsigned, Simulator) build with no new warning. *(`IosDeviceLanguage` added: both BUILD SUCCEEDED; only Xcode's own `appintentsmetadataprocessor` note, no compiler warning)*
- [x] `./gradlew :composeApp:checkTranslations` and `./gradlew :androidApp:lintRelease` pass. *(both BUILD SUCCESSFUL)*
- [x] No compiler warnings (`allWarningsAsErrors`), and the hard-coded-text grep from the `quality-gates` skill finds nothing new. *(all builds under -Werror; new grep hits are KDoc comments only)*

## Task [03-reset-password-with-code]

The user types the emailed code and a new password with its confirmation, taps "Reset password",
and is logged in: the server checks the code (15 minutes, at most 5 wrong entries, single use),
changes the password, ends every session of the account and returns a new session token. The app
stores the session as after a log-in, offers the new password to the password manager (Android's
credential manager; iOS autofill through the fields' content types) and closes the reset and Account
screens. Since a forgotten password can now be reset, the registration form's no-recovery warning is
removed.

### Implementation steps

- [x] Server: `PasswordResetService.confirm(email, code, newPassword)` with `ConfirmResult` (`Reset`, `InvalidPassword`, `InvalidCode`): password validated first without consuming an attempt; unknown email, missing, expired, burned or wrong code → `InvalidCode`; a wrong (or non-six-digit) code increments the attempts atomically and the 5th wrong one deletes the code; a correct code sets the new Argon2id hash, deletes all sessions and the code in one transaction, then creates a session.
- [x] Server: the store methods this needs (atomic failure count, delete, password change with session removal in one transaction).
- [x] Server: `POST /users/password-reset/confirm` inside `ACCOUNT_LIMIT` (`201 {sessionToken}`, `400` with the validation message or "Invalid or expired code"), DTO without field printing.
- [x] App: `AccountApiService.resetPassword` and `SessionRepository.resetPassword(email, code, newPassword)` storing the session; `InvalidResetCodeException` mapped through `toSessionAppError` to a new `AppError` with its text; `429` → `TooManyAttemptsException`.
- [x] App: the code step's fields: code (`MeadowTextField`, number keyboard, one-time-code content type), new password and confirmation (`PasswordField` with the new-password content type), the email as a username-content-type field so iOS autofill pairs the new password with the account; validation (exactly six digits, 8–128, confirmation matches); "Reset password"; error banner as a polite live region.
- [x] App: success → `CredentialStore.save(email, newPassword)` → `Done` once; navigation pops the reset screen and the Account screen.
- [x] App: remove the no-recovery banner from the registration form and `account_no_recovery` from all four `strings.xml`; add the new strings in en/de/fr/it.
- [x] Docs: `server/CLAUDE.md` (confirm route, rules, "Accepted limitations" now "no email verification"), `composeApp/CLAUDE.md` if a rule changed, `.claude/rules/screens.md` (no-recovery caution gone, code step, success behaviour), `README.md` features.
- [x] Tests listed in the acceptance criteria.

### Acceptance criteria

- [x] A code is accepted 15 minutes after issuing and refused 15 minutes and one second after; four wrong codes followed by the right one succeed, five wrong codes followed by the right one fail; a used code fails; all of these give the same `400` "Invalid or expired code" (service and route tests with `MutableClock`). *(PasswordResetServiceTest: `a code is accepted exactly 15 minutes after it was issued`, `a code is refused 15 minutes and one second after it was issued`, `four wrong codes and then the right one reset the password`, `five wrong codes burn the code so the right one fails`, `a used code fails a second time`, `a code that is not six digits counts as a wrong try`, `only the latest code works`; AccountRoutesTest with `MutableClock`: `a code is accepted 15 minutes after it was issued`, `a code is refused 15 minutes and one second after it was issued and the password stays`, `four wrong codes and then the right one succeed`, `five wrong codes and then the right one all fail with the same answer`, `a used code is refused with the same answer`, `a confirm for an address without an account is the same invalid code answer`; ExposedPasswordResetStoreTest on TestPostgres: `a failure counts one try and the try that reaches the cap deletes the code`, `parallel failures are all counted`, `a reset is refused for another code an expired code or a burned one and changes nothing`)*
- [x] An invalid new password answers `400` with the validation message and leaves the attempt count unchanged (service test). *(PasswordResetServiceTest: `an invalid new password is refused without costing a try` (7 and 129 characters, attempts stay at 4, then 8 characters succeeds); AccountRoutesTest: `an invalid new password is 400 with the validation message and the code still works`)*
- [x] A successful confirm answers `201` with a token that authenticates; every earlier session of the account is refused afterwards; the old password no longer logs in and the new one does (route test over the real stores). *(AccountRoutesTest over ExposedUserStore/SessionStore/PasswordResetStore: `a confirm with the right code is 201 with a working session and ends every earlier one` — new token 204 on `/users/me/diary/today`, both earlier sessions 401, old password 401, new password 201; ExposedPasswordResetStoreTest: `a reset sets the password ends every session of the account only and uses the code`; also on a running dev server with curl: right code 201, same code again 400, login with the new password 201)*
- [x] The repository stores the session on `201`, maps `400` to the invalid-code error, `429` to too many attempts, and on a network failure leaves the session unchanged (repository tests on `MockEngine`). *(SessionRepositoryImplTest: `resetPassword posts the trimmed email the code and the new password as typed`, `a 201 on resetPassword stores the new session as a login does`, `a 400 invalid code on resetPassword is InvalidResetCode and keeps the session`, `another 400 on resetPassword is not an invalid code`, `a 429 on resetPassword is TooManyAttempts and stores nothing`, `a network failure on resetPassword is Network and keeps the session`)*
- [x] "Reset password" is enabled only with six digits and a valid, matching password (`ResetPasswordFormState` boundaries pinned from both sides); success offers the new credentials to the password manager and emits `Done` once; an invalid code or a network failure shows its error and keeps the user on the code step (ViewModel tests with fake gates). *(ResetPasswordFormStateTest: `a code of six digits is complete and five or seven digits are not`, `a code with anything but ASCII digits is not complete`, `a password of 8 characters is long enough and one of 7 is not`, `a password of 128 characters is short enough and one of 129 is not`, `an emoji counts as one character of the password`, `a different confirmation is a mismatch and an empty one is not shown as one`; ResetPasswordViewModelTest: `reset password is enabled only with a complete code and a valid matching password`, `success resets for the address the code was sent to and offers the new password then is done once`, `a password manager that throws still leaves logged in and done`, gate test `while resetting the button is busy the fields are kept and a second tap resets nothing`, `an invalid code shows its error and stays on the code step`, `a network failure shows its error and stays on the code step`)*
- [x] `account_no_recovery` exists in no `strings.xml`, and an emulator screenshot of the registration form shows no warning. *(`grep -rl account_no_recovery composeApp/src androidApp/src` finds 0 files; Medium_Phone_37 `captures/password-reset/03/02-register-light.png` and `02-register-dark.png`: email, password with hint, repeat password, then directly the consent card — no warning)*
- [ ] ~~On a dev server, a reset started from the Diary ends with the Diary logged in on the Android emulator and on the iOS Simulator; the accessibility tree shows labelled code, password and confirmation fields and the one-time-code / new-password content types (`verify-acceptance`: screenshots and accessibility tree on both platforms).~~ *(skipped in part — Android done, iOS not: Medium_Phone_37 against `:server:run`, `captures/password-reset/03/`: Diary gate → Log in → address typed → "Forgot password?" → "Send code" → code step `03-code-step-empty.png`; "12ab3" typed into the code field became "123" with the hint "The 6 digits from the email", extra digits refused at 6; wrong code → `04-invalid-code-light.png`/`-dark.png` with the red banner, still on the code step; right code `05-code-step-filled.png` → "Reset password" → `06-after-reset.png` shows the Diary logged in (chart, no gate); afterwards the old password logs in 401 and the new one 201; server log holds neither the address nor a password. The dump (`04-invalid-code-light.xml`) shows the fields labelled "Email address" (read-only), "Code", "New password", "Repeat new password", the password fields `password="true"`. The password manager was called: on the emulator `CredentialStore: The login was not saved: CreateCredentialNoCreateOptionException` (no provider can save there), and the flow went on. Not verified: the one-time-code / new-password content types — neither uiautomator nor `dumpsys autofill` exposes them (no autofill session starts on focus); and the whole iOS Simulator walk-through, since no tap automation (idb, maestro) is installed — both need a manual check)*

### Quality gates

- [x] `./gradlew :server:test` passes (with Docker). *(Docker: 569 tests, 0 failures)*
- [x] `./gradlew :composeApp:testAndroidHostTest`, `:composeApp:compileTestKotlinIosSimulatorArm64` and `:composeApp:iosSimulatorArm64Test` pass. *(JVM: 878 tests, 0 failures; iOS compile BUILD SUCCESSFUL; Simulator: 878 tests, 0 failures, the new test classes included)*
- [ ] ~~If `iosMain` or `iosApp` changed: `xcodebuild … -configuration Debug` and `Release` (unsigned, Simulator) build with no new warning.~~ *(skipped: neither `iosMain` nor `iosApp` changed in this task; shared code is covered by the iOS compile and Simulator test run above)*
- [x] `./gradlew :composeApp:checkTranslations` and `./gradlew :androidApp:lintRelease` pass. *(both BUILD SUCCESSFUL)*
- [x] No compiler warnings, and the hard-coded-text grep finds nothing new. *(all builds under -Werror — one deprecation (`maxLength`) was fixed with `maxLengthReject`; the grep's only new hit is `AccountApiService`'s `INVALID_RESET_CODE`, the backend's error text it matches, added to the allowed list in `composeApp/CLAUDE.md`)*

## Task [04-resend-and-email-limits]

The user can ask for a new code ("Send new code", disabled with a visible 60-second countdown after
each accepted request) or go back to change the address ("Change email"). The server limits emails
per account silently — at most one per 60 seconds and five per rolling 24 hours, still answering
`202` — and the daily scheduler removes expired codes and send records older than 24 hours. Request
and confirm share the existing per-address `ACCOUNT_LIMIT` bucket with registration and log-in. The
whole flow is checked in every language and in dark mode.

### Implementation steps

- [x] Server: per-account limits in `PasswordResetService.request` from the send records (a request exactly 60 s after the last send allowed; a send counts while less than 24 h old); over the limit no new code is issued and the previous one stays valid.
- [x] Server: `PasswordResetStore.pruneExpired(now)` and a daily call in `AlarmScheduler` next to `pruneExpiredSessions`, with its own day marker and the same error handling.
- [x] App: "Send new code" with a 60-second countdown (remaining seconds in the UI state and in the button's accessible label) and "Change email" back to the email step with the address kept.
- [x] Strings for the countdown and the two buttons in en/de/fr/it.
- [x] Docs: `server/CLAUDE.md` abuse protection (shared `ACCOUNT_LIMIT`, silent per-account limits) and "Alarm delivery" (four independent prunes), `.claude/rules/screens.md` (resend, change email).
- [x] Tests listed in the acceptance criteria.

### Acceptance criteria

- [x] A second request 59 seconds after a send sends no email and keeps the first code valid; one 60 seconds after sends a new one; with five sends in the last 24 hours a sixth sends nothing, and once the oldest send is 24 hours old a request sends again (service tests with `MutableClock`). *(PasswordResetServiceTest: `a request 59 seconds after a send sends nothing and keeps the first code valid`, `a request 60 seconds after a send sends a new code`, `with five sends in the last 24 hours a sixth request sends nothing and keeps the code` (one second before the oldest turns 24 h), `once the oldest of five sends is 24 hours old a request sends again` (and the window slides: one minute later nothing), `the limit counts per account`)*
- [x] Every over-limit request still answers `202` with the same body; reset requests, confirms, registrations and log-ins from one address share one bucket, so exceeding it answers `429` on the reset routes (route tests with a small `RateLimits`). *(AccountRoutesTest: `a request over a per-account limit is 202 with the same body and sends nothing` (59 s → no email, 60 s → email), `a sixth request within 24 hours is 202 with the same body and the fifth code still works`; SecurityTest with `RateLimits(accountPerHour = 4)`: `reset requests confirms registrations and logins share the account bucket` (one of each, then all four 429), `reset requests alone use up the account bucket and then logins are refused`)*
- [x] Pruning removes codes past their expiry and send records older than 24 hours and keeps the rest (database test); the scheduler runs it once per Swiss day, and a failing reset prune is retried on the next tick without costing that minute's alarms or the session prune (scheduler test). *(ExposedPasswordResetStoreTest on TestPostgres: `pruning removes codes past their expiry and keeps one expiring at that moment`, `pruning removes sends 24 hours old or older and keeps younger ones`, `pruning counts codes and sends together`, `sends after a moment are listed oldest first per account and one at that moment is not`; AlarmSchedulerTest: `the first tick of a Swiss day prunes expired reset codes and a later tick that day does not`, `a failing reset prune still sends the minute's alarms and the session prune and is retried on the next tick`)*
- [x] "Send new code" is disabled for 60 seconds after an accepted request and enabled at zero, and "Change email" returns to the email step with the address kept (ViewModel tests with the test dispatcher's time). *(ResetPasswordViewModelTest with `advanceTimeBy`: `send new code is disabled for 60 seconds after an accepted request and enabled at zero` (60 → 1 s still disabled → 0 enabled), `send new code during the countdown sends nothing`, `send new code asks again for the same address and restarts the countdown on the code step`, `while a new code is sent the button is busy and change email and reset wait`, `a failed new code shows the send error and stays on the code step`, `change email returns to the email step with the address kept`, `change email clears the error`, `a code for a corrected address goes to that address and starts a new countdown`)*
- [ ] ~~Emulator screenshots of both steps in light and dark, and in German and French, show every text translated and the theme applied; the accessibility tree shows the countdown's remaining seconds in the button's label (`verify-acceptance`).~~ *(skipped in part: Medium_Phone_37 against `:server:run`, `captures/password-reset/04/`: `02-code-step-countdown-light-en.png` "Send new code (0:58)" greyed beside "Change email", as in the Figma frame; `03-resend-enabled-light-en.png` enabled at zero, a tap sent a second email (server log) and restarted at 0:57; `04-change-email-light-en.png` email step with the address kept; dark `05`/`06` (en), German `09`/`12`/`18` (light/dark), French `13`–`16` (light/dark): every text translated, theme applied. The first German capture showed "E-Mail-Adresse ändern" breaking onto two lines, so de/fr/it got the shorter "Adresse ändern" / "Modifier l’adresse" / "Cambia indirizzo" and the row became a `FlowRow` — French now stacks the two buttons, en/de stay side by side. uiautomator dumps (`02-…-en.xml`, `08-…-de.xml`, `13-…-fr.xml`, `16-…-fr.xml`): content-desc "Send new code, possible in 57 seconds" / "Neuen Code senden, möglich in 53 Sekunden" / "Envoyer un nouveau code, possible dans 42 secondes" inside the button's bounds. Server log: 7 requests, 4 emails (the ones within 60 s of a send silently dropped while the app showed the normal message), the address 0 times. Not verified: Italian on screen (strings only, `checkTranslations`), and what TalkBack speaks for the button — needs a manual listen)*

### Quality gates

- [x] `./gradlew :server:test` passes (with Docker). *(Docker: 584 tests, 0 failures)*
- [x] `./gradlew :composeApp:testAndroidHostTest`, `:composeApp:compileTestKotlinIosSimulatorArm64` and `:composeApp:iosSimulatorArm64Test` pass. *(JVM: 887 tests, 0 failures; iOS compile BUILD SUCCESSFUL; Simulator: 887 tests, 0 failures — rerun after the last layout change)*
- [x] `./gradlew :composeApp:checkTranslations` and `./gradlew :androidApp:lintRelease` pass. *(both BUILD SUCCESSFUL)*
- [x] No compiler warnings; the hard-coded-text grep and the skill's "alarm/ carries no text" grep find nothing new. *(all builds under -Werror; the hard-coded-text grep's new hits are KDoc only; the `alarm/` grep finds nothing)*

## Task [05-smtp-delivery-and-deployment]

Reset emails reach real mailboxes: the server sends through Brevo over SMTP (STARTTLS required) when
SMTP is configured, refuses to start in production without it, and keeps the logging sender for
local development. The deployment carries the settings and the SMTP key as a secret file, and the
runbook explains the Brevo setup. Nothing about the reset reaches the production log.

### Implementation steps

- [x] Add Eclipse Angus Mail to the version catalog and `:server`.
- [x] `ServerConfig`: `SmtpConfig?` from `SMTP_HOST`, `SMTP_PORT` (default 587), `SMTP_USER`, `SMTP_PASSWORD_FILE`, `MAIL_FROM` (default `noreply@polleninfo.ch`); required in production; a configured but unreadable password file fails in development too; `toString` hides the password.
- [x] `SmtpEmailSender` (STARTTLS required, connect/read timeouts, UTF-8 plain text, `Dispatchers.IO`) and the wiring (modelled on `PushWiring`): SMTP when configured, else `LoggingEmailSender` with a startup warning (development only).
- [x] `deploy/compose.yaml`: `SMTP_HOST: smtp-relay.brevo.com`, `SMTP_PORT: 587`, `SMTP_USER: ${SMTP_USER:?…}`, `SMTP_PASSWORD_FILE` and the `smtp_password` secret from `${SECRETS_DIR}/server/smtp_password`; `deploy/compose.local.yaml`: `SMTP_USER: local`. *(Deviation: compose interpolates `${SMTP_USER:?…}` in `compose.yaml` before merging `compose.local.yaml`, so an override there cannot satisfy it. `SMTP_USER=local` goes on the command line next to `SERVER_TAG=local` instead, documented in `compose.local.yaml` and the runbook; the `:?` stays so a production `.env` without it stops `deploy.sh` before anything is replaced.)*
- [x] `deploy/install-secrets.sh`: `--smtp-key <file>` and `--fake-smtp-key`, writing `<dir>/server/smtp_password` (uid 10001, `0400`) and re-asserting ownership of an existing one, like the FCM key; `deploy/secrets.example/server/smtp_password` placeholder and its line in `deploy/secrets.example/README.md`.
- [x] Docs: `server/CLAUDE.md` Configuration table; `deploy/README.md` Brevo setup (account, sender domain, SPF/DKIM/DMARC at Hostpoint, SMTP key, tracking off), secrets layout, `SMTP_USER` in `deploy/.env`, outbound TCP 587; `README.md` if it lists configuration.
- [x] Handover items for the maintainer ("For the reviewer"): add `SMTP_USER=` to `deploy/.env.example` and the server's `deploy/.env` (blocked for the assistant); set up Brevo and the DNS records; install the key with `--smtp-key`; send one real reset and confirm SPF/DKIM/DMARC pass.
- [x] `PasswordResetFlowLoggingTest` and the config tests.

### Acceptance criteria

- [x] Production without `SMTP_HOST`, `SMTP_USER` or `SMTP_PASSWORD_FILE` fails to load with each missing one named; development without `SMTP_HOST` loads with no SMTP config; an unreadable password file fails in both; an invalid port fails; `SmtpConfig.toString` contains no password (`ServerConfigTest`).
- [x] A full request and confirm in production mode logs no email address, code, password or session token (`PasswordResetFlowLoggingTest`).
- [x] `docker compose -f deploy/compose.yaml -f deploy/compose.local.yaml config` with `SERVER_TAG=local SECRETS_DIR=./local-secrets` succeeds and shows the SMTP variables and the `smtp_password` secret on the server. *(Run with `SMTP_USER=local` added, see the compose step's deviation.)*
- [x] `bash -n deploy/install-secrets.sh` passes and its usage line lists `--smtp-key` and `--fake-smtp-key`.
- [x] The runbook's Brevo section names every step from account to DNS records to the secret file, `server/CLAUDE.md`'s Configuration table lists all five variables, and the handover lists the maintainer's manual items.

### Quality gates

- [x] `./gradlew :server:test` passes (with Docker).
- [x] Because the catalog changed: `:composeApp:testAndroidHostTest`, `:composeApp:compileTestKotlinIosSimulatorArm64`, `:composeApp:checkTranslations`, `:androidApp:lintRelease` and `:androidApp:assembleRelease -Ppolleninfo.uploadCrashlyticsMapping=false` pass (no shared or iOS code changes, so the Simulator test and `xcodebuild` are not needed).
- [x] `./gradlew :server:installDist` and `docker build -t polleninfo-server:local server` succeed.
- [x] No compiler warnings; `./gradlew :server:test --warning-mode all` shows no deprecation other than KGP's `KotlinNativeBundleArtifactsTypes`.
