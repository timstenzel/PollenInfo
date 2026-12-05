package ch.stenzel.tim.polleninfo.core.push

import ch.stenzel.tim.polleninfo.core.result.Result
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import platform.Foundation.NSLog

/**
 * Sends every address [bridge] reports to the backend through [updater], on [scope] (app lifetime)
 * — the iPhone's counterpart of Android's `onRegistered`. Firebase reports the address at every
 * launch, so a registered device sends it once per launch; that also repairs an update that failed
 * before. Without a registered device the updater sends nothing. Failures are only logged, without
 * the address.
 */
fun forwardPushAddressChanges(bridge: IosPushBridge, updater: PushTokenUpdater, scope: CoroutineScope) {
    bridge.setOnAddressChanged { address ->
        scope.launch {
            val result = updater.updateToken(address)
            if (result is Result.Failure) {
                NSLog("PollenInfo: sending the new push address failed: %@", result.exception::class.simpleName)
            }
        }
    }
}
