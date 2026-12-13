package ch.stenzel.tim.polleninfo.web

import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The website as it is committed (`web/src/site`) keeps every rule of [SiteRules]. A failure lists
 * every offending file and reference. [SiteRulesTest] shows that each rule catches what it is for.
 */
class SiteTest {

    private val site = Site(Path.of("src/site"))

    private fun assertKept(problems: List<String>) =
        assertEquals(emptyList(), problems, problems.joinToString("\n", prefix = "\n"))

    @Test
    fun `every language has a landing page`() {
        for (language in LANGUAGES) assertTrue("index.html" in site.pagesOf(language), "$language/index.html")
    }

    @Test
    fun `every language has the same pages`() = assertKept(SiteRules.samePagesInEveryLanguage(site))

    @Test
    fun `every internal link and asset leads to a file of the site`() =
        assertKept(SiteRules.internalReferencesResolve(site))

    @Test
    fun `no page runs a script or styles inline`() = assertKept(SiteRules.noScriptsOrInlineStyles(site))

    @Test
    fun `every absolute address goes to an allowed host or the contact address`() =
        assertKept(SiteRules.externalReferencesAllowed(site))

    @Test
    fun `every page names its language and has a title a description and the language alternates`() =
        assertKept(SiteRules.pageMetadata(site))

    @Test
    fun `a language page links only to pages of its own language`() =
        assertKept(SiteRules.linksStayInTheirLanguage(site))

    @Test
    fun `every store badge is in the same valid state in all four languages`() =
        assertKept(SiteRules.storeBadges(site))

    @Test
    fun `every language page links the privacy deletion and support pages of its language`() =
        assertKept(SiteRules.requiredPagesLinked(site))

    @Test
    fun `the four privacy policies carry one version and one effective date`() =
        assertKept(SiteRules.privacyPoliciesInStep(site))

    @Test
    fun `the fonts are byte for byte the theme's fonts`() = assertKept(
        SiteRules.fontsMatchTheme(
            siteFonts = Path.of("src/site/fonts"),
            themeFonts = Path.of("../theme/src/commonMain/composeResources/font"),
        ),
    )
}
