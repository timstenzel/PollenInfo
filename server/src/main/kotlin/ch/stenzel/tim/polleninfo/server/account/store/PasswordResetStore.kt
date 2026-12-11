package ch.stenzel.tim.polleninfo.server.account.store

import ch.stenzel.tim.polleninfo.server.account.domain.UserId
import ch.stenzel.tim.polleninfo.server.alarm.store.toTimestamp
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.upsert

/**
 * The password-reset codes, at most one per account, and the record of the reset emails sent. Only
 * a code's hash is ever stored; the rules (validity, attempts, email limits) live in
 * `PasswordResetService`.
 */
interface PasswordResetStore {

    /**
     * Stores [codeHash] as [userId]'s code, valid until [expiresAt], with no failed attempts —
     * replacing any earlier code, so only the latest one works — and records a reset email sent at
     * [now]. Both in one transaction.
     */
    suspend fun issue(userId: UserId, codeHash: ByteArray, expiresAt: Instant, now: Instant)

    /** [userId]'s code, expired or not, or `null` if there is none. */
    suspend fun current(userId: UserId): StoredResetCode?
}

/** A stored reset code. Never prints the hash. */
class StoredResetCode(
    val codeHash: ByteArray,
    val expiresAt: Instant,
    val failedAttempts: Int,
    val createdAt: Instant,
) {
    override fun toString(): String =
        "StoredResetCode(expiresAt=$expiresAt, failedAttempts=$failedAttempts, createdAt=$createdAt)"
}

class ExposedPasswordResetStore(private val database: Database) : PasswordResetStore {

    override suspend fun issue(userId: UserId, codeHash: ByteArray, expiresAt: Instant, now: Instant) {
        withContext(Dispatchers.IO) {
            transaction(database) {
                PasswordResetCodesTable.upsert {
                    it[PasswordResetCodesTable.userId] = userId.value
                    it[PasswordResetCodesTable.codeHash] = codeHash
                    it[PasswordResetCodesTable.expiresAt] = expiresAt.toTimestamp()
                    it[failedAttempts] = 0
                    it[createdAt] = now.toTimestamp()
                }
                PasswordResetSendsTable.insert {
                    it[PasswordResetSendsTable.userId] = userId.value
                    it[sentAt] = now.toTimestamp()
                }
            }
        }
    }

    override suspend fun current(userId: UserId): StoredResetCode? = withContext(Dispatchers.IO) {
        transaction(database) {
            PasswordResetCodesTable
                .select(
                    PasswordResetCodesTable.codeHash,
                    PasswordResetCodesTable.expiresAt,
                    PasswordResetCodesTable.failedAttempts,
                    PasswordResetCodesTable.createdAt,
                )
                .where { PasswordResetCodesTable.userId eq userId.value }
                .singleOrNull()
                ?.let {
                    StoredResetCode(
                        codeHash = it[PasswordResetCodesTable.codeHash],
                        expiresAt = it[PasswordResetCodesTable.expiresAt].toInstant(),
                        failedAttempts = it[PasswordResetCodesTable.failedAttempts],
                        createdAt = it[PasswordResetCodesTable.createdAt].toInstant(),
                    )
                }
        }
    }
}
