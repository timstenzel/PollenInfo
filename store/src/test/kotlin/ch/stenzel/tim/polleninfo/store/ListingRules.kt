package ch.stenzel.tim.polleninfo.store

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.isRegularFile
import kotlin.io.path.readText
import kotlin.streams.asSequence

/** The store locales, as both consoles name them; `en-US` is the default listing. */
val LOCALES = listOf("en-US", "de-DE", "fr-FR", "it-IT")

/** The one address the store texts and forms may name for contact. */
const val CONTACT_ADDRESS = "app.dev.t3s@gmail.com"

/**
 * The review account's login: the only other address the module may name (`forms/app-access.md`).
 * Its password lives in the maintainer's password manager and the two consoles, never here.
 */
const val REVIEW_LOGIN = "app.dev.t3s+review@gmail.com"

/**
 * The local demo account the screenshot procedure logs in with (`README.md`, "Capturing the
 * screenshots"): development only, on the reserved `.invalid` domain, so it can never reach anyone.
 */
const val DEMO_LOGIN = "demo@polleninfo.invalid"

/** How a store counts a text's length. */
enum class Counting { CODE_POINTS, UTF8_BYTES }

/** One text field of a listing: its file relative to the locale folder and the console's limit. */
data class Field(val path: String, val limit: Int, val counting: Counting = Counting.CODE_POINTS)

/**
 * Every listing file each locale must have, with the console's limit. Release notes use Google
 * Play's 500, the stricter of the two stores (the App Store's "What's New" allows 4000).
 */
val FIELDS = listOf(
    Field("play/title.txt", 30),
    Field("play/short-description.txt", 80),
    Field("play/full-description.txt", 4000),
    Field("apple/name.txt", 30),
    Field("apple/subtitle.txt", 30),
    Field("apple/keywords.txt", 100, Counting.UTF8_BYTES),
    Field("apple/promotional-text.txt", 170),
    Field("apple/description.txt", 4000),
    Field("release-notes.txt", 500),
)

/** The App Store keywords file, the one field with a format beyond its length. */
const val KEYWORDS = "apple/keywords.txt"

/**
 * A listing file's text as it is pasted: UTF-8, with the one trailing line break an editor adds
 * removed (a console would not count it, and it is not part of the text).
 */
fun readListingText(file: Path): String = file.readText().removeSuffix("\n").removeSuffix("\r")

/** The length of [text] as the store counts it. */
fun lengthOf(text: String, counting: Counting): Int = when (counting) {
    Counting.CODE_POINTS -> text.codePointCount(0, text.length)
    Counting.UTF8_BYTES -> text.toByteArray(Charsets.UTF_8).size
}

/**
 * The rules of the store texts in `store/listing` (one folder per locale). Each returns every
 * problem it finds, one line each, so a failing check lists them all; an empty list means kept.
 */
object ListingRules {

    /** Every field's file exists for every locale and holds more than whitespace. */
    fun everyFilePresent(listing: Path): List<String> = LOCALES.flatMap { locale ->
        FIELDS.mapNotNull { field ->
            val file = listing.resolve(locale).resolve(field.path)
            when {
                !file.isRegularFile() -> "$locale/${field.path}: missing"
                readListingText(file).isBlank() -> "$locale/${field.path}: blank"
                else -> null
            }
        }
    }

    /** Every present file is within its field's limit, counted the way the store counts. */
    fun withinLimits(listing: Path): List<String> = LOCALES.flatMap { locale ->
        FIELDS.mapNotNull { field ->
            val file = listing.resolve(locale).resolve(field.path)
            if (!file.isRegularFile()) return@mapNotNull null
            val length = lengthOf(readListingText(file), field.counting)
            val unitName = if (field.counting == Counting.UTF8_BYTES) "bytes" else "characters"
            if (length > field.limit) "$locale/${field.path}: $length $unitName, limit ${field.limit}" else null
        }
    }

    /**
     * The App Store keywords are one line of comma-separated keywords: no space around a comma (it
     * would waste a byte of the 100), no empty keyword, no keyword twice (case ignored).
     */
    fun keywordsWellFormed(listing: Path): List<String> = LOCALES.flatMap { locale ->
        val file = listing.resolve(locale).resolve(KEYWORDS)
        if (!file.isRegularFile()) return@flatMap emptyList()
        val text = readListingText(file)
        val name = "$locale/$KEYWORDS"
        buildList {
            if ('\n' in text) add("$name: more than one line")
            val keywords = text.split(',')
            keywords.filter { it != it.trim() }.forEach { add("$name: space around \"${it.trim()}\"") }
            if (keywords.any { it.isBlank() }) add("$name: empty keyword")
            keywords.map { it.trim().lowercase() }.filter { it.isNotEmpty() }
                .groupingBy { it }.eachCount().filterValues { it > 1 }.keys
                .forEach { add("$name: \"$it\" twice") }
        }
    }

    /**
     * Every e-mail address in the module's text files is the contact address or the review login,
     * and no file writes down a password: a line naming a password (`Password:` or `Password =`)
     * must go on with a placeholder in `*…*` or `(…)`, never a value.
     */
    fun noPrivateData(store: Path): List<String> = textFiles(store).flatMap { (name, text) ->
        val addresses = EMAIL.findAll(text).map { it.value }
            .filter { it !in setOf(CONTACT_ADDRESS, REVIEW_LOGIN, DEMO_LOGIN) }
            .map { "$name: address $it" }
        val passwords = PASSWORD_VALUE.findAll(text).map { "$name: a password value \"${it.groupValues[1]}\"" }
        (addresses + passwords).toList()
    }

    private val EMAIL = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")

    /** "Password:" (any case, also the bold Markdown form) followed by something not a placeholder. */
    private val PASSWORD_VALUE = Regex("""(?i)password\**\s*[:=]\**\s*([^\s*(][^\s]*)""")

    /**
     * The Markdown and text files below [store], keyed by their path relative to it; the build
     * output and the test sources (which name test addresses on purpose) are not content.
     */
    private fun textFiles(store: Path): List<Pair<String, String>> = Files.walk(store).use { paths ->
        paths.asSequence()
            .filter { it.isRegularFile() && (it.toString().endsWith(".md") || it.toString().endsWith(".txt")) }
            .filter { store.relativize(it).firstOrNull()?.toString() !in setOf("build", "src") }
            .map { store.relativize(it).invariantSeparatorsPathString to it.readText() }
            .sortedBy { it.first }
            .toList()
    }
}
