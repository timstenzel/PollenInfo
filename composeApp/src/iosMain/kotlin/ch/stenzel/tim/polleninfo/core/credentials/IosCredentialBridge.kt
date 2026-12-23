package ch.stenzel.tim.polleninfo.core.credentials

/**
 * The iPhone app's request to iOS to save a login, implemented in Swift
 * (`iosApp/iosApp/CredentialBridge.swift`), since the system's current API exists only there.
 * Exported to Swift through `MainViewController`'s signature; its member is listed in
 * `composeApp/objc-entry-points.txt`.
 */
interface IosCredentialBridge {

    /**
     * Asks the user whether to save [email] and [password]. [onAnswered] is called once, on any
     * thread, after the user has answered or when iOS showed nothing (e.g. no valid association).
     */
    fun save(email: String, password: String, onAnswered: () -> Unit)
}
