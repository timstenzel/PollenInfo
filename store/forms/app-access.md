# App access (Google Play) and sign-in information (App Store)

The Diary needs an account; everything else (Home, All stations, Alarms, Settings) works without
one. The stores' reviewers get a **review account** in production.

- **Username:** `app.dev.t3s+review@gmail.com` (registered through the real app in production; the
  maintainer answers the diary on a few days before the first submission, so the chart is not
  empty).
- **Password:** *(only in the maintainer's password manager and typed into the two consoles —
  never written in this repository)*

If the password is changed, change it in both consoles too. If a reviewer deletes the account, the
maintainer registers it again with the same address before the next submission.

## Google Play: App access

Play Console → *Policy* → *App content* → *App access*.

| Field | Answer |
| --- | --- |
| Access | **All or some functionality in my app is restricted** |
| Instruction name | `Diary (needs an account)` |
| Username, email address or phone number | `app.dev.t3s+review@gmail.com` |
| Password | *(from the password manager)* |
| Does accessing the app require any other information? | **No** |
| Any other instructions | Paste the "Google Play" section of `review/reviewer-notes.md` |
| Allow Android to use the credentials for performance and app compatibility testing | **Yes** |

## App Store: App Review Information

App Store Connect → the app → the version → *App Review Information*.

| Field | Answer |
| --- | --- |
| Sign-in required | **Yes** |
| User name | `app.dev.t3s+review@gmail.com` |
| Password | *(from the password manager)* |
| Contact information | The maintainer's first and last name, phone number (only in the console), email `app.dev.t3s@gmail.com` |
| Notes | Paste the "App Store" section of `review/reviewer-notes.md` |
| Attachment | None |
