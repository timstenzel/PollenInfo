# App Store names as saved in App Store Connect

## Context

Saving the German, French and Italian localizations of *App Information* in App Store Connect failed
with "The app name you entered is already being used" for every name tried, even nonsense names.
After a page reload the localizations saved, with the names the maintainer had entered last:
German "PollenInfo - Schweiz", French "PollenInfo - Suisse" (plain hyphen, single spaces), English
and Italian "PollenInfo". The maintainer keeps these. The repository still says "PollenInfo" for
every locale, so the next update would paste names the console does not hold. Also, the version
page's *App Previews and Screenshots* tab only appears when the browser window is wide.

## Requirements

1. `store/listing/<locale>/apple/name.txt` holds exactly the saved name: en-US "PollenInfo",
   de-DE "PollenInfo - Schweiz", fr-FR "PollenInfo - Suisse", it-IT "PollenInfo".
2. `ListingTest` pins these four names per locale (as it pins the Play titles); `store/README.md`
   states them.
3. `deploy/README.md`, "Publishing to the App Store", says that a localized name refused as
   "already being used" saved after reloading the page, and that the *App Previews and
   Screenshots* tab needs a wide browser window.

## Out of scope

- Renaming the app on the phone (stays "PollenInfo") or the Play titles.
