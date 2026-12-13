package ch.stenzel.tim.polleninfo.store

import java.nio.file.Path
import kotlin.io.path.isRegularFile
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The store texts and forms as they are committed (`store/`) keep every rule of [ListingRules] and
 * say what the listing must say. A failure lists every offending file. [ListingRulesTest] shows that
 * each rule catches what it is for.
 */
class ListingTest {

    private val store = Path.of(".")
    private val listing = Path.of("listing")

    private fun assertKept(problems: List<String>) =
        assertEquals(emptyList(), problems, problems.joinToString("\n", prefix = "\n"))

    private fun text(locale: String, path: String) = readListingText(listing.resolve(locale).resolve(path))

    @Test
    fun `every listing file exists for every locale and is not blank`() =
        assertKept(ListingRules.everyFilePresent(listing))

    @Test
    fun `every listing text is within its store's limit`() = assertKept(ListingRules.withinLimits(listing))

    @Test
    fun `the app store keywords are comma separated without spaces or repeats`() =
        assertKept(ListingRules.keywordsWellFormed(listing))

    @Test
    fun `the google play title names the app and swiss pollen in each language`() = assertKept(
        PLAY_TITLES.mapNotNull { (locale, title) ->
            text(locale, "play/title.txt").takeIf { it != title }?.let { "$locale: \"$it\", expected \"$title\"" }
        },
    )

    @Test
    fun `the app store name is the one saved in app store connect in each language`() = assertKept(
        APPLE_NAMES.mapNotNull { (locale, name) ->
            text(locale, "apple/name.txt").takeIf { it != name }?.let { "$locale: \"$it\", expected \"$name\"" }
        },
    )

    @Test
    fun `every full description names the source the independence and that it gives no medical advice`() =
        assertKept(
            LOCALES.flatMap { locale ->
                listOf("play/full-description.txt", "apple/description.txt").flatMap { path ->
                    REQUIRED_SENTENCES.getValue(locale).filter { it !in text(locale, path) }
                        .map { "$locale/$path: lacks \"$it\"" }
                }
            },
        )

    @Test
    fun `every form the consoles ask for exists and is not blank`() = assertKept(
        DOCUMENTS.mapNotNull { path ->
            val file = store.resolve(path)
            when {
                !file.isRegularFile() -> "$path: missing"
                file.readText().isBlank() -> "$path: blank"
                else -> null
            }
        },
    )

    @Test
    fun `no file names a password or an address other than the contact and the review login`() =
        assertKept(ListingRules.noPrivateData(store))

    private companion object {
        /** Google Play's title per locale (requirements, "Store names"). */
        val PLAY_TITLES = mapOf(
            "en-US" to "PollenInfo – Swiss Pollen",
            "de-DE" to "PollenInfo – Pollen Schweiz",
            "fr-FR" to "PollenInfo – Pollen Suisse",
            "it-IT" to "PollenInfo – Pollini Svizzera",
        )

        /**
         * The App Store name per locale, as saved in App Store Connect: German and French carry the
         * country after a plain hyphen, since saving those localizations as "PollenInfo" failed.
         */
        val APPLE_NAMES = mapOf(
            "en-US" to "PollenInfo",
            "de-DE" to "PollenInfo - Schweiz",
            "fr-FR" to "PollenInfo - Suisse",
            "it-IT" to "PollenInfo",
        )

        /**
         * What each full description must say, in the website's words: the MeteoSwiss attribution in
         * its prescribed form (the app's `settings_data_source_attribution`), PollenInfo's
         * independence, and that it gives no medical advice.
         */
        val REQUIRED_SENTENCES = mapOf(
            "en-US" to listOf(
                "Source: MeteoSwiss",
                "PollenInfo is an independent app and is not affiliated with MeteoSwiss.",
                "PollenInfo gives no medical advice.",
            ),
            "de-DE" to listOf(
                "Quelle: MeteoSchweiz",
                "PollenInfo ist eine unabhängige App und nicht mit MeteoSchweiz verbunden.",
                "PollenInfo gibt keine medizinischen Ratschläge.",
            ),
            "fr-FR" to listOf(
                "Source: MétéoSuisse",
                "PollenInfo est une application indépendante, sans lien avec MétéoSuisse.",
                "PollenInfo ne donne aucun conseil médical.",
            ),
            "it-IT" to listOf(
                "Fonte: MeteoSvizzera",
                "PollenInfo è un’app indipendente e non è legata a MeteoSvizzera.",
                "PollenInfo non fornisce consigli medici.",
            ),
        )

        /** The questionnaire answers, reviewer notes and the closed test's log, relative to `store/`. */
        val DOCUMENTS = listOf(
            "README.md",
            "forms/data-safety.md",
            "forms/app-privacy.md",
            "forms/content-rating.md",
            "forms/target-audience.md",
            "forms/health-declaration.md",
            "forms/app-access.md",
            "review/reviewer-notes.md",
            "testing/feedback-log.md",
        )
    }
}
