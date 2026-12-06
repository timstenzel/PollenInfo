package ch.stenzel.tim.polleninfo.core.push

/**
 * The address the backend sends this install's push notifications to.
 *
 * A plain interface bound in `platformModule`, like `CoarseLocationProvider`: only the
 * implementation differs between platforms, not the shape.
 */
interface PushTokenProvider {

    /**
     * This install's current push address. Every supported platform can receive push, so there is
     * always one; a failure to obtain it — no network, Play services or APNs busy — is thrown, so
     * the caller treats it as an error worth retrying.
     */
    suspend fun token(): String
}
