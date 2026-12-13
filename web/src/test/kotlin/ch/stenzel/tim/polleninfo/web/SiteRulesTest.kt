package ch.stenzel.tim.polleninfo.web

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteRecursively
import kotlin.io.path.writeBytes
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Each rule of [SiteRules] against a small site written to a temporary folder: the valid site keeps
 * it, and the same site with one deliberate mistake breaks it — the boundary from both sides.
 */
@OptIn(kotlin.io.path.ExperimentalPathApi::class)
class SiteRulesTest {

    private val dirs = mutableListOf<Path>()

    @AfterTest
    fun cleanUp() = dirs.forEach { it.deleteRecursively() }

    /**
     * A site that keeps every rule: per language a landing page, a privacy policy, a deletion page
     * and a support page, each linking the last three; the stylesheet and a font.
     */
    private fun validSite(): MutableMap<String, String> {
        val files = mutableMapOf(
            "css/site.css" to """@font-face { src: url("/fonts/f.ttf"); }""",
            "fonts/f.ttf" to "font",
            "img/icon.png" to "png",
            "index.html" to page("en", body = """<a href="/en/" hreflang="en">English</a>"""),
            "404.html" to page("en", body = """<a href="/en/" hreflang="en">English</a>"""),
        )
        for (language in LANGUAGES) {
            files["$language/index.html"] = landingPage(language)
            files["$language/privacy/index.html"] = privacyPage(language)
            files["$language/delete-account/index.html"] = subPage(language, "delete-account/")
            files["$language/support/index.html"] = subPage(language, "support/")
        }
        return files
    }

    /** The footer of every language page: the privacy, deletion and support pages of [language]. */
    private fun footer(language: String) =
        """<footer><a href="/$language/privacy/">Privacy</a> <a href="/$language/delete-account/">Delete</a> <a href="/$language/support/">Support</a></footer>"""

    private fun privacyPage(language: String, stamp: String = """<p data-version="1.0" data-effective="2026-12-14">Version 1.0</p>""") =
        subPage(language, "privacy/", extra = stamp)

    private fun page(language: String, head: String = "", body: String = "") = """
        <!DOCTYPE html>
        <html lang="$language">
        <head>
          <meta charset="utf-8">
          <meta name="viewport" content="width=device-width, initial-scale=1">
          <title>PollenInfo</title>
          <meta name="description" content="Pollen levels">
          <link rel="stylesheet" href="/css/site.css">
          $head
        </head>
        <body>$body</body>
        </html>
    """.trimIndent()

    private fun alternates(path: String) =
        (LANGUAGES.map { """<link rel="alternate" hreflang="$it" href="https://polleninfo.ch/$it/$path">""" } +
            """<link rel="alternate" hreflang="x-default" href="https://polleninfo.ch/en/$path">""").joinToString("\n")

    private fun switch(path: String) = LANGUAGES.joinToString("", """<nav class="lang-switch">""", "</nav>") {
        """<a href="/$it/$path" hreflang="$it">$it</a>"""
    }

    private fun landingPage(
        language: String,
        play: String = """<div data-store="play" data-state="soon"><img src="/img/icon.png" alt="Google Play">Coming soon</div>""",
        apple: String = """<div data-store="apple" data-state="soon"><img src="/img/icon.png" alt="App Store">Coming soon</div>""",
        extra: String = "",
    ) = page(
        language,
        head = alternates(""),
        body = switch("") + play + apple + """<a href="mailto:$CONTACT_ADDRESS">$CONTACT_ADDRESS</a>""" + extra + footer(language),
    )

    private fun subPage(language: String, path: String, extra: String = "") =
        page(language, head = alternates(path), body = switch(path) + extra + footer(language))

    private fun write(files: Map<String, String>): Site {
        val root = Files.createTempDirectory("site").also { dirs.add(it) }
        for ((path, content) in files) {
            root.resolve(path).also { it.parent.createDirectories() }.writeText(content)
        }
        return Site(root)
    }

    private fun assertKept(problems: List<String>) = assertEquals(emptyList(), problems)

    private fun assertBroken(problems: List<String>, expected: String) =
        assertTrue(problems.any { expected in it }, "expected a problem containing '$expected', got $problems")

    // The valid site.

    @Test
    fun `the valid site keeps every rule`() {
        val site = write(validSite())
        assertKept(SiteRules.samePagesInEveryLanguage(site))
        assertKept(SiteRules.internalReferencesResolve(site))
        assertKept(SiteRules.noScriptsOrInlineStyles(site))
        assertKept(SiteRules.externalReferencesAllowed(site))
        assertKept(SiteRules.pageMetadata(site))
        assertKept(SiteRules.linksStayInTheirLanguage(site))
        assertKept(SiteRules.storeBadges(site))
        assertKept(SiteRules.requiredPagesLinked(site))
        assertKept(SiteRules.privacyPoliciesInStep(site))
    }

    // Same pages per language.

    @Test
    fun `a page present in every language passes`() {
        val files = validSite()
        for (language in LANGUAGES) files["$language/about/index.html"] = subPage(language, "about/")
        assertKept(SiteRules.samePagesInEveryLanguage(write(files)))
    }

    @Test
    fun `a page missing in one language is reported`() {
        val files = validSite()
        for (language in LANGUAGES - "it") files["$language/about/index.html"] = subPage(language, "about/")
        assertEquals(listOf("it/about/index.html is missing"), SiteRules.samePagesInEveryLanguage(write(files)))
    }

    // Internal links.

    @Test
    fun `links to an existing page an existing folder and an existing asset pass`() {
        val files = validSite()
        files["en/index.html"] = landingPage("en", extra = """<a href="/de/">x</a><a href="../fr">x</a><img src="/img/icon.png" alt="">""")
        assertKept(SiteRules.internalReferencesResolve(write(files)))
    }

    @Test
    fun `a dangling link is reported`() {
        val files = validSite()
        files["en/index.html"] = landingPage("en", extra = """<a href="/en/terms/">x</a>""")
        assertBroken(SiteRules.internalReferencesResolve(write(files)), "en/index.html: '/en/terms/' leads to no file")
    }

    @Test
    fun `a dangling absolute link to the site itself is reported`() {
        val files = validSite()
        files["en/index.html"] = landingPage("en", extra = """<a href="https://polleninfo.ch/en/nothing/">x</a>""")
        assertBroken(SiteRules.internalReferencesResolve(write(files)), "leads to no file")
    }

    @Test
    fun `a missing image is reported`() {
        val files = validSite()
        files["de/index.html"] = landingPage("de", extra = """<img src="/img/missing.png" alt="">""")
        assertBroken(SiteRules.internalReferencesResolve(write(files)), "'/img/missing.png' leads to no file")
    }

    @Test
    fun `a missing font in the stylesheet is reported`() {
        val files = validSite()
        files["css/site.css"] = """@font-face { src: url("/fonts/missing.ttf"); }"""
        assertBroken(SiteRules.internalReferencesResolve(write(files)), "css/site.css: '/fonts/missing.ttf' leads to no file")
    }

    @Test
    fun `a relative link on the error page is reported`() {
        val files = validSite()
        files["404.html"] = page("en", body = """<a href="en/">English</a>""")
        assertBroken(SiteRules.internalReferencesResolve(write(files)), "404.html: 'en/' must be root-absolute")
    }

    // Scripts and inline styles.

    @Test
    fun `a script element is reported`() {
        val files = validSite()
        files["fr/index.html"] = landingPage("fr", extra = """<script>alert(1)</script>""")
        assertBroken(SiteRules.noScriptsOrInlineStyles(write(files)), "fr/index.html: <script> element")
    }

    @Test
    fun `an inline event handler is reported`() {
        val files = validSite()
        files["fr/index.html"] = landingPage("fr", extra = """<a href="/fr/" onclick="x()">x</a>""")
        assertBroken(SiteRules.noScriptsOrInlineStyles(write(files)), "onclick handler on <a>")
    }

    @Test
    fun `a style attribute and a style element are reported`() {
        val files = validSite()
        files["fr/index.html"] = landingPage("fr", extra = """<p style="color:red">x</p><style>p{}</style>""")
        val problems = SiteRules.noScriptsOrInlineStyles(write(files))
        assertBroken(problems, "style attribute on <p>")
        assertBroken(problems, "<style> element")
    }

    @Test
    fun `a javascript address is reported`() {
        val files = validSite()
        files["fr/index.html"] = landingPage("fr", extra = """<a href="javascript:void(0)">x</a>""")
        assertBroken(SiteRules.noScriptsOrInlineStyles(write(files)), "javascript: address")
    }

    // Absolute addresses.

    @Test
    fun `an allowed host passes`() {
        val files = validSite()
        files["en/index.html"] = landingPage("en", extra = """<a href="https://www.meteoswiss.admin.ch">Source: MeteoSwiss</a>""")
        assertKept(SiteRules.externalReferencesAllowed(write(files)))
    }

    @Test
    fun `a foreign host is reported`() {
        val files = validSite()
        files["en/index.html"] = landingPage("en", extra = """<img src="https://cdn.example.com/x.png" alt="">""")
        assertBroken(SiteRules.externalReferencesAllowed(write(files)), "'https://cdn.example.com/x.png' goes to a host not on the allow-list")
    }

    @Test
    fun `an allowed host over plain http is reported`() {
        val files = validSite()
        files["en/index.html"] = landingPage("en", extra = """<a href="http://www.meteoswiss.admin.ch">x</a>""")
        assertBroken(SiteRules.externalReferencesAllowed(write(files)), "uses http:")
    }

    @Test
    fun `a protocol-relative address is reported`() {
        val files = validSite()
        files["en/index.html"] = landingPage("en", extra = """<link rel="stylesheet" href="//fonts.example.com/css">""")
        assertBroken(SiteRules.externalReferencesAllowed(write(files)), "names a host without a scheme")
    }

    @Test
    fun `a foreign font in the stylesheet is reported`() {
        val files = validSite()
        files["css/site.css"] = """@font-face { src: url("https://fonts.example.com/f.woff2"); }"""
        assertBroken(SiteRules.externalReferencesAllowed(write(files)), "css/site.css: 'https://fonts.example.com/f.woff2' goes to a host not on the allow-list")
    }

    @Test
    fun `mailto to another address is reported`() {
        val files = validSite()
        files["en/index.html"] = landingPage("en", extra = """<a href="mailto:someone@example.com">x</a>""")
        assertBroken(SiteRules.externalReferencesAllowed(write(files)), "writes to an address other than $CONTACT_ADDRESS")
    }

    // Page metadata, alternates and the language switch.

    @Test
    fun `a page whose lang does not match its folder is reported`() {
        val files = validSite()
        files["de/index.html"] = landingPage("de").replace("""<html lang="de">""", """<html lang="en">""")
        assertBroken(SiteRules.pageMetadata(write(files)), "de/index.html: <html lang=\"en\">, expected \"de\"")
    }

    @Test
    fun `a page without title or description is reported`() {
        val files = validSite()
        files["it/index.html"] = landingPage("it").replace("<title>PollenInfo</title>", "<title> </title>")
            .replace("""<meta name="description" content="Pollen levels">""", "")
        val problems = SiteRules.pageMetadata(write(files))
        assertBroken(problems, "it/index.html: no title")
        assertBroken(problems, "it/index.html: no description")
    }

    @Test
    fun `a missing x-default alternate is reported`() {
        val files = validSite()
        files["fr/index.html"] = landingPage("fr").replace(
            """<link rel="alternate" hreflang="x-default" href="https://polleninfo.ch/en/">""", "",
        )
        assertBroken(SiteRules.pageMetadata(write(files)), "fr/index.html: no hreflang alternate \"x-default\"")
    }

    @Test
    fun `a language switch leading to another page is reported`() {
        val files = validSite()
        for (language in LANGUAGES) files["$language/support/index.html"] = subPage(language, "support/")
        files["de/support/index.html"] = subPage("de", "support/").replace(
            """<a href="/fr/support/" hreflang="fr">""", """<a href="/fr/" hreflang="fr">""",
        )
        assertBroken(SiteRules.pageMetadata(write(files)), "de/support/index.html: the language switch has no link to fr/support/index.html")
    }

    // Links stay in their language.

    @Test
    fun `a link to another language marked with its hreflang passes`() {
        val files = validSite()
        files["en/index.html"] = landingPage("en", extra = """<a href="/de/" hreflang="de">Deutsch</a>""")
        assertKept(SiteRules.linksStayInTheirLanguage(write(files)))
    }

    @Test
    fun `a language page linking into another language is reported`() {
        val files = validSite()
        files["en/index.html"] = landingPage("en", extra = """<a href="/de/">Deutsch</a>""")
        assertBroken(SiteRules.linksStayInTheirLanguage(write(files)), "en/index.html: '/de/' leaves the EN pages")
    }

    @Test
    fun `a language page linking to the language-neutral root is reported`() {
        val files = validSite()
        files["en/index.html"] = landingPage("en", extra = """<a href="/">Home</a>""")
        assertBroken(SiteRules.linksStayInTheirLanguage(write(files)), "en/index.html: '/' leaves the EN pages")
    }

    // Store badges.

    private val livePlay =
        """<a data-store="play" data-state="live" href="https://play.google.com/store/apps/details?id=ch.stenzel.tim.polleninfo"><img src="/img/icon.png" alt="Google Play"></a>"""

    @Test
    fun `a live badge with the official address in all four languages passes`() {
        val files = validSite()
        for (language in LANGUAGES) files["$language/index.html"] = landingPage(language, play = livePlay)
        assertKept(SiteRules.storeBadges(write(files)))
    }

    @Test
    fun `a badge live in one language only is reported`() {
        val files = validSite()
        files["de/index.html"] = landingPage("de", play = livePlay)
        assertBroken(SiteRules.storeBadges(write(files)), "the play badge differs between the languages")
    }

    @Test
    fun `a live badge to another address is reported`() {
        val files = validSite()
        val wrong = livePlay.replace("ch.stenzel.tim.polleninfo", "ch.stenzel.tim.polleninfo.debug")
        for (language in LANGUAGES) files["$language/index.html"] = landingPage(language, play = wrong)
        assertBroken(SiteRules.storeBadges(write(files)), "en/index.html: the live play badge must be a link to")
    }

    @Test
    fun `a coming soon badge that is a link is reported`() {
        val files = validSite()
        val linked = """<a href="https://apps.apple.com/ch/app/id123" data-store="apple" data-state="soon">soon</a>"""
        for (language in LANGUAGES) files["$language/index.html"] = landingPage(language, apple = linked)
        assertBroken(SiteRules.storeBadges(write(files)), "the apple badge is \"soon\" but is or holds a link")
    }

    @Test
    fun `a landing page without a badge is reported`() {
        val files = validSite()
        files["it/index.html"] = landingPage("it", apple = "")
        assertBroken(SiteRules.storeBadges(write(files)), "it/index.html: 0 apple badges, expected 1")
    }

    // The footer links.

    @Test
    fun `a language page without the link to its support page is reported`() {
        val files = validSite()
        files["fr/delete-account/index.html"] = page(
            "fr",
            head = alternates("delete-account/"),
            body = switch("delete-account/") + """<a href="/fr/privacy/">x</a> <a href="/fr/delete-account/">y</a>""",
        )
        assertEquals(
            listOf("fr/delete-account/index.html: no link to fr/support/index.html"),
            SiteRules.requiredPagesLinked(write(files)),
        )
    }

    // The privacy policies' version and date.

    @Test
    fun `four privacy policies with the same version and date pass`() {
        val files = validSite()
        for (language in LANGUAGES) {
            files["$language/privacy/index.html"] = privacyPage(language, """<p data-version="2.1" data-effective="2027-03-01">Version 2.1</p>""")
        }
        assertKept(SiteRules.privacyPoliciesInStep(write(files)))
    }

    @Test
    fun `a privacy policy with another version is reported`() {
        val files = validSite()
        files["de/privacy/index.html"] = privacyPage("de", """<p data-version="1.1" data-effective="2026-12-14">Version 1.1</p>""")
        assertBroken(SiteRules.privacyPoliciesInStep(write(files)), "the privacy policies differ in version or date")
    }

    @Test
    fun `a privacy policy with another date is reported`() {
        val files = validSite()
        files["it/privacy/index.html"] = privacyPage("it", """<p data-version="1.0" data-effective="2026-12-15">Versione 1.0</p>""")
        assertBroken(SiteRules.privacyPoliciesInStep(write(files)), "the privacy policies differ in version or date")
    }

    @Test
    fun `a privacy policy without a version stamp is reported`() {
        val files = validSite()
        files["fr/privacy/index.html"] = privacyPage("fr", "<p>Version 1.0</p>")
        assertBroken(SiteRules.privacyPoliciesInStep(write(files)), "fr/privacy/index.html: 0 elements with data-version or data-effective")
    }

    @Test
    fun `a privacy policy whose date is no date or whose text hides the version is reported`() {
        val files = validSite()
        files["en/privacy/index.html"] = privacyPage("en", """<p data-version="1.0" data-effective="14.12.2026">Version 1</p>""")
        val problems = SiteRules.privacyPoliciesInStep(write(files))
        assertBroken(problems, "data-effective \"14.12.2026\" is not a date")
        assertBroken(problems, "does not show version 1.0")
    }

    // Fonts.

    private fun fontDirs(site: Map<String, ByteArray>, theme: Map<String, ByteArray>): Pair<Path, Path> {
        val root = Files.createTempDirectory("fonts").also { dirs.add(it) }
        val siteDir = root.resolve("site").createDirectories()
        val themeDir = root.resolve("theme").createDirectories()
        site.forEach { (name, bytes) -> siteDir.resolve(name).writeBytes(bytes) }
        theme.forEach { (name, bytes) -> themeDir.resolve(name).writeBytes(bytes) }
        return siteDir to themeDir
    }

    @Test
    fun `identical fonts pass`() {
        val fonts = mapOf("a.ttf" to byteArrayOf(1, 2, 3), "a_ofl.txt" to byteArrayOf(4))
        val (site, theme) = fontDirs(fonts, fonts)
        assertKept(SiteRules.fontsMatchTheme(site, theme))
    }

    @Test
    fun `a changed missing or extra font is reported`() {
        val (site, theme) = fontDirs(
            site = mapOf("a.ttf" to byteArrayOf(1, 2, 4), "c.ttf" to byteArrayOf(9)),
            theme = mapOf("a.ttf" to byteArrayOf(1, 2, 3), "b.ttf" to byteArrayOf(5)),
        )
        assertEquals(
            listOf(
                "fonts/b.ttf is missing (it is in :theme)",
                "fonts/c.ttf is not one of :theme's fonts",
                "fonts/a.ttf differs from :theme's copy",
            ),
            SiteRules.fontsMatchTheme(site, theme),
        )
    }
}
