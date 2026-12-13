## Task [01-saved-names]

Make the App Store names in the repository match App Store Connect, and record the console's quirks.

### Implementation steps

- [ ] `store/listing/de-DE/apple/name.txt` "PollenInfo - Schweiz", `fr-FR/apple/name.txt` "PollenInfo - Suisse"
- [ ] `ListingTest`: pin the App Store name per locale
- [ ] `store/README.md`: the App Store names per locale
- [ ] `deploy/README.md` ("Publishing to the App Store"): the reload when a localized name is refused, and the wide window for *App Previews and Screenshots*

### Acceptance criteria

- [ ] The four `apple/name.txt` files hold the names saved in App Store Connect
- [ ] `ListingTest` fails on any other name

### Quality gates

- [ ] `./gradlew :store:check` passes
