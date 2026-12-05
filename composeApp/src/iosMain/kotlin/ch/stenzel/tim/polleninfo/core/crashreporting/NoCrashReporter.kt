package ch.stenzel.tim.polleninfo.core.crashreporting

/**
 * iOS reports no crashes yet (that needs the native Firebase SDK in the iPhone app), so Settings
 * shows no switch — checked on the Simulator: no Privacy section.
 */
class NoCrashReporter : CrashReporter {
    override val isAvailable: Boolean = false

    override fun setEnabled(enabled: Boolean) = Unit
}
