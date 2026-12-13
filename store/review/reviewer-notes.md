# Notes for the stores' reviewers

Paste the section of the store into its notes field: Google Play → *App access* → "Any other
instructions"; App Store → *App Review Information* → "Notes". The login details go into the
consoles' own fields (`forms/app-access.md`); no password is written here or in the notes.

## Google Play

```text
PollenInfo shows the pollen measurements of MeteoSwiss's 15 stations in Switzerland. No account is needed for Home, All stations, Alarms and Settings; only the Diary needs one (use the review account from the login fields).

Readings "None": outside the pollen season (roughly August to January) nothing is flowering, so every station really reads "None". This is the live data, not an error. Each reading shows the time it was measured.

Alarms work without an account. To receive a test notification: Alarms > Create alarm > "Daily report", choose a station, keep the minimum level at "Any", set a time two minutes from now (Swiss time) on today's weekday, save. The report arrives at that time (allow notifications when asked). A "Threshold alert" only fires when a pollen type reaches the chosen level, which does not happen in winter.

Diary: log in with the review account (Settings > Account). The Diary shows the answers drawn against the pollen levels; "Week", "Month" and "Year" switch the range. Answers are given on Home, in the card "How do you feel today?": one answer per day, so the card does not show again once today is answered.

Privacy policy: Settings > Privacy > "Privacy policy", and on the account registration form. Account deletion: Settings > Account > "Delete your account and diary" in the app, or https://polleninfo.ch/en/delete-account/ on the web.

Location: "Use my location" is optional; the nearest station is found on the phone and the location is never sent anywhere.

Contact: app.dev.t3s@gmail.com
```

## App Store

```text
PollenInfo shows the pollen measurements of MeteoSwiss's 15 stations in Switzerland. No account is needed for Home, All stations, Alarms and Settings; only the Diary needs one (use the review account from the sign-in fields).

Readings "None": outside the pollen season (roughly August to January) nothing is flowering, so every station really reads "None". This is the live data, not an error. Each reading shows the time it was measured.

Alarms work without an account. To receive a test notification: Alarms > Create alarm > "Daily report", choose a station, keep the minimum level at "Any", set a time two minutes from now (Swiss time) on today's weekday, save. The report arrives at that time (allow notifications when asked). A "Threshold alert" only fires when a pollen type reaches the chosen level, which does not happen in winter.

Diary: log in with the review account (Settings > Account). The Diary shows the answers drawn against the pollen levels; "Week", "Month" and "Year" switch the range. Answers are given on Home, in the card "How do you feel today?": one answer per day, so the card does not show again once today is answered.

Privacy policy: Settings > Privacy > "Privacy policy", and on the account registration form. Account deletion (Guideline 5.1.1(v)): Settings > Account > "Delete your account and diary" in the app, or https://polleninfo.ch/en/delete-account/ on the web.

Location: "Use my location" is optional; the nearest station is found on the iPhone and the location is never sent anywhere.

Encryption: the app uses only HTTPS (exempt); ITSAppUsesNonExemptEncryption is false.

Contact: app.dev.t3s@gmail.com
```
