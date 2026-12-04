package ch.stenzel.tim.polleninfo.core.language

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
 * Checked on the Simulator (`iosApp/CHECKLIST.md`): choosing Deutsch switches every screen at once
 * and survives a relaunch; "System default" returns to the device language.
 */
class IosLanguageRepository : LanguageRepository {
    private val defaults = NSUserDefaults.standardUserDefaults

    private val _language = MutableStateFlow(read())

    /** The language last chosen, for the root to recompose the app when it changes. */
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    override val current: AppLanguage
        get() = read()

    override fun set(language: AppLanguage) {
        val tag = language.tag
        if (tag == null) defaults.removeObjectForKey(APPLE_LANGUAGES) else defaults.setObject(listOf(tag), APPLE_LANGUAGES)
        _language.value = language
    }

    private fun read(): AppLanguage {
        val domain = NSBundle.mainBundle.bundleIdentifier?.let { defaults.persistentDomainForName(it) }
        val languages = domain?.get(APPLE_LANGUAGES) as? List<*>
        return AppLanguage.fromTag(languages?.firstOrNull() as? String)
    }
}

private const val APPLE_LANGUAGES = "AppleLanguages"
