# App Store: App Privacy

App Store Connect → the app → *App Privacy*. Answer exactly as below, every release, unless the
app's data changes — then change the privacy policy (`web/src/site/<lang>/privacy/`, new version)
and this file in the same pull request. "iPhone: crash reporting" in `deploy/README.md` points here
for the crash-data part of the label.

The answers follow the agreed declaration (`.sdd/store-release/requirements.md`, "Data-collection
declaration") and the privacy policy version 1.0 (effective 2026-12-14).

## Settings

| Question | Answer |
| --- | --- |
| Privacy Policy URL | `https://polleninfo.ch/en/privacy/` (per localization: `https://polleninfo.ch/de/privacy/`, `…/fr/privacy/`, `…/it/privacy/`) |
| User Privacy Choices URL (optional) | `https://polleninfo.ch/en/delete-account/` |
| Do you or your third-party partners collect data from this app? | **Yes, we collect data from this app** |

## Data types

Select exactly these six. For each: **used for tracking: no**.

| Category → type | Purposes | Linked to the user's identity | Privacy policy section |
| --- | --- | --- | --- |
| Contact Info → **Email Address** | **App Functionality** | **Yes** (it is the account) | "Account", "Password reset" |
| Health & Fitness → **Health** | **App Functionality** | **Yes** (diary answers live in the account) | "Diary" |
| User Content → **Other User Content** | **App Functionality** | **No** (alarm settings belong to the anonymous installation) | "Alarms" |
| Identifiers → **Device ID** | **App Functionality** | **No** (installation key hash and Firebase Installation ID, never joined to an account) | "Alarms" |
| Diagnostics → **Crash Data** | **App Functionality** | **No** | "Crash reports" |
| Diagnostics → **Other Diagnostic Data** | **App Functionality** | **No** (device model, OS and app version with a crash) | "Crash reports" |

Not collected (leave unselected): Location (it stays on the phone — privacy policy, "Your
location"), Name, Phone Number, Physical Address, Other Contact Info, Fitness, Financial Info,
Sensitive Info, Contacts, Emails or Text Messages, Photos or Videos, Audio Data, Gameplay Content,
Customer Support, Browsing History, Search History, User ID, Purchases, Product Interaction,
Advertising Data, Other Usage Data, Performance Data, Other Data Types.

No data is used for Third-Party Advertising, Developer's Advertising or Marketing, Analytics,
Product Personalization or Other Purposes.

## Kept in step

- The app's own privacy manifest (`iosApp/iosApp/PrivacyInfo.xcprivacy`) declares Crash Data with
  the same answers; the Firebase packages' manifests declare the Device ID and Other Diagnostic
  Data. The label above is the full picture users see.
