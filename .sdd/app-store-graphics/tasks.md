## Task [01-medium-display-screenshots]

Replace the App Store screenshots with the 6.3-inch size the medium-display slot accepts.

### Implementation steps

- [x] In Figma (Store page), rescale `Store shot / App Store` to 1206 × 2622 and re-space the four `App Store · <locale>` sections
- [x] Replace `store/graphics/apple/<locale>/01-home.png` … `05-alarm-editor.png` with the 1206 × 2622 set (no alpha, no colour profile)
- [x] `GraphicsRules`: App Store screenshots 1206 × 2622
- [x] `store/README.md` and `deploy/README.md`: the medium-display slot and the new size

### Acceptance criteria

- [x] All 20 App Store screenshots are 1206 × 2622 PNG without alpha *(`GraphicsTest`; uploaded to the medium-display slot in App Store Connect by the maintainer, 2026-12-13)*
- [x] `./gradlew :store:check` passes

### Quality gates

- [x] `./gradlew :store:check` passes

## Task [02-header-and-search-results]

Add the App Store product page's header and search-results images for every locale.

### Implementation steps

- [x] In Figma, a `Store device` component and, per `App Store · <locale>` section, the frames `apple/<locale>/header` (3840 × 1646) and `apple/<locale>/search-results` (1920 × 1280), export PNG 1×
- [x] Export them into `store/graphics/apple/<locale>/` and flatten them (`flattenGraphics`)
- [x] `GraphicsRules`: `header.png` 3840 × 1646 and `search-results.png` 1920 × 1280 per locale, opaque, ≤ 8 MB; `GraphicsTest` counts them
- [x] `store/README.md` (graphics table, Figma source, export) and `deploy/README.md` step 6: the *Header and Search Results* tab

### Acceptance criteria

- [x] Each locale has `header.png` (3840 × 1646) and `search-results.png` (1920 × 1280), PNG without alpha, showing that locale's captures *(`GraphicsTest`; each locale's render checked by eye — all eight files differ, it-IT shows "Tutte le stazioni", "Alto", "Diario")*
- [x] `./gradlew :store:check` passes

### Quality gates

- [x] `./gradlew :store:check` passes
