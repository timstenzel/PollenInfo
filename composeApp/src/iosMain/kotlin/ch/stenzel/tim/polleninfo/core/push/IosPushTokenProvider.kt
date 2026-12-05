package ch.stenzel.tim.polleninfo.core.push

import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The iPhone's push address through [IosPushBridge]: a failure is thrown, as on Android, so the
 * Alarms tab offers Retry. An answer that does not come in time — the APNs token never arrived —
 * fails the same way rather than leaving the tab loading. Checked by hand (`iosApp/CHECKLIST.md`).
 */
class IosPushTokenProvider(private val bridge: IosPushBridge) : PushTokenProvider {

    override suspend fun token(): String = withTimeoutOrNull(ADDRESS_TIMEOUT) {
        suspendCancellableCoroutine { continuation ->
            bridge.requestAddress { address, error ->
                // A late answer after the timeout is dropped.
                if (!continuation.isActive) return@requestAddress
                if (address != null) {
                    continuation.resume(address)
                } else {
                    continuation.resumeWithException(PushAddressException(error ?: NO_REASON))
                }
            }
        }
    } ?: throw PushAddressException(TIMED_OUT)

    private companion object {
        // Not withTimeout: its exception is a cancellation, which callers would pass on rather than
        // show as an error.
        val ADDRESS_TIMEOUT = 30.seconds
        const val NO_REASON = "no push address and no error"
        const val TIMED_OUT = "no push address in time"
    }
}

/** The push address could not be obtained; [message] is Firebase's or APNs' description. */
class PushAddressException(message: String) : Exception(message)
