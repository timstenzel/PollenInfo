package ch.stenzel.tim.polleninfo.core.language

import android.content.res.Resources

/**
 * The device's first language from the system configuration — not the app's own per-app locale,
 * which AppCompat applies to the activity's resources and `Locale.getDefault()` alone.
 */
class AndroidDeviceLanguage : DeviceLanguage {
    override fun tag(): String? = Resources.getSystem().configuration.locales.get(0)?.language
}
