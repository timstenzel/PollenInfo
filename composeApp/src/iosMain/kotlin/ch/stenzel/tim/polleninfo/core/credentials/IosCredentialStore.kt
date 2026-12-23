package ch.stenzel.tim.polleninfo.core.credentials

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * The iPhone's password manager. Saving is asked for through the Swift app's [bridge]; it needs the
 * app's Associated Domains and the website's association file (`.claude/rules/ios-wrapper.md`),
 * without which iOS shows nothing and [save] simply returns.
 *
 * There is nothing to [offer] from code: iOS offers a saved login above the keyboard, from the text
 * fields' content types. Checked by hand (`iosApp/CHECKLIST.md`).
 */
class IosCredentialStore(private val bridge: IosCredentialBridge) : CredentialStore {

    override suspend fun save(email: String, password: String) = suspendCancellableCoroutine { continuation ->
        bridge.save(email, password) { continuation.resume(Unit) }
    }

    override suspend fun offer(): SavedCredential? = null
}
