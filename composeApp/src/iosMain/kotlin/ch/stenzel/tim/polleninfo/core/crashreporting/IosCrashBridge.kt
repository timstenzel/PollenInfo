package ch.stenzel.tim.polleninfo.core.crashreporting

/**
 * The iPhone app's Crashlytics collection switch, implemented in Swift (`iosApp/iosApp/CrashBridge.swift`),
 * which links the Crashlytics SDK. Exported to Swift through `MainViewController`'s signature; its
 * member is listed in `composeApp/objc-entry-points.txt`.
 */
interface IosCrashBridge {

    /**
     * Turns Crashlytics' collection on or off; Crashlytics persists the value for the next launch.
     * A Debug build keeps it off whatever it is given.
     */
    fun setCollectionEnabled(enabled: Boolean)
}
