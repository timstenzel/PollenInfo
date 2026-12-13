# `:web` — the website polleninfo.ch

Loaded when working in `web/`. The root `CLAUDE.md` holds the core rules, commands and git
workflow; serving and deploying are in `deploy/README.md`, "The website".

## What it is

- Hand-written HTML and one stylesheet in `src/site/`, **served as they are** — no build step, no
  generator, no framework. Caddy serves the folder (`deploy/caddy/Caddyfile`, second site block,
  mounted read-only at `/srv/site`); `deploy/deploy.sh` copies it to the server.
- The module is Kotlin/JVM with **no main code**: only the tests in `src/test/kotlin` that check
  the site (`./gradlew :web:check`, CI gate `web-check` in `.github/workflows/web.yml`). Later it
  becomes the browser host of a web version of the app; nothing of that yet.

```
src/site/
├── index.html        fallback for a client that does not follow the redirect on "/"
├── 404.html          English, served for every unknown path — links only root-absolute
├── css/site.css      the Meadow palette (light + dark via prefers-color-scheme)
├── fonts/            exact copies of :theme's composeResources/font/ (TTF + OFL texts)
├── img/              app icon, official store badges per language (local copies)
└── {en,de,fr,it}/    the same pages in each language:
    ├── index.html                 landing page
    ├── privacy/index.html         privacy policy (version + effective date)
    ├── delete-account/index.html  deleting an account, in the app or by email
    └── support/index.html         contact address, what to include, common questions
```

## Rules (each checked by `SiteTest`, shown to bite by `SiteRulesTest`)

- **Nothing runs, nothing from elsewhere:** no `<script>`, `<style>`, `<iframe>`, `<object>`,
  `<embed>`, `<noscript>`, no inline event handler, no `style` attribute, no `javascript:`. Every
  absolute address is `https:` to a host on `ALLOWED_HOSTS` (`SiteRules.kt`) or to `polleninfo.ch`
  itself (then it must resolve like an internal link); `mailto:` only to `app.dev.t3s@gmail.com`.
  No cookies, no analytics, no external fonts or images. The Content-Security-Policy in the
  Caddyfile enforces the same in the browser — a rule broken here would break the page there.
  Store badge SVGs use `fill` attributes, not `style` (the policy blocks inline styles in them too).
  Adding a host: extend `ALLOWED_HOSTS` with a comment saying why (today: the stores, MeteoSwiss,
  the FDPIC and the privacy pages of the processors the policy names).
- **Four languages in step:** every page exists in `en`, `de`, `fr` and `it` (same relative path).
  Every page: `<html lang>` = its folder (root pages `en`), a non-blank `<title>`, a
  `<meta name="description">`, a viewport. Every language page: `<link rel="alternate" hreflang>`
  for the four languages plus `x-default` (→ `en`), absolute `https://polleninfo.ch/…` addresses to
  the same page, and a language switch (`nav.lang-switch`, one `a[hreflang]` per language, the
  current one `aria-current="page"`) leading to the same page in each language.
- **A language page links only into its own language** — except links carrying the other
  language's `hreflang` (switch, alternates). Never link a language page to `/` (it redirects by
  `Accept-Language` and may change the language).
- **Every language page links its language's privacy, deletion and support pages** (the footer's
  `nav.footer-links`); the privacy policy also links the deletion page. The app links
  `/<lang>/privacy/`, so these addresses never move.
- **The privacy policy is one policy in four languages:** exactly one element per privacy page
  carries `data-version` and `data-effective` (ISO date) and shows the version in its text. **Any
  change to a privacy policy's content raises the version and the effective date in all four
  languages at once** (minor version for a clarification, major for a new kind of data, purpose or
  processor), and the four texts change together. The checks refuse four pages that differ. Every
  fact in it is taken from the code (retention from `server/CLAUDE.md` and the stores'
  constants, crash reports from `.claude/rules/push-and-crash.md`): when one of those changes, the
  policy changes in the same pull request. The English text is the reference; the maintainer
  approves it before it is translated.
- **Every internal `href`/`src` and every `url()` in the stylesheet resolves** to a file in
  `src/site/` (`/xx/` → `/xx/index.html`). Prefer root-absolute paths (`/css/site.css`).
- **Store badges:** each landing page has exactly one element `data-store="play"` and one
  `data-store="apple"`, each `data-state="soon"` (no link, holds none; shows "Coming soon" in the
  page's language) or `data-state="live"` (an `<a>` to the official address:
  `https://play.google.com/store/apps/details?id=ch.stenzel.tim.polleninfo`,
  `https://apps.apple.com/ch/app/id<digits>`). **All four languages in the same state per store.**
  Going live is that one change in four files, then a deploy (`deploy/README.md`, "Switching a
  store badge to live"). Keep the official badge artwork
  unaltered (no recolouring, no opacity).
- **Fonts are `:theme`'s files byte for byte** — when a font in `theme/src/commonMain/composeResources/font/`
  changes, copy it here (CI runs the web gate on `theme/` changes for this).
- **Colours** in `site.css` copy `:theme`'s (`Color.kt`, `MeadowColors.kt`), named after the role
  beside each value; change them together.

## Wording

- The pages quote the app's labels exactly as its strings in that language ("Use my location",
  "Forgot password?", "Send crash reports", the consent sentence, "None"): change them with the
  app's strings.
- English is the default. The same style as the app: German "du" and "ss" (never "ß"), French
  "vous" with a narrow no-break space (U+202F) before `:` `;` `?` `!`, Italian "Lei".
- The MeteoSwiss attribution uses each language's prescribed form, as `settings_data_source_attribution`
  in the app: "Source: MeteoSwiss", "Quelle: MeteoSchweiz", "Source: MétéoSuisse", "Fonte:
  MeteoSvizzera", linking the MeteoSwiss site in that language. Say that PollenInfo is independent of
  MeteoSwiss and gives no medical advice.
- Impressum in the footer of every language page: the developer's name and the contact address — no
  postal address.
