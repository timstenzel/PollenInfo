package ch.stenzel.tim.polleninfo.core.push

/**
 * The iPhone's push address, as the Swift app delegate gets it from Firebase Messaging
 * (`iosApp/iosApp/PollenInfoApp.swift`), which shared code cannot link against. Exported to Swift
 * through `MainViewController`'s signature; the callbacks keep `suspend` off the boundary.
 *
 * The address is the Firebase Installation ID, registered with FCM, as on Android.
 */
interface IosPushBridge {

    /**
     * Registers this install with FCM and answers once with its address, or with `nil` and a
     * description of the failure (no APNs token, no network). [completion] may run on any thread.
     */
    fun requestAddress(completion: (address: String?, error: String?) -> Unit)

    /**
     * [listener] receives the address whenever Firebase reports it — at every launch and after it
     * changed (reinstall, restore, refresh). The latest address known before the call is handed to
     * it at once. Set once, at start-up; may run on any thread.
     */
    fun setOnAddressChanged(listener: (address: String) -> Unit)
}
