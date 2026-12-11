package ch.stenzel.tim.polleninfo.server.account.store

import ch.stenzel.tim.polleninfo.server.account.domain.UserId
import java.time.Instant

/** Reset codes and sends in memory, for tests that need no database. */
class FakePasswordResetStore : PasswordResetStore {

    val codes = mutableMapOf<UserId, StoredResetCode>()
    val sends = mutableListOf<Pair<UserId, Instant>>()

    override suspend fun issue(userId: UserId, codeHash: ByteArray, expiresAt: Instant, now: Instant) {
        codes[userId] = StoredResetCode(codeHash.copyOf(), expiresAt, failedAttempts = 0, createdAt = now)
        sends += userId to now
    }

    override suspend fun current(userId: UserId): StoredResetCode? = codes[userId]
}
