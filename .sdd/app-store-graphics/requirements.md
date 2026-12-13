# App Store graphics for the October 2026 product page

## Context

Since October 2026, App Store Connect's version page asks for the iPhone screenshots in the
**iPhone with Dynamic Island (medium display)** slot (iPhone 6.1" and 6.3"; accepted sizes
1179 × 2556 and 1206 × 2622, portrait or landscape). Our 6.9-inch set (1320 × 2868) uploads only
to the large-display slot (*View All Sizes in Media Manager*) and is not offered for the medium
slot. Product Page Information also gained two optional images under *Header and Search Results*:
a **header** (5244 × 2950 or 3840 × 1646) and a **search results** image (5244 × 2950,
3840 × 2560 or 1920 × 1280).

## Requirements

1. The App Store screenshots in `store/graphics/apple/<locale>/` are 1206 × 2622 (the 6.3-inch
   size), PNG without alpha, ≤ 8 MB — they replace the 1320 × 2868 set. The five screens and
   their order stay.
2. Every locale has a header image `store/graphics/apple/<locale>/header.png`, 3840 × 1646, and a
   search-results image `store/graphics/apple/<locale>/search-results.png`, 1920 × 1280, PNG
   without alpha, ≤ 8 MB.
3. The header shows the Meadow background with three devices (All stations, Home, Diary — Home in
   the middle, raised) and no text of its own, so it does not compete with the app name the store
   lays over it. The search-results image shows the app icon and the wordmark "PollenInfo" on the
   left and two devices (Home, All stations) on the right. The devices show the locale's captures.
4. The Figma redesign file's **Store** page is the source: the component
   `Store shot / App Store` is 1206 × 2622; a component `Store device` (device outline, `Screen`
   image fill) is used by the frames `apple/<locale>/header` and `apple/<locale>/search-results`
   in each `App Store · <locale>` section, each with an export setting PNG at 1×.
5. `GraphicsTest` checks every new and changed file (size, PNG, no alpha, cap);
   `flattenGraphics` already covers `apple/**`.
6. `store/README.md` and `deploy/README.md` ("Publishing to the App Store", step 6) name the
   medium-display slot and the *Header and Search Results* tab with their files.

## Out of scope

- iPhone Duo screenshots (not required before 2027) and iPad screenshots (the app is iPhone only).
- The 5244 × 2950 variants of the header and search-results image.
