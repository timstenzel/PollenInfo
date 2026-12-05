package ch.stenzel.tim.polleninfo

import ch.stenzel.tim.polleninfo.core.language.AppLanguage
import ch.stenzel.tim.polleninfo.core.push.ExtensionNotificationWords
import ch.stenzel.tim.polleninfo.core.push.SharedNotificationLanguage
import ch.stenzel.tim.polleninfo.core.push.wordAlarmNotification
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * The notification extension's entry point (`iosApp/NotificationService`): words an alarm push in
 * the app language, like Android's messaging service does.
 *
 * [userInfo] is the push's `userInfo`; the backend's data keys arrive there at the top level, and
 * only string values are kept. [appGroup] is the App Group the app shares its language and words in
 * (`SharedNotificationLanguage`); without one the push is worded in the phone's language.
 * [completion] receives the title and body, or two `nil`s if anything failed — the extension then
 * shows the push's own fallback text. It is called exactly once, on a background thread. Starts
 * neither Koin nor Compose UI.
 */
fun wordPushNotification(
    userInfo: Map<Any?, *>,
    appGroup: String?,
    completion: (title: String?, body: String?) -> Unit,
) {
    val data = userInfo.entries
        .mapNotNull { (key, value) -> if (key is String && value is String) key to value else null }
        .toMap()
    CoroutineScope(Dispatchers.Default).launch {
        // Nothing may escape into Swift: an exception there would end the extension's process.
        val text = try {
            val shared = appGroup?.takeIf { it.isNotEmpty() }?.let(::SharedNotificationLanguage)
            val language = shared?.language ?: AppLanguage.SYSTEM
            wordAlarmNotification(data, language, Clock.System, ExtensionNotificationWords(shared))
        } catch (e: Throwable) {
            null
        }
        completion(text?.title, text?.body)
    }
}
