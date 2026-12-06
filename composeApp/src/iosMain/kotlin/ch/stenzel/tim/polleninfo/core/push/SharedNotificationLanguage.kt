package ch.stenzel.tim.polleninfo.core.push

import ch.stenzel.tim.polleninfo.core.language.AppLanguage
import ch.stenzel.tim.polleninfo.core.ui.format.loadDateWording
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.getString
import platform.Foundation.NSUserDefaults

/**
 * What the app shares with its notification extension through the App Group's defaults
 * ([groupName], `APP_GROUP` in both `Info.plist`s): the app language's tag ([KEY_LANGUAGE], none for
 * "System default") and a [NotificationWordsSnapshot] in that language ([KEY_WORDS], JSON). The app
 * writes both (`IosLanguageRepository`), the extension only reads. Checked by hand
 * (`iosApp/CHECKLIST.md`).
 */
class SharedNotificationLanguage(groupName: String) {
    private val defaults = NSUserDefaults(suiteName = groupName)

    /** The app language the app last shared. */
    val language: AppLanguage
        get() = AppLanguage.fromTag(defaults.stringForKey(KEY_LANGUAGE))

    /** The words the app last shared, or `null` if there are none or they cannot be read. */
    val snapshot: NotificationWordsSnapshot?
        get() = defaults.stringForKey(KEY_WORDS)?.let { json ->
            try {
                Json.decodeFromString<NotificationWordsSnapshot>(json)
            } catch (e: SerializationException) {
                null
            } catch (e: IllegalArgumentException) {
                null
            }
        }

    /** Shares [language]; "System default" removes the language and the words. */
    fun shareLanguage(language: AppLanguage) {
        val tag = language.tag
        if (tag == null) {
            defaults.removeObjectForKey(KEY_LANGUAGE)
            defaults.removeObjectForKey(KEY_WORDS)
        } else {
            defaults.setObject(tag, KEY_LANGUAGE)
        }
    }

    /** Shares [words], if they are in the language shared now — a later choice wins over a slow earlier one. */
    fun shareWords(words: NotificationWordsSnapshot) {
        if (words.language == defaults.stringForKey(KEY_LANGUAGE)) {
            defaults.setObject(Json.encodeToString(words), KEY_WORDS)
        }
    }

    private companion object {
        const val KEY_LANGUAGE = "appLanguage"
        const val KEY_WORDS = "notificationWords"
    }
}

/**
 * The words for the notification extension. A chosen language comes from the app's snapshot in that
 * language; "System default" — or a choice without a matching snapshot yet — from the resources, which
 * in the extension always follow the phone's language (iOS ignores an extension's own
 * `AppleLanguages`).
 */
internal class ExtensionNotificationWords(private val shared: SharedNotificationLanguage?) : NotificationWordsLoader {
    override suspend fun load(language: AppLanguage): NotificationWords {
        val tag = language.tag
        val snapshot = if (tag == null) null else shared?.snapshot?.takeIf { it.language == tag }
        return snapshot?.words() ?: NotificationWords(
            strings = { resource, args -> getString(resource, *args.toTypedArray()) },
            dates = loadDateWording(),
        )
    }
}
