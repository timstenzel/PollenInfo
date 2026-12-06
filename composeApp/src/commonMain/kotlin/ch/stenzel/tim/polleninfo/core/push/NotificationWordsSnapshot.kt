package ch.stenzel.tim.polleninfo.core.push

import ch.stenzel.tim.polleninfo.core.ui.format.DateWording
import ch.stenzel.tim.polleninfo.resources.Res
import ch.stenzel.tim.polleninfo.resources.allStringArrayResources
import ch.stenzel.tim.polleninfo.resources.allStringResources
import ch.stenzel.tim.polleninfo.resources.date_day_month
import ch.stenzel.tim.polleninfo.resources.date_months_full
import ch.stenzel.tim.polleninfo.resources.date_months_short
import ch.stenzel.tim.polleninfo.resources.date_weekdays_full
import ch.stenzel.tim.polleninfo.resources.date_weekdays_short
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.StringArrayResource
import org.jetbrains.compose.resources.StringResource

/**
 * Every text an alarm notification can be worded with, in one language, by resource key — raw, with
 * their `%1$s` placeholders: all `notification_`, `species_`, `severity_` and `date_` strings and the
 * `date_` arrays. The iPhone app takes it in its language and stores it in the App Group, because the
 * notification extension cannot load the resources of a chosen language itself (iOS ignores an
 * extension's own `AppleLanguages`, so its resources always follow the phone's language).
 *
 * [language] is the app language's tag the texts are in.
 */
@Serializable
data class NotificationWordsSnapshot(
    val language: String,
    val strings: Map<String, String>,
    val arrays: Map<String, List<String>>,
) {
    /**
     * The words to hand to [notificationText]. A text the snapshot lacks (taken by an older app
     * version) throws [NoSuchElementException], so the caller can fall back rather than word a
     * notification with a gap.
     */
    fun words(): NotificationWords = NotificationWords(
        strings = { resource, args -> string(resource.key).withArgs(args) },
        dates = DateWording(
            monthsFull = array(Res.array.date_months_full),
            monthsShort = array(Res.array.date_months_short),
            weekdaysFull = array(Res.array.date_weekdays_full),
            weekdaysShort = array(Res.array.date_weekdays_short),
            dayMonthPattern = string(Res.string.date_day_month.key),
        ),
    )

    private fun string(key: String): String = strings[key] ?: throw NoSuchElementException(key)

    private fun array(resource: StringArrayResource): List<String> =
        arrays[resource.key] ?: throw NoSuchElementException(resource.key)
}

/**
 * Takes a [NotificationWordsSnapshot] of the texts [string] and [array] return — the app's resources
 * in its current language on the phone, fakes in tests — labelled with [language].
 */
suspend fun takeNotificationWordsSnapshot(
    language: String,
    string: suspend (StringResource) -> String,
    array: suspend (StringArrayResource) -> List<String>,
): NotificationWordsSnapshot = NotificationWordsSnapshot(
    language = language,
    strings = Res.allStringResources
        .filterKeys { key -> SNAPSHOT_PREFIXES.any(key::startsWith) }
        .mapValues { (_, resource) -> string(resource) },
    arrays = Res.allStringArrayResources
        .filterKeys { key -> SNAPSHOT_PREFIXES.any(key::startsWith) }
        .mapValues { (_, resource) -> array(resource) },
)

/** The key prefixes of the texts [notificationText] and [DateWording] use. */
private val SNAPSHOT_PREFIXES = listOf("notification_", "species_", "severity_", "date_")

/** Fills `%1$s`-style placeholders as Compose's `getString(resource, args)` does. */
private fun String.withArgs(args: List<String>): String =
    PLACEHOLDER.replace(this) { match -> args[match.groupValues[1].toInt() - 1] }

private val PLACEHOLDER = Regex("""%(\d+)\$[ds]""")
