## Task [01-medium-display-screenshots]

Replace the App Store screenshots with the 6.3-inch size the medium-display slot accepts.

### Implementation steps

- [ ] In Figma (Store page), rescale `Store shot / App Store` to 1206 × 2622 and re-space the four `App Store · <locale>` sections
- [ ] Replace `store/graphics/apple/<locale>/01-home.png` … `05-alarm-editor.png` with the 1206 × 2622 set (no alpha, no colour profile)
- [ ] `GraphicsRules`: App Store screenshots 1206 × 2622
- [ ] `store/README.md` and `deploy/README.md`: the medium-display slot and the new size

### Acceptance criteria

- [ ] All 20 App Store screenshots are 1206 × 2622 PNG without alpha
- [ ] `./gradlew :store:check` passes

### Quality gates

- [ ] `./gradlew :store:check` passes

## Task [02-header-and-search-results]

Add the App Store product page's header and search-results images for every locale.

### Implementation steps

- [ ] In Figma, a `Store device` component and, per `App Store · <locale>` section, the frames `apple/<locale>/header` (3840 × 1646) and `apple/<locale>/search-results` (1920 × 1280), export PNG 1×
- [ ] Export them into `store/graphics/apple/<locale>/` and flatten them (`flattenGraphics`)
- [ ] `GraphicsRules`: `header.png` 3840 × 1646 and `search-results.png` 1920 × 1280 per locale, opaque, ≤ 8 MB
- [ ] `store/README.md` (graphics table, Figma source, export) and `deploy/README.md` step 6: the *Header and Search Results* tab

### Acceptance criteria

- [ ] Each locale has `header.png` (3840 × 1646) and `search-results.png` (1920 × 1280), PNG without alpha, showing that locale's captures
- [ ] `./gradlew :store:check` passes

### Quality gates

- [ ] `./gradlew :store:check` passes
