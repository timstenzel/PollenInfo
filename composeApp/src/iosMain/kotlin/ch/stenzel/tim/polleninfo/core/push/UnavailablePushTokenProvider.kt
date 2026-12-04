package ch.stenzel.tim.polleninfo.core.push

/**
 * iOS has no push leg yet (that needs APNs and Firebase on iOS), so there is never a token. The
 * Alarms tab says so instead of registering a device that could never be reached — checked on the
 * Simulator (`iosApp/CHECKLIST.md`).
 */
class UnavailablePushTokenProvider : PushTokenProvider {
    override suspend fun token(): PushTokenResult = PushTokenResult.Unavailable
}
