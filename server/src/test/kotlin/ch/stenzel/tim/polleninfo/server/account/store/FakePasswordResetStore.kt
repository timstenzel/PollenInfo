package ch.stenzel.tim.polleninfo.server.account.store

import ch.stenzel.tim.polleninfo.server.account.domain.RESET_EMAIL_WINDOW
import ch.stenzel.tim.polleninfo.server.account.domain.UserId
import java.time.Instant
import kotlin.time.toJavaDuration

/**
 * Reset codes and sends in memory, for tests that need no database. [resetPassword] records the new
 * password hash in [passwords] and calls [onReset] where the real store deletes the sessions.
 */
class FakePasswordResetStore(private val onReset: (UserId) -> Unit = {}) : PasswordResetStore {

    val codes = mutableMapOf<UserId, StoredResetCode>()
    val sends = mutableListOf<Pair<UserId, Instant>>()
    val passwords = mutableMapOf<UserId, String>()

    override suspend fun issue(userId: UserId, codeHash: ByteArray, expiresAt: Instant, now: Instant) {
        codes[userId] = StoredResetCode(codeHash.copyOf(), expiresAt, failedAttempts = 0, createdAt = now)
        sends += userId to now
    }

    override suspend fun current(userId: UserId): StoredResetCode? = codes[userId]

    override suspend fun sendsAfter(userId: UserId, since: Instant): List<Instant> =
        sends.filter { (user, at) -> user == userId && at.isAfter(since) }.map { it.second }.sorted()

    override suspend fun recordFailure(userId: UserId, codeHash: ByteArray, burnAt: Int) {
        val code = codes[userId]?.takeIf { it.codeHash.contentEquals(codeHash) } ?: return
        val failed = code.failedAttempts + 1
        if (failed >= burnAt) {
            codes.remove(userId)
        } else {
            codes[userId] = StoredResetCode(code.codeHash, code.expiresAt, failed, code.createdAt)
        }
    }

    override suspend fun resetPassword(
        userId: UserId,
        codeHash: ByteArray,
        maxFailedAttempts: Int,
        now: Instant,
        newPasswordHash: String,
    ): Boolean {
        val code = codes[userId] ?: return false
        val usable = code.codeHash.contentEquals(codeHash) &&
            code.failedAttempts < maxFailedAttempts &&
            !code.expiresAt.isBefore(now)
        if (!usable) return false
        codes.remove(userId)
        passwords[userId] = newPasswordHash
        onReset(userId)
        return true
    }

    override suspend fun pruneExpired(now: Instant): Int {
        val expired = codes.filterValues { it.expiresAt.isBefore(now) }.keys
        expired.forEach { codes.remove(it) }
        val sendsUpTo = now.minus(RESET_EMAIL_WINDOW.toJavaDuration())
        val old = sends.filter { !it.second.isAfter(sendsUpTo) }
        sends.removeAll(old)
        return expired.size + old.size
    }
}
