package ch.stenzel.tim.polleninfo.core.language

import ch.stenzel.tim.polleninfo.core.console.writeToConsole
import ch.stenzel.tim.polleninfo.core.push.SharedNotificationLanguage
import ch.stenzel.tim.polleninfo.core.push.takeNotificationWordsSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.getStringArray
import platform.Foundation.NSBundle
import platform.Foundation.NSUserDefaults

/**
 * The app language as the app's own `AppleLanguages` default. iOS reads it at launch for its own
 * text (e.g. the location prompt, which keeps the device language — an accepted limitation), but
 * `NSLocale.preferredLanguages`, and with it Compose's `Locale.current` and the string resources,
 * follow it at once. [language] tells the root to recompose the whole app (`MainViewController`), so
 * every screen switches immediately. [AppLanguage.SYSTEM] removes the key, and the device's language
 * list applies again.
 *
 * [current] reads the app's own domain only: `standardUserDefaults` would also answer from the
 * global domain, where `AppleLanguages` is the device's list, and "System default" would then read
 * back as the device language.
 *
 * The choice is also shared with the notification extension through the App Group
 * ([SharedNotificationLanguage], the group named by `APP_GROUP` in `Info.plist`): the language and,
 * for a chosen one, a snapshot of the notification texts in it, taken here in the app — the
 * extension cannot load the resources of a chosen language itself. Shared on every change and once
 * at start, so a choice made before the extension existed, or an app update's new texts, reach it
 * too. "System default" removes both.
 *
 * Checked on the Simulator (`iosApp/CHECKLIST.md`): choosing Deutsch switches every screen at once
 * and survives a relaunch; "System default" returns to the device language.
 */
class IosLanguageRepository : LanguageRepository {
    private val defaults = NSUserDefaults.standardUserDefaults

    private val shared: SharedNotificationLanguage? =
        (NSBundle.mainBundle.objectForInfoDictionaryKey(APP_GROUP_KEY) as? String)
            ?.takeIf { it.isNotEmpty() }
            ?.let(::SharedNotificationLanguage)

    /** Takes the snapshots; lives as long as the app, like this repository (a Koin `single`). */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _language = MutableStateFlow(read().also(::share))

    /** The language last chosen, for the root to recompose the app when it changes. */
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    override val current: AppLanguage
        get() = read()

    override fun set(language: AppLanguage) {
        val tag = language.tag
        if (tag == null) defaults.removeObjectForKey(APPLE_LANGUAGES) else defaults.setObject(listOf(tag), APPLE_LANGUAGES)
        share(language)
        _language.value = language
    }

    /**
     * Shares [language] and, for a chosen one, its notification texts — read after `AppleLanguages`
     * is set, so the resources already answer in it. A failure is logged, not thrown: the extension
     * then words in the phone's language until the next start.
     */
    private fun share(language: AppLanguage) {
        val shared = shared ?: return
        shared.shareLanguage(language)
        val tag = language.tag ?: return
        scope.launch {
            try {
                shared.shareWords(takeNotificationWordsSnapshot(tag, { getString(it) }, { getStringArray(it) }))
            } catch (e: Exception) {
                writeToConsole("PollenInfo: notification words not shared: $e")
            }
        }
    }

    private fun read(): AppLanguage {
        val domain = NSBundle.mainBundle.bundleIdentifier?.let { defaults.persistentDomainForName(it) }
        val languages = domain?.get(APPLE_LANGUAGES) as? List<*>
        return AppLanguage.fromTag(languages?.firstOrNull() as? String)
    }
}

private const val APPLE_LANGUAGES = "AppleLanguages"
private const val APP_GROUP_KEY = "APP_GROUP"
