package ch.stenzel.tim.polleninfo.core.push

/** Answers with [token], or throws [failure] if set, and counts how often a token was asked for. */
class FakePushTokenProvider(
    var token: String = "fcm-token-1",
    var failure: Exception? = null,
) : PushTokenProvider {

    var callCount: Int = 0
        private set

    override suspend fun token(): String {
        callCount++
        failure?.let { throw it }
        return token
    }
}
