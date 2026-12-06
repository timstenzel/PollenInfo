package ch.stenzel.tim.polleninfo.core.crashreporting

import co.touchlab.crashkios.crashlytics.enableCrashlytics
import co.touchlab.crashkios.crashlytics.setCrashlyticsUnhandledExceptionHook

/**
 * Reports an unhandled Kotlin exception as a fatal Crashlytics crash with its Kotlin frames
 * (CrashKiOS), and nothing else: no handled exceptions, no keys, no logs, no user id. Whether a
 * report is sent is Crashlytics' collection switch ([IosCrashReporter]). Called once at start-up,
 * after the Swift app has started Firebase. The notification extension never calls it, so it links
 * the framework without the Crashlytics SDK.
 */
fun installKotlinCrashReporting() {
    enableCrashlytics()
    setCrashlyticsUnhandledExceptionHook()
}
