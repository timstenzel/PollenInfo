package ch.stenzel.tim.polleninfo.core.push

import ch.stenzel.tim.polleninfo.core.language.AppLanguage
import ch.stenzel.tim.polleninfo.core.ui.format.DateWording
import kotlin.time.Clock

/** The words of one language an alarm notification is written with. */
class NotificationWords(val strings: NotificationStrings, val dates: DateWording)

/**
 * Gives the [NotificationWords] of an explicitly chosen language — the app's resources in that
 * language on the phone, marker strings in tests. [AppLanguage.SYSTEM] means the phone's language.
 */
fun interface NotificationWordsLoader {
    suspend fun load(language: AppLanguage): NotificationWords
}

/**
 * The title and body of an alarm notification for its data payload, in [language] rather than the
 * language the process happens to run in: [parseAlarmPayload] then [notificationText], so a payload
 * reads the same on every platform. Used by the iPhone's notification extension, which runs apart
 * from the app and learns the app language from the App Group.
 */
suspend fun wordAlarmNotification(
    data: Map<String, String>,
    language: AppLanguage,
    clock: Clock,
    words: NotificationWordsLoader,
): NotificationText {
    val content = parseAlarmPayload(data)
    val loaded = words.load(language)
    return notificationText(content, loaded.dates, clock, loaded.strings)
}
