# Google Play: Data safety

Play Console → the app → *Policy* → *App content* → *Data safety*. Answer exactly as below, every
release, unless the app's data changes — then change the privacy policy
(`web/src/site/<lang>/privacy/`, new version) and this file in the same pull request.

The answers follow the agreed declaration (`.sdd/store-release/requirements.md`, "Data-collection
declaration") and the privacy policy version 1.0 (effective 2026-12-14). Google's terms: data is
**collected** when it leaves the phone; sending it to a processor that works on the app's behalf
(Firebase, Brevo, the hosting provider) is **not sharing**.

## Data collection and security

| Question | Answer | Why |
| --- | --- | --- |
| Does your app collect or share any of the required user data types? | **Yes** | Account email, diary answers, alarm settings, device identifiers, crash reports |
| Is all of the user data collected by your app encrypted in transit? | **Yes** | The app talks to `api.polleninfo.ch` over HTTPS only; Firebase and Brevo use TLS |
| Which of the following methods of account creation does your app support? | **Username and password** | Email address and password, in the app |
| Delete account URL | `https://polleninfo.ch/en/delete-account/` | The web page explains deleting in the app and by email |
| Do you provide a way for users to request that some or all of their data is deleted, without requiring them to delete their account? | **Yes** | Alarms are deleted in the app (and with them the installation's alarm data); crash reports can be switched off |
| Has your app successfully completed an independent security review (MASA)? | **No** | |

## Data types

Every type below: **collected: yes**, **shared: no**, **processed ephemerally: no**.

| Category → type | Required or optional | Purposes | Privacy policy section |
| --- | --- | --- | --- |
| Personal info → **Email address** | Optional (only for an account, which only the diary needs) | **Account management** | "Account", "Password reset" |
| Health and fitness → **Health info** | Optional (the diary, with explicit consent) | **App functionality** | "Diary" |
| App activity → **Other user-generated content** | Optional (only with alarms) | **App functionality** | "Alarms" (station, pollen types, level, days, times) |
| Device or other IDs → **Device or other IDs** | Optional (only with alarms) | **App functionality** | "Alarms" (installation key hash, Firebase Installation ID as push address) |
| App info and performance → **Crash logs** | Optional (Settings → Privacy → "Send crash reports") | **Analytics** (app stability) | "Crash reports" |
| App info and performance → **Diagnostics** | Optional (same switch) | **Analytics** (app stability) | "Crash reports" (device model, OS and app version) |

## Not collected

Answer **not collected** for every other type, in particular:

- **Location** (approximate and precise): "Use my location" finds the nearest station on the phone;
  the location never leaves it (privacy policy, "Your location"). The IP address is used only in the
  server's memory for rate limiting and is never stored or logged.
- Personal info other than the email address (name, user IDs, address, phone number, …), financial
  info, messages, photos and videos, audio, files and docs, calendar, contacts, web browsing, app
  interactions, in-app search history, installed apps.

Nothing is used for advertising, marketing, fraud prevention or personalisation; there is no
advertising ID (the release manifest has no `AD_ID` permission).
