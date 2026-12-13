package ch.stenzel.tim.polleninfo.store

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteIfExists
import kotlin.io.path.deleteRecursively
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Each rule of [ListingRules] against a small listing written to a temporary folder: texts exactly
 * at their limit keep it, the same texts one over (or with one deliberate mistake) break it — the
 * boundary from both sides.
 */
@OptIn(kotlin.io.path.ExperimentalPathApi::class)
class ListingRulesTest {

    private val dirs = mutableListOf<Path>()

    @AfterTest
    fun cleanUp() = dirs.forEach { it.deleteRecursively() }

    /** A listing whose every file is exactly at its limit, with a trailing line break. */
    private fun listingAtTheLimit(): Path {
        val root = Files.createTempDirectory("listing").also { dirs.add(it) }
        for (locale in LOCALES) for (field in FIELDS) {
            write(root, locale, field.path, if (field.path == KEYWORDS) keywordsOf(field.limit) else "a".repeat(field.limit))
        }
        return root
    }

    private fun write(root: Path, locale: String, path: String, text: String) {
        val file = root.resolve(locale).resolve(path)
        file.parent.createDirectories()
        file.writeText(text + "\n")
    }

    /** Distinct keywords "k1,k2,…" padded to exactly [bytes] bytes. */
    private fun keywordsOf(bytes: Int): String {
        val keywords = (1..10).joinToString(",") { "k$it" }
        return keywords + "x".repeat(bytes - keywords.length)
    }

    @Test
    fun `a listing with every file at its limit keeps every rule`() {
        val listing = listingAtTheLimit()
        assertEquals(emptyList(), ListingRules.everyFilePresent(listing))
        assertEquals(emptyList(), ListingRules.withinLimits(listing))
        assertEquals(emptyList(), ListingRules.keywordsWellFormed(listing))
    }

    @Test
    fun `a text one character over its limit is reported`() {
        val listing = listingAtTheLimit()
        write(listing, "fr-FR", "play/title.txt", "a".repeat(31))
        assertEquals(listOf("fr-FR/play/title.txt: 31 characters, limit 30"), ListingRules.withinLimits(listing))
    }

    @Test
    fun `characters outside the basic plane count once`() {
        val listing = listingAtTheLimit()
        // 30 code points, 60 UTF-16 chars: within Play's 30.
        write(listing, "en-US", "play/title.txt", "🌼".repeat(30))
        assertEquals(emptyList(), ListingRules.withinLimits(listing))
        write(listing, "en-US", "play/title.txt", "🌼".repeat(31))
        assertEquals(listOf("en-US/play/title.txt: 31 characters, limit 30"), ListingRules.withinLimits(listing))
    }

    @Test
    fun `apple keywords count bytes so an umlaut counts twice`() {
        val listing = listingAtTheLimit()
        // 99 characters, 100 bytes: at the limit.
        write(listing, "de-DE", KEYWORDS, keywordsOf(98) + "ä")
        assertEquals(emptyList(), ListingRules.withinLimits(listing))
        // 100 characters, 101 bytes: over.
        write(listing, "de-DE", KEYWORDS, keywordsOf(99) + "ä")
        assertEquals(listOf("de-DE/$KEYWORDS: 101 bytes, limit 100"), ListingRules.withinLimits(listing))
    }

    @Test
    fun `every limit is pinned one over`() {
        for (field in FIELDS) {
            val listing = listingAtTheLimit()
            val text = if (field.path == KEYWORDS) keywordsOf(field.limit + 1) else "a".repeat(field.limit + 1)
            write(listing, "it-IT", field.path, text)
            assertEquals(1, ListingRules.withinLimits(listing).size, field.path)
        }
    }

    @Test
    fun `a missing locale file is reported`() {
        val listing = listingAtTheLimit()
        listing.resolve("it-IT/apple/subtitle.txt").deleteIfExists()
        assertEquals(listOf("it-IT/apple/subtitle.txt: missing"), ListingRules.everyFilePresent(listing))
    }

    @Test
    fun `a blank file is reported`() {
        val listing = listingAtTheLimit()
        write(listing, "de-DE", "release-notes.txt", "  ")
        assertEquals(listOf("de-DE/release-notes.txt: blank"), ListingRules.everyFilePresent(listing))
    }

    @Test
    fun `a keyword list with a space after a comma is reported`() {
        val listing = listingAtTheLimit()
        write(listing, "en-US", KEYWORDS, "pollen, allergy")
        assertEquals(listOf("en-US/$KEYWORDS: space around \"allergy\""), ListingRules.keywordsWellFormed(listing))
    }

    @Test
    fun `a keyword twice or an empty keyword is reported`() {
        val listing = listingAtTheLimit()
        write(listing, "en-US", KEYWORDS, "pollen,Pollen,,birch")
        assertEquals(
            listOf("en-US/$KEYWORDS: empty keyword", "en-US/$KEYWORDS: \"pollen\" twice"),
            ListingRules.keywordsWellFormed(listing),
        )
    }

    @Test
    fun `the contact address and the review login pass and any other address is reported`() {
        val store = Files.createTempDirectory("store").also { dirs.add(it) }
        store.resolve("ok.md").writeText("Write to $CONTACT_ADDRESS. Log in as $REVIEW_LOGIN, locally as $DEMO_LOGIN.")
        assertEquals(emptyList(), ListingRules.noPrivateData(store))
        store.resolve("bad.txt").writeText("Write to someone@example.com.")
        assertEquals(listOf("bad.txt: address someone@example.com"), ListingRules.noPrivateData(store))
    }

    @Test
    fun `a password placeholder passes and a password value is reported`() {
        val store = Files.createTempDirectory("store").also { dirs.add(it) }
        store.resolve("ok.md").writeText("- **Password:** *(in the password manager only)*\nPassword: (see the console)\n")
        assertEquals(emptyList(), ListingRules.noPrivateData(store))
        store.resolve("bad.md").writeText("- **Password:** hunter2\n")
        assertEquals(listOf("bad.md: a password value \"hunter2\""), ListingRules.noPrivateData(store))
    }
}
