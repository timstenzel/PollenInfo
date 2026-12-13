## Task [01-saved-names]

Make the App Store names in the repository match App Store Connect, and record the console's quirks.

### Implementation steps

- [x] `store/listing/de-DE/apple/name.txt` "PollenInfo - Schweiz", `fr-FR/apple/name.txt` "PollenInfo - Suisse"
- [x] `ListingTest`: pin the App Store name per locale
- [x] `store/README.md`: the App Store names per locale
- [x] `deploy/README.md` ("Publishing to the App Store"): the reload when a localized name is refused, and the wide window for *App Previews and Screenshots*

### Acceptance criteria

- [x] The four `apple/name.txt` files hold the names saved in App Store Connect *(as reported by the maintainer: single space, plain hyphen)*
- [x] `ListingTest` fails on any other name *(de-DE set to "PollenInfo": fails with `de-DE: "PollenInfo", expected "PollenInfo - Schweiz"`; restored)*

### Quality gates

- [x] `./gradlew :store:check` passes
