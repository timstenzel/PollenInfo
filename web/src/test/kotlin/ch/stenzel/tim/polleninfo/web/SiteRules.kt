package ch.stenzel.tim.polleninfo.web

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.readBytes
import kotlin.io.path.readText
import kotlin.streams.asSequence

/** The website's languages; English is the default (`x-default`). */
val LANGUAGES = listOf("en", "de", "fr", "it")

/** The one address the website may write to. */
const val CONTACT_ADDRESS = "app.dev.t3s@gmail.com"

/** The website's own host: an absolute link to it is an internal link and must resolve. */
const val SITE_HOST = "polleninfo.ch"

/** The hosts an absolute link may point to, all over HTTPS. */
val ALLOWED_HOSTS = setOf(
    // The two stores, for the badges once a listing is live.
    "play.google.com",
    "apps.apple.com",
    // MeteoSwiss, in its four languages: the data source's attribution.
    "www.meteoswiss.admin.ch",
    "www.meteoschweiz.admin.ch",
    "www.meteosuisse.admin.ch",
    "www.meteosvizzera.admin.ch",
    // The privacy policy: the supervisory authority where a complaint goes (FDPIC / EDÖB) ...
    "www.edoeb.admin.ch",
    // ... and the privacy pages of the processors it names (Firebase, Apple, Brevo).
    "firebase.google.com",
    "www.apple.com",
    "www.brevo.com",
)

/**
 * The pages every language page links to (the footer): the privacy policy, how to delete an
 * account, and support — relative to the language folder.
 */
val REQUIRED_PAGES = listOf("privacy/index.html", "delete-account/index.html", "support/index.html")

/** The privacy policy of each language, relative to the language folder. */
const val PRIVACY_PAGE = "privacy/index.html"

/** The two stores a landing page has a badge for, with the official address a live badge links to. */
val STORE_URLS = mapOf(
    "play" to Regex("""https://play\.google\.com/store/apps/details\?id=ch\.stenzel\.tim\.polleninfo"""),
    "apple" to Regex("""https://apps\.apple\.com/ch/app/id\d+"""),
)

/**
 * The website in [root] (`web/src/site`): every HTML page parsed, keyed by its path relative to
 * [root] with `/` separators (`de/index.html`).
 */
class Site(val root: Path) {
    val files: List<String> = Files.walk(root).use { paths ->
        paths.asSequence()
            .filter { it.isRegularFile() }
            .map { root.relativize(it).invariantSeparatorsPathString }
            .sorted()
            .toList()
    }

    val pages: Map<String, Document> = files
        .filter { it.endsWith(".html") }
        .associateWith { Jsoup.parse(root.resolve(it).readText(), "") }

    /** The language folder a page sits in, or null for the root pages (`index.html`, `404.html`). */
    fun languageOf(page: String): String? = page.substringBefore('/', "").takeIf { it in LANGUAGES }

    /** The pages of [language], relative to its folder (`index.html`, `privacy/index.html`). */
    fun pagesOf(language: String): Set<String> =
        pages.keys.filter { languageOf(it) == language }.map { it.removePrefix("$language/") }.toSet()

    /**
     * The file an internal [reference] on [page] leads to, relative to the root, or null when it is
     * not internal (another host, `mailto:`, a fragment only). A reference that leads nowhere —
     * outside the site, or to a file that does not exist — gives a path that is not in [files].
     */
    fun target(page: String, reference: String): String? {
        val uri = runCatching { URI(reference.trim()) }.getOrElse { return "<unparsable: $reference>" }
        if (uri.scheme != null) {
            if (uri.scheme != "https" || uri.host != SITE_HOST) return null
        } else if (uri.rawPath.isNullOrEmpty()) {
            return null
        }
        val path = uri.rawPath
        val base = if (path.startsWith("/")) "" else page.substringBeforeLast('/', "")
        val segments = ArrayDeque<String>()
        for (segment in "$base/$path".split('/')) {
            when (segment) {
                "", "." -> Unit
                ".." -> segments.removeLastOrNull() ?: return "<outside the site: $reference>"
                else -> segments.addLast(segment)
            }
        }
        val joined = segments.joinToString("/")
        return when {
            path.endsWith("/") || joined.isEmpty() -> if (joined.isEmpty()) "index.html" else "$joined/index.html"
            root.resolve(joined).isDirectory() -> "$joined/index.html"
            else -> joined
        }
    }
}

/** Every `href` and `src` on [document], with the element that carries it. */
fun references(document: Document): List<Pair<Element, String>> =
    document.select("[href], [src]").flatMap { element ->
        listOf("href", "src").filter { element.hasAttr(it) }.map { element to element.attr(it) }
    }

/** The `url(...)` references in a stylesheet. */
fun cssReferences(css: String): List<String> =
    Regex("""url\(\s*["']?([^"')]+)["']?\s*\)""").findAll(css).map { it.groupValues[1] }.toList()

/**
 * The website's rules. Each returns every problem it finds, one line per offending file and
 * reference, so a failing test lists them all at once. An empty list means the site keeps the rule.
 */
object SiteRules {

    /** Every language folder holds exactly the same pages. */
    fun samePagesInEveryLanguage(site: Site): List<String> {
        val all = LANGUAGES.flatMap { site.pagesOf(it) }.toSet()
        return LANGUAGES.flatMap { language ->
            (all - site.pagesOf(language)).sorted().map { "$language/$it is missing" }
        }
    }

    /** Every internal link and asset — in a page or the stylesheets — leads to a file of the site. */
    fun internalReferencesResolve(site: Site): List<String> {
        val fromPages = site.pages.flatMap { (page, document) ->
            references(document).mapNotNull { (_, reference) ->
                // The error page is served for any unknown path, so a relative link there resolves
                // against that path, not against the page's own place.
                if (page == "404.html" && isRelative(reference)) {
                    return@mapNotNull "$page: '$reference' must be root-absolute"
                }
                val target = site.target(page, reference) ?: return@mapNotNull null
                if (target in site.files) null else "$page: '$reference' leads to no file"
            }
        }
        val fromStyles = site.files.filter { it.endsWith(".css") }.flatMap { css ->
            cssReferences(site.root.resolve(css).readText()).mapNotNull { reference ->
                val target = site.target(css, reference) ?: return@mapNotNull null
                if (target in site.files) null else "$css: '$reference' leads to no file"
            }
        }
        return fromPages + fromStyles
    }

    /**
     * Nothing runs and nothing is styled inline: no `<script>`, no `<style>`, no inline event
     * handler, no `style` attribute, no `javascript:` address — the Content-Security-Policy would
     * block them anyway, so they could only break a page.
     */
    fun noScriptsOrInlineStyles(site: Site): List<String> = site.pages.flatMap { (page, document) ->
        val elements = document.select("script, style, noscript, iframe, object, embed")
            .map { "$page: <${it.tagName()}> element" }
        val attributes = document.allElements.flatMap { element ->
            element.attributes().asList().mapNotNull { attribute ->
                when {
                    attribute.key.lowercase().startsWith("on") ->
                        "$page: ${attribute.key} handler on <${element.tagName()}>"
                    attribute.key.lowercase() == "style" ->
                        "$page: style attribute on <${element.tagName()}>"
                    attribute.value.trim().lowercase().startsWith("javascript:") ->
                        "$page: javascript: address on <${element.tagName()}>"
                    else -> null
                }
            }
        }
        elements + attributes
    }

    /**
     * Every absolute address goes over HTTPS to a host on [ALLOWED_HOSTS] or to the site itself,
     * and `mailto:` only to [CONTACT_ADDRESS]. Nothing else — no other scheme, no other host.
     */
    fun externalReferencesAllowed(site: Site): List<String> {
        val fromPages = site.pages.flatMap { (page, document) ->
            references(document).mapNotNull { (_, reference) -> externalProblem(reference)?.let { "$page: $it" } }
        }
        val fromStyles = site.files.filter { it.endsWith(".css") }.flatMap { css ->
            cssReferences(site.root.resolve(css).readText()).mapNotNull { externalProblem(it)?.let { "$css: $it" } }
        }
        return fromPages + fromStyles
    }

    private fun externalProblem(reference: String): String? {
        val trimmed = reference.trim()
        if (trimmed.startsWith("//")) return "'$reference' names a host without a scheme"
        val uri = runCatching { URI(trimmed) }.getOrElse { return "'$reference' is not an address" }
        return when (uri.scheme?.lowercase()) {
            null -> null
            "https" -> if (uri.host == SITE_HOST || uri.host in ALLOWED_HOSTS) null else "'$reference' goes to a host not on the allow-list"
            "mailto" -> if (uri.schemeSpecificPart == CONTACT_ADDRESS) null else "'$reference' writes to an address other than $CONTACT_ADDRESS"
            else -> "'$reference' uses ${uri.scheme}:, only https: and mailto: are allowed"
        }
    }

    /**
     * Every page names its language, has a title, a description and a viewport; every language page
     * also has the four hreflang alternates plus `x-default` (English), each leading to the same
     * page in that language, and a language switch with a link to the same page in every language.
     */
    fun pageMetadata(site: Site): List<String> = site.pages.flatMap { (page, document) ->
        val language = site.languageOf(page)
        val problems = mutableListOf<String>()
        val lang = document.selectFirst("html")?.attr("lang").orEmpty()
        if (lang != (language ?: "en")) problems += "$page: <html lang=\"$lang\">, expected \"${language ?: "en"}\""
        if (document.title().isBlank()) problems += "$page: no title"
        if (document.selectFirst("meta[name=description]")?.attr("content").isNullOrBlank()) {
            problems += "$page: no description"
        }
        if (document.selectFirst("meta[name=viewport]") == null) problems += "$page: no viewport"
        if (language != null) {
            val samePage = page.removePrefix("$language/")
            for (alternate in LANGUAGES + "x-default") {
                val expected = "${if (alternate == "x-default") "en" else alternate}/$samePage"
                val links = document.select("link[rel=alternate][hreflang=$alternate]")
                if (links.none { site.target(page, it.attr("href")) == expected }) {
                    problems += "$page: no hreflang alternate \"$alternate\" leading to $expected"
                }
            }
            val switch = document.select("nav.lang-switch a[hreflang]")
            for (other in LANGUAGES) {
                val expected = "$other/$samePage"
                if (switch.none { it.attr("hreflang") == other && site.target(page, it.attr("href")) == expected }) {
                    problems += "$page: the language switch has no link to $expected"
                }
            }
        }
        problems
    }

    /**
     * A language page links only to pages of its own language. The exceptions are the links marked
     * with the other language's `hreflang` — the language switch and the alternates, `x-default`
     * leading to English. Assets
     * (stylesheet, fonts, images) belong to no language.
     */
    fun linksStayInTheirLanguage(site: Site): List<String> = site.pages.flatMap { (page, document) ->
        val language = site.languageOf(page) ?: return@flatMap emptyList()
        references(document).mapNotNull { (element, reference) ->
            val target = site.target(page, reference) ?: return@mapNotNull null
            if (!target.endsWith(".html")) return@mapNotNull null
            val targetLanguage = site.languageOf(target)
            when {
                targetLanguage == language -> null
                targetLanguage != null && element.attr("hreflang") == targetLanguage -> null
                targetLanguage == "en" && element.attr("hreflang") == "x-default" -> null
                else -> "$page: '$reference' leaves the ${language.uppercase()} pages"
            }
        }
    }

    /**
     * Every landing page has exactly one badge per store, in one of two states: "soon", which is no
     * link and holds none, or "live", a link to the store's official address. Per store, all four
     * languages are in the same state.
     */
    fun storeBadges(site: Site): List<String> {
        val problems = mutableListOf<String>()
        for ((store, officialUrl) in STORE_URLS) {
            val states = mutableMapOf<String, String>()
            for (language in LANGUAGES) {
                val page = "$language/index.html"
                val document = site.pages[page] ?: continue
                val badges = document.select("[data-store=$store]")
                if (badges.size != 1) {
                    problems += "$page: ${badges.size} $store badges, expected 1"
                    continue
                }
                val badge = badges.single()
                val state = badge.attr("data-state")
                states[language] = state
                when (state) {
                    "soon" -> if (badge.tagName() == "a" || badge.select("a").isNotEmpty() || badge.closest("a") != null) {
                        problems += "$page: the $store badge is \"soon\" but is or holds a link"
                    }
                    "live" -> if (badge.tagName() != "a" || !officialUrl.matches(badge.attr("href"))) {
                        problems += "$page: the live $store badge must be a link to ${officialUrl.pattern}, is <${badge.tagName()} href=\"${badge.attr("href")}\">"
                    }
                    else -> problems += "$page: the $store badge's data-state \"$state\" is neither \"soon\" nor \"live\""
                }
            }
            if (states.values.toSet().size > 1) {
                problems += "the $store badge differs between the languages: $states"
            }
        }
        return problems
    }

    /**
     * Every language page links the pages of [REQUIRED_PAGES] in its own language, so the privacy
     * policy, the deletion instructions and support are one tap away from anywhere on the site.
     */
    fun requiredPagesLinked(site: Site): List<String> = site.pages.flatMap { (page, document) ->
        val language = site.languageOf(page) ?: return@flatMap emptyList()
        val targets = references(document).mapNotNull { (_, reference) -> site.target(page, reference) }.toSet()
        REQUIRED_PAGES.map { "$language/$it" }.filterNot { it in targets }.map { "$page: no link to $it" }
    }

    /**
     * The four privacy policies are one policy: each has exactly one element carrying
     * `data-version` and `data-effective` (an ISO date), shows that version in its text, and all four
     * carry the same version and the same date. A content change raises both in every language.
     */
    fun privacyPoliciesInStep(site: Site): List<String> {
        val problems = mutableListOf<String>()
        val stamps = mutableMapOf<String, Pair<String, String>>()
        for (language in LANGUAGES) {
            val page = "$language/$PRIVACY_PAGE"
            val document = site.pages[page]
            if (document == null) {
                problems += "$page is missing"
                continue
            }
            val elements = document.select("[data-version], [data-effective]")
            if (elements.size != 1) {
                problems += "$page: ${elements.size} elements with data-version or data-effective, expected 1"
                continue
            }
            val element = elements.single()
            val version = element.attr("data-version").trim()
            val effective = element.attr("data-effective").trim()
            if (version.isEmpty()) problems += "$page: no data-version"
            if (runCatching { LocalDate.parse(effective) }.isFailure) {
                problems += "$page: data-effective \"$effective\" is not a date (yyyy-mm-dd)"
            }
            if (version.isNotEmpty() && version !in element.text()) {
                problems += "$page: the text \"${element.text()}\" does not show version $version"
            }
            stamps[language] = version to effective
        }
        if (stamps.values.toSet().size > 1) {
            problems += "the privacy policies differ in version or date: " +
                stamps.entries.joinToString { (language, stamp) -> "$language ${stamp.first} ${stamp.second}" }
        }
        return problems
    }

    /** The site's fonts are exactly :theme's font files, byte for byte, licence texts included. */
    fun fontsMatchTheme(siteFonts: Path, themeFonts: Path): List<String> {
        fun names(dir: Path): Set<String> =
            Files.list(dir).use { files -> files.asSequence().filter { it.isRegularFile() }.map { it.fileName.toString() }.toSet() }
        val site = names(siteFonts)
        val theme = names(themeFonts).filter { it.endsWith(".ttf") || it.endsWith(".txt") }.toSet()
        val missing = (theme - site).sorted().map { "fonts/$it is missing (it is in :theme)" }
        val extra = (site - theme).sorted().map { "fonts/$it is not one of :theme's fonts" }
        val changed = (site intersect theme).sorted().filterNot {
            siteFonts.resolve(it).readBytes().contentEquals(themeFonts.resolve(it).readBytes())
        }.map { "fonts/$it differs from :theme's copy" }
        return missing + extra + changed
    }

    private fun isRelative(reference: String): Boolean {
        val trimmed = reference.trim()
        return !trimmed.startsWith("/") && !trimmed.startsWith("#") && runCatching { URI(trimmed).scheme == null }.getOrDefault(false)
    }
}
