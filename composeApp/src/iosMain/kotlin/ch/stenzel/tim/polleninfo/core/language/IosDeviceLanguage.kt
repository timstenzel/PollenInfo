package ch.stenzel.tim.polleninfo.core.language

import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages

/**
 * The first of `NSLocale.preferredLanguages`. Asked only for [AppLanguage.SYSTEM], when the app has
 * no `AppleLanguages` of its own (`IosLanguageRepository` removes the key), so it is the device's.
 */
class IosDeviceLanguage : DeviceLanguage {
    override fun tag(): String? = NSLocale.preferredLanguages.firstOrNull() as? String
}
