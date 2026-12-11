# Password reset by email

## Problem Statement

A PollenInfo account is protected by an email address and a password, and it holds the user's
pollen diary. Today a forgotten password cannot be recovered: the account and every diary answer in
it are lost for good. The registration form even has to warn about this ("a forgotten password can't
be reset"), which makes creating an account feel risky. A user who changes phones, reinstalls the
app or simply forgets the password has no way back into their diary.

## Solution

On the log-in form, a "Forgot password?" button opens a password-reset screen. The user enters
their email address and asks for a code. If an account exists for that address, PollenInfo emails it
a six-digit code, in the language the app is shown in. The user types the code and a new password
into the app; the password is changed, every phone that was logged in to the account is logged out,
and the user is logged in on this phone straight away, exactly as after a normal log-in.

The answer to "send me a code" never tells whether an account exists for the address. Codes are
short-lived, can be guessed only a few times, and only the latest one works. The number of emails
per account is limited so the form cannot be used to flood someone's inbox.

Emails are sent through an email delivery service (Brevo, free tier, EU) over standard SMTP, so the
provider can be replaced by configuration alone. The design is drawn in Figma first and approved
before the app screen is built. With recovery possible, the "can't be reset" warning disappears from
the registration form.

## User Stories

1. As a user who forgot their password, I want a "Forgot password?" button on the log-in form, so that I can get back into my account without help.
2. As a user, I want the reset screen to start with the email address I already typed on the log-in form, so that I don't have to type it twice.
3. As a user, I want to request a reset code by entering only my email address, so that recovery needs nothing I may have lost.
4. As a user, I want a code sent to my email address, so that only someone with access to my mailbox can reset my password.
5. As a user, I want the email in the language my app is shown in, so that I understand it.
6. As a user, I want the email to show the code prominently, including in its subject, so that I can read it from a notification without opening the mail.
7. As a user, I want the email to say how long the code is valid, so that I know to act soon.
8. As a user who did not ask for a reset, I want the email to tell me I can ignore it and that my password stays the same, so that I'm not alarmed.
9. As a user, I want the email to contain no links, so that I can trust it is not a phishing mail.
10. As a user, I want the app to tell me after requesting that a code was sent if an account exists for the address and that it is valid for 15 minutes, so that I know what to do next.
11. As a user, I want to type the code, a new password and its confirmation on the same screen, so that the reset is quick.
12. As a user, I want my phone to offer the code from the email or a message as autofill where the system supports it, so that I don't have to copy it.
13. As a user, I want the code field to accept only digits and show a number keyboard, so that I can't make typing mistakes.
14. As a user, I want the new password to follow the same rules as at registration, so that my account stays equally safe.
15. As a user, I want to be told if the new password and its confirmation differ before I submit, so that I don't lock myself out again.
16. As a user, I want to be able to show and hide the new password, so that I can check what I typed.
17. As a user, I want a "Send new code" button, so that I can get another code if the email didn't arrive or the code expired.
18. As a user, I want "Send new code" to show how long I have to wait before I can use it again, so that I understand why it's disabled.
19. As a user who mistyped the email address, I want a "Change email" option, so that I can request the code for the right address.
20. As a user, I want a clear message when the code is wrong or expired, so that I know to check it or request a new one.
21. As a user, I want a clear message when I've tried too often, so that I know to wait.
22. As a user, I want a clear message when my phone is offline or the server can't be reached, so that I know the reset did not happen.
23. As a user, I want to be logged in right after a successful reset, so that I can continue with my diary immediately.
24. As a user, I want my password manager to offer to save the new password, so that its stored entry is up to date.
25. As a user, I want to land where I wanted to log in from (for example the Diary) after the reset, so that the detour feels seamless.
26. As a user worried that someone else knows my password, I want a reset to log out every phone that was logged in to my account, so that nobody keeps access.
27. As a user, I want only the latest code to work, so that an old email lying around cannot be used.
28. As a user, I want a code to stop working once it has been used, so that it cannot be replayed.
29. As a user, I want a code to stop working after a few wrong guesses, so that nobody can guess it by trying many numbers.
30. As an account owner, I want nobody to be able to find out through the reset form whether my email address has an account (beyond what the response time may reveal), so that my use of PollenInfo stays private.
31. As an owner of an email address without an account, I want to receive no email when someone enters my address, so that the form cannot be used to spam me.
32. As an account owner, I want the number of reset emails to my address limited, so that someone cannot flood my inbox.
33. As a user registering an account, I no longer want to be warned that a forgotten password can't be reset, so that creating an account doesn't feel risky.
34. As a user of the app in German, French, Italian or English, I want every new text on the reset screen in my language, so that the whole flow is understandable.
35. As a screen-reader user, I want the reset screen's fields, errors and countdown announced properly, so that I can reset my password without seeing the screen.
36. As a user in dark mode, I want the reset screen to follow the dark theme, so that it looks like the rest of the app.
37. As the maintainer, I want emails sent through a standard SMTP connection configured on the server, so that I can change the email provider without changing code.
38. As the maintainer, I want the server to refuse to start in production without email settings, so that a misconfigured deployment is noticed at once.
39. As the maintainer, I want a local development server to work without an email provider and show me the code in its log, so that I can test the flow locally.
40. As the maintainer, I want no email address, code or password ever written to the production log, so that logs cannot leak account data.
41. As the maintainer, I want a failed email delivery recorded in the log without the address, so that I notice provider problems.
42. As the maintainer, I want expired codes removed from the database automatically, so that no stale data is kept.
43. As the maintainer, I want a reset code and its history deleted together with the account, so that deleting an account leaves nothing behind.
44. As the maintainer, I want the email provider's setup (account, sender domain records, SMTP key) documented in the runbook, so that I can set it up and repeat it.
45. As the maintainer, I want the new screen and the changed log-in and registration forms in the Figma file, light and dark, so that design and app stay in step.
46. As the maintainer, I want to approve the Figma design before the app screen is built, so that the implementation follows an agreed design.
47. As the maintainer, I want the free tier's daily quota protected by the per-account and per-address limits, so that normal use never exhausts it.

## User Acceptance Tests

1. Given the Account screen in log-in mode, when the user looks below the password field, then a "Forgot password?" button is shown.
2. Given the Account screen in registration mode, when the user looks at the form, then neither the "Forgot password?" button nor the warning that a forgotten password can't be reset is shown.
3. Given the user typed an email address on the log-in form, when they tap "Forgot password?", then the reset screen opens with that address filled in.
4. Given the reset screen with a registered email address, when the user taps "Send code", then the screen moves to the code step and says that a code was sent if an account exists, valid for 15 minutes; and within a minute an email with a six-digit code arrives at that address.
5. Given the reset screen with an address that has no account, when the user taps "Send code", then the app shows exactly the same message as in test 4 and no email is sent to that address.
6. Given the app is shown in German (and likewise French, Italian, English), when a code is requested, then the email's subject and text are in that language.
7. Given the app follows a system language other than German, French, Italian or English, when a code is requested, then the email is in English.
8. Given a received reset email, when the user reads it, then it contains the code in the subject and the body, says the code is valid for 15 minutes, says it can be ignored if not requested, and contains no link.
9. Given a valid code, when the user enters it with a new password of at least 8 characters and the same confirmation and taps "Reset password", then the user is logged in, the password manager offers to save the new password, and the reset and Account screens close.
10. Given the user opened the log-in form from the Diary, when the reset succeeds, then the Diary is shown in its logged-in state.
11. Given a successful reset, when the user logs in with the old password, then the log-in is refused; with the new password, it succeeds.
12. Given the account is logged in on a second phone, when the password is reset on the first phone, then the second phone is logged out at its next account action.
13. Given a code requested more than 15 minutes ago, when the user enters it, then the app shows that the code is invalid or expired and the password is unchanged.
14. Given a code, when the user enters a wrong code five times and then the right one, then all six tries are refused with the same "invalid or expired" message and the password is unchanged.
15. Given two codes requested one after the other (at least a minute apart), when the user enters the first one, then it is refused; the second one works.
16. Given a code that was already used for a successful reset, when it is entered again, then it is refused.
17. Given the code step, when the user enters fewer than six digits or the new password and confirmation differ or the password is shorter than 8 characters, then "Reset password" cannot be tapped and the problem is shown at the field.
18. Given a valid code and a new password the server refuses, when the user submits, then an error is shown and the same code still works with a valid password afterwards.
19. Given the code step right after a code was sent, when the user looks at "Send new code", then it is disabled and counts down from 60 seconds; at zero it becomes available.
20. Given a code was sent less than a minute ago, when a second code is requested for the same account (for example from another phone), then the app shows the normal "code sent" message but no second email arrives.
21. Given five codes were sent to an account within 24 hours, when a sixth is requested, then the app shows the normal "code sent" message but no email arrives.
22. Given the code step, when the user taps "Change email", then the email step is shown again with the address still filled in.
23. Given many requests from one network, when the limit for account actions is exceeded, then the app says there were too many attempts and to try again later.
24. Given the phone is offline, when the user taps "Send code" or "Reset password", then the app shows the usual connection error and nothing changes.
25. Given the email provider is unreachable or its daily quota is used up, when a code is requested, then the app shows the normal "code sent" message, no email arrives, and the server log records a delivery failure without the email address.
26. Given an account with an outstanding code, when the account is deleted, then the code no longer exists and cannot reset anything.
27. Given the production server is started without email settings, when it starts, then it refuses to start and names the missing settings.
28. Given a local development server without email settings, when a code is requested for a registered address, then the code appears in the server log, marked as development only, and the address does not.
29. Given the production server, when a whole reset is carried out, then the server log contains neither the email address, nor the code, nor any password.
30. Given the reset screen in each of the four languages and in light and dark mode, when the user walks through both steps, then every text is translated and the screen follows the theme.
31. Given a screen reader, when the user goes through the reset screen, then every field, button, error and the countdown is announced with a meaningful label.
32. Given the Figma file, when the maintainer opens the Screens page, then the reset screen's email step, code step and error state are drawn in light and dark, the log-in frames show "Forgot password?", and the registration frames no longer show the warning.

## Definition of Done

- All user acceptance tests pass on Android and on iOS.
- The Figma frames were approved by the maintainer before the app screen was built.
- A real reset email was received through the email provider in at least one language, with the sender domain authenticated (SPF, DKIM, DMARC passing).
- All new texts exist in English, German, French and Italian; the translation check passes.
- The "can't be reset" warning and its text are gone in every language.
- No email address, code or password appears in the production log during a reset.
- The production server refuses to start without email settings; the development server works without them.
- The project's quality gates pass (app tests, server tests, iOS compile, Android Lint, no compiler warnings).
- No regression in registration, log-in, log-out, account deletion or the diary.
- The developer and operations documentation (server rules, screen rules, README, runbook with the provider setup, secret installation) describes the new behaviour.

## Out of Scope

- Verifying the email address at registration; an account registered with a mistyped or someone
  else's address cannot be reset.
- Changing the password while logged in.
- A confirmation email after a successful reset, or any other email (welcome, account deleted).
- HTML emails, branded templates, links in emails, open or click tracking.
- Reset links opening a web page or the app (App Links / Universal Links).
- Hiding the response-time difference between addresses with and without an account (accepted).
- Telling the user when the email could not be delivered (deliberately silent).
- Changing how registration reports an address that is already taken.

## Further Notes

- This is the first time the server words user-facing text: push messages are still worded on the
  phone, but an email has to be written by the server. The four email texts therefore live on the
  server and are not covered by the app's translation check; a server test guards them instead.
- The free tier (300 emails per day at the time of writing) is far above the expected volume; the
  limits per network address and per account protect it. Check the provider's current terms before
  signing up.
- The sender domain's DNS records (SPF, DKIM, DMARC) are set by hand at the domain registrar; the
  handover lists this for the reviewer.
- The time it takes to answer "send me a code" can differ between addresses with and without an
  account (an email is sent only for the former). This is accepted, alongside the existing fact that
  registration reveals a taken address.

---

## Technical Annex
> Written against codebase as of: 2026-12-06

### Architectural Decisions

**Email provider and transport**
- Brevo, reached over plain SMTP (`smtp-relay.brevo.com:587`, STARTTLS required, no plaintext
  fallback). No vendor SDK or HTTP API, so switching provider (Mailjet, Postmark, Hostpoint) is
  configuration only. Brevo's open and click tracking stays off.
- Library: Eclipse Angus Mail (Jakarta Mail implementation), added to `gradle/libs.versions.toml`.
- Sender `PollenInfo <noreply@polleninfo.ch>`.

**Server: `account` package additions** (packages follow `server/CLAUDE.md`: `account/{domain,store,model}`; a new `email/` package for the sender)

- `email/EmailSender.kt`
  ```kotlin
  interface EmailSender { suspend fun send(to: String, message: EmailMessage) }   // throws on failure
  data class EmailMessage(val subject: String, val body: String)                   // toString omits body
  ```
  - `SmtpEmailSender(config: SmtpConfig)`: Angus Mail session, `mail.smtp.starttls.required=true`,
    connection and read timeouts (e.g. 10 s), runs on `Dispatchers.IO`, plain text UTF-8.
  - `LoggingEmailSender`: development only; logs at `INFO` a line clearly marked
    "development only" containing the **code** (via the message body) but **never the address**.
  - `Application.emailSender(config)` wiring, modelled on `alarm/push/PushWiring.kt`
    (`pushSender(config)`): `SmtpConfig` present → `SmtpEmailSender`; absent (development only) →
    `LoggingEmailSender` with a startup warning.
- `account/domain/ResetEmailTemplates.kt` (pure): `render(language: String?, code: String): EmailMessage`.
  Templates `server/src/main/resources/email/password-reset_{en,de,fr,it}.txt` (first line subject,
  rest body; placeholder for the code and the validity in minutes). Unknown, missing or blank
  language → `en`. Subject contains the code ("Your PollenInfo code: 483920"); body: code, valid
  15 minutes, "if you didn't ask for this, ignore this email; your password stays the same"; no links.
- `account/domain/PasswordResetService.kt` (**the deep module**): holds all rules; routes stay thin.
  ```kotlin
  class PasswordResetService(
      users: UserStore, sessions: SessionStore, resets: PasswordResetStore,
      hasher: PasswordHasher, email: EmailSender, templates: ResetEmailTemplates,
      clock: Clock, random: SecureRandom = SecureRandom(),
  ) {
      suspend fun request(email: String, language: String?)          // always returns; never reveals
      suspend fun confirm(email: String, code: String, newPassword: String): ConfirmResult
  }
  sealed interface ConfirmResult {
      data class Reset(val token: SessionToken) : ConfirmResult
      data class InvalidPassword(val message: String) : ConfirmResult   // attempt not consumed
      data object InvalidCode : ConfirmResult                           // wrong, expired, burned, none, unknown email
  }
  ```
  - Constants: `RESET_CODE_TTL = 15.minutes` (exactly 15 min still valid), `MAX_RESET_ATTEMPTS = 5`,
    `RESET_RESEND_INTERVAL = 60.seconds` (a request exactly 60 s after the last send is allowed),
    `MAX_RESET_EMAILS_PER_DAY = 5` over a rolling 24 h (a send counts while less than 24 h old).
  - `request`: normalise with `AccountValidation.normalizeEmail`; unknown/invalid email → return.
    Over a per-account limit → return without a new code (the previous code stays valid). Otherwise
    generate a code (`random.nextInt(1_000_000)`, zero-padded to 6 digits), store its hash
    (SHA-256 over user id and code, compared with `MessageDigest.isEqual`) with `expires_at = now + TTL`
    and `failed_attempts = 0`, **replacing** any previous code, record the send, then send the email
    **synchronously in the request**. A send exception is caught and logged (`warn`, no address, no
    code) and the code stays stored; the result is the same.
  - `confirm`: first validate `newPassword` with `AccountValidation`'s password rules
    (8–128 code points, never trimmed) → `InvalidPassword` without touching the code. Then look up
    the account and its current code; none / expired / burned / unknown email → `InvalidCode`.
    Wrong code → increment `failed_attempts` atomically; when it reaches `MAX_RESET_ATTEMPTS` the code
    is deleted (burned) → `InvalidCode`. A code that is not 6 digits counts as a wrong one. Correct
    code → hash the new password with Argon2id on `Dispatchers.Default`; in **one transaction** set
    `users.password_hash`, delete **all** the user's sessions, delete the code; then
    `sessions.create(userId, now)` → `Reset(token)`.
- `account/store/PasswordResetStore.kt` (interface + `ExposedPasswordResetStore`), tables mirrored
  in `AccountTables.kt`. The "change password + end sessions + delete code" step needs one transaction
  across `users`, `sessions` and `password_reset_codes`; put it on the reset store (or on
  `UserStore`, e.g. `resetPassword(userId, newHash)`), decided at task time.
  - Methods (indicative): `issue(userId, codeHash, expiresAt, now)` (upsert + send record),
    `current(userId): StoredResetCode?`, `recordFailure(userId): Int` (`UPDATE … SET failed_attempts =
    failed_attempts + 1 … RETURNING`, so parallel tries cannot pass the cap), `delete(userId)`,
    `sendsSince(userId, since): List<Instant>` (or last-send + count), `pruneExpired(now): Int`.
- Migration `V3__password_reset.sql` (use the `add-migration` skill; `V1`/`V2` are frozen):
  ```sql
  CREATE TABLE password_reset_codes (
      user_id         uuid        PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE, -- one live code per account
      code_hash       bytea       NOT NULL,     -- SHA-256 over user id and code, never the code
      expires_at      timestamptz NOT NULL,
      failed_attempts integer     NOT NULL DEFAULT 0,
      created_at      timestamptz NOT NULL
  );
  CREATE TABLE password_reset_sends (           -- per-account email limits (60 s, 5 per 24 h)
      user_id   uuid        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
      sent_at   timestamptz NOT NULL
  );
  CREATE INDEX password_reset_sends_user ON password_reset_sends(user_id, sent_at);
  ```
  Privileges for `polleninfo_app` come through the owner's default privileges as for V2.
- `AlarmScheduler`: next to `pruneExpiredSessions`, a daily prune deleting expired codes and sends
  older than 24 h (same error handling as the session prune).
- `account/model/AccountDtos.kt`: `PasswordResetRequestDto(email, language: String? = null)`,
  `PasswordResetConfirmDto(email, code, newPassword)`, both with `toString()` that prints nothing.
- Routes (inside the existing `route("/users") { rateLimit(ACCOUNT_LIMIT) { … } }`, sharing the
  register/login bucket per address):

  | Method | Path | Body | Responses |
  | --- | --- | --- | --- |
  | POST | `/users/password-reset` | `{email, language?}` | `202` (empty) always; `400` malformed body only; `429` rate limit |
  | POST | `/users/password-reset/confirm` | `{email, code, newPassword}` | `201 {sessionToken}`; `400 {error}` invalid password (message from validation); `400 {error: "Invalid or expired code"}`; `429` |

  Emails travel only in bodies. `accountRoutes` gains a `PasswordResetService` parameter (or a
  separate `passwordResetRoutes(service)` composed in `configureAccountRouting`).
- `ServerConfig`: new `smtp: SmtpConfig?`, loaded like `FCM_CREDENTIALS`:

  | Variable | Development | Production |
  | --- | --- | --- |
  | `SMTP_HOST` | unset → `LoggingEmailSender` | required |
  | `SMTP_PORT` | `587` | optional, whole number, default `587` |
  | `SMTP_USER` | required if `SMTP_HOST` set | required |
  | `SMTP_PASSWORD_FILE` | required if `SMTP_HOST` set; readable, non-empty (trimmed) | required, readable, non-empty |
  | `MAIL_FROM` | `noreply@polleninfo.ch` | optional, same default |

  A configured but unreadable password file fails in development too. `SmtpConfig.toString()` omits
  the password.
- Deployment: `deploy/compose.yaml` passes the `SMTP_*` variables and mounts the secret file
  `/opt/polleninfo/secrets/smtp_password` (uid 10001, mode `0400`); `install-secrets.sh` and
  `.env.example` get the entries; `deploy/README.md` gets a "Brevo setup" section (account, sender
  domain `polleninfo.ch`, SPF/DKIM/DMARC records at Hostpoint, SMTP key into the secret file). The
  server needs outbound TCP 587 (it already reaches FCM).

**App (`:composeApp`)**
- `core/session/data/remote/AccountApiService.kt`: `requestPasswordReset(email, language)` →
  `POST /users/password-reset` (`429` → `TooManyAttemptsException`); `resetPassword(email, code,
  newPassword): SessionResponseDto` → `POST /users/password-reset/confirm` (`400` with the code error →
  new `InvalidResetCodeException` in `SessionFailures.kt`, `429` → `TooManyAttemptsException`).
  New request DTOs in `core/session/data/remote/dto/AccountDtos.kt` (no field printing).
- `SessionRepository`: `requestPasswordReset(email): Result<Unit>` and
  `resetPassword(email, code, newPassword): Result<Unit>`; on success the session is stored exactly
  as after `login`. The repository resolves the language sent: `LanguageRepository`'s `AppLanguage`;
  `SYSTEM` → the language the UI actually shows (device language if de/fr/it, else `en`).
  `toSessionAppError()` maps `InvalidResetCodeException` to a new or existing `AppError` with its own
  text.
- New feature package `feature/passwordreset/` (`add-feature-slice` skill), presentation and domain:
  - `ResetPasswordFormState` (pure, like `AccountFormState`): `step: EMAIL | CODE`, `email`, `code`,
    `password`, `confirmation`, visibility flags; `isCodeComplete` (exactly 6 ASCII digits),
    `passwordTooShort/TooLong` (reuse `MIN_PASSWORD_LENGTH`/`MAX_PASSWORD_LENGTH`), `passwordsMismatch`,
    `canSendCode` (plausible email), `canReset`; `toString()` prints only the step.
  - `ResetPasswordViewModel(initialEmail, sessionRepository, credentialStore, clock/time source)`:
    `sendCode()`, `resendCode()`, `changeEmail()`, `reset()`; resend countdown of 60 s from the last
    accepted request (UI state exposes remaining seconds); error as `AppError`; on success
    `CredentialStore.save(email, newPassword)` then `ResetPasswordEvent.Done` once.
  - `ResetPasswordScreen`: `MeadowTextField` for email and code (number keyboard, one-time-code
    content type on both platforms), `PasswordField`s, red error `Banner` (live region), primary
    buttons, "Send new code" with countdown, "Change email".
  - `Screen.ResetPassword(val email: String? = null)` in `navigation/Screen.kt`, not a tab (no bottom
    bar); `AppNavigation` on `Done` pops back past `Screen.Account` (inclusive).
- `feature/account`: "Forgot password?" text button under the password field in `LOGIN` mode only,
  passing the typed email; `AccountScreen` gains an `onForgotPassword(email)` callback. Remove the
  `account_no_recovery` banner from `RegisterFields` and the string from all four `strings.xml`.
- New strings (en/de/fr/it, `checkTranslations`): button "Forgot password?", reset screen title,
  email step intro, "Send code", neutral sent message (with address and 15 minutes), code label,
  new password / confirmation labels, "Reset password", "Send new code" + countdown wording,
  "Change email", invalid/expired code error.

**Figma** (file `naeELzkiFSdMuXsnmZVKnW`, page "Screens", light row y=0, dark row y=1012)
- New frames "Reset password · Email · Light/Dark", "Reset password · Code · Light/Dark",
  "Reset password · Error · Light"; existing log-in frames get "Forgot password?", registration
  frames lose the no-recovery banner. Built from existing components and the Light/Dark colour
  collections only. First task; the app UI task waits for the maintainer's approval.

**Documentation to update**
- `server/CLAUDE.md`: REST API table (two routes), abuse protection (shared `ACCOUNT_LIMIT`, silent
  per-account limits), Accounts (reset rules, constants), Accepted limitations → "no email
  verification; the reset request's timing may reveal an account", Persistence (new tables),
  Configuration table (`SMTP_*`, `MAIL_FROM`), the note that email wording lives on the server.
- `.claude/rules/screens.md`: Account (forgot button, banner gone), new "Reset password" entry.
- `CLAUDE.md` core rules only if needed (push stays data-only; email is the documented exception).
- `README.md` features; `deploy/README.md` Brevo setup and secrets.

### Automated Testing Decisions

- Good tests check external behaviour through public interfaces: what a route answers, what the
  service decides and what it sends, what the store returns. Not private helpers or SQL text. Test
  names are backtick sentences without commas; hand-written fakes, no mocking framework; time through
  `MutableClock`, no sleeping; boundaries pinned from both sides (`SpeciesThresholdsTest` model).
- **`PasswordResetService`** (unit, hand-written `FakePasswordResetStore`/fake stores,
  `FakeEmailSender` recording messages, `cheapHasher()`, `MutableClock`, seeded random): unknown email
  sends nothing; a request sends one email in the requested language with the code; a new request
  replaces the old code; 15 min valid / 15 min + 1 s invalid; 4 wrong then right succeeds, 5 wrong
  then right fails; used code fails; invalid password doesn't consume an attempt; success ends all
  sessions and returns a working new session; 59 s vs 60 s resend; 5th vs 6th email in 24 h and the
  window sliding; a throwing sender still returns normally and keeps the code.
- **`ExposedPasswordResetStore`** (database, `TestPostgres.cleanDatabase()`, helpers in
  `AlarmFixtures.kt` style): issue/replace, atomic failure counting, delete, prune boundaries, cascade
  on account deletion. `MigrationTest` covers V3. Prior art: `ExposedAccountStoresTest`.
- **`ResetEmailTemplates`** (unit): each of en/de/fr/it renders with the code in subject and body and
  no unresolved placeholder; unknown/missing language → English.
- **`ServerConfig`** (unit, `ServerConfigTest`): SMTP unset in development → no SMTP config; unset in
  production → problem listed; unreadable password file → problem in both environments; port
  default and invalid port; `toString` hides the password.
- **Routes** (`testApplication` with `configureSerialization(); configureSecurity();
  configureRouting(own collaborators)`, prior art `AccountRoutesTest`): request always `202` for known
  and unknown emails; malformed bodies `400`; confirm `201` with a token that authenticates, `400`
  codes and messages; shared `ACCOUNT_LIMIT` bucket with login → `429`.
- **`PasswordResetFlowLoggingTest`** (prior art `AccountFlowLoggingTest`): a full request + confirm
  in production mode logs no email, code, password or token.
- **`SmtpEmailSender`**: no automated test (thin adapter); verified once by hand through Brevo.
- **App repository** (`commonTest`, real `HttpClient` on `MockEngine` via `createHttpClient(engine)`,
  prior art the existing session repository tests): request body incl. language, `202` success,
  `429` mapping, confirm `201` stores the session, `400` → `InvalidResetCodeException`, network errors.
- **`ResetPasswordFormState`** (unit): digit-only 6-character code, password bounds pinned on both
  sides, mismatch, `canSendCode`/`canReset`.
- **`ResetPasswordViewModel`** (`StandardTestDispatcher`, `advanceUntilIdle`, fake gates for
  in-flight states, prior art `AccountViewModel` tests): pre-filled email, step change after send,
  countdown 60 → 0 enabling resend, change email, error states, success saves credentials and emits
  `Done` once.
- **`AccountViewModel`/screen**: existing tests keep passing; the banner removal and the button are
  checked visually (`verify-acceptance`).
