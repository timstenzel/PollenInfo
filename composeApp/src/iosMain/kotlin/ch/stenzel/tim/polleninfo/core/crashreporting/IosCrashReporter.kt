package ch.stenzel.tim.polleninfo.core.crashreporting

/**
 * Crashlytics on the iPhone, through the Swift app's [bridge]. Settings shows the privacy switch;
 * [CrashReportingSync] passes the stored choice on. Debug builds never report: `Info.plist` turns
 * collection off and the Swift bridge never turns it on in Debug (a runtime call would override the
 * `Info.plist` value). Checked by hand (`deploy/README.md`, "iPhone: crash reporting manual check").
 */
class IosCrashReporter(private val bridge: IosCrashBridge) : CrashReporter {

    override val isAvailable: Boolean = true

    override fun setEnabled(enabled: Boolean) = bridge.setCollectionEnabled(enabled)
}
