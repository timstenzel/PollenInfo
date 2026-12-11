package ch.stenzel.tim.polleninfo.server.account.store

import ch.stenzel.tim.polleninfo.server.account.domain.UserId
import ch.stenzel.tim.polleninfo.server.alarm.store.toTimestamp
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greaterEq
import org.jetbrains.exposed.v1.core.less
import org.jetbrains.exposed.v1.core.plus
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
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

    /**
     * Counts one wrong try against [userId]'s code — only while it is still the one hashed as
     * [codeHash], so a code issued in the meantime keeps a clean count — and deletes it once its
     * failed attempts reach [burnAt]. One transaction; the increment is a single `UPDATE`, so parallel
     * tries cannot pass the cap.
     */
    suspend fun recordFailure(userId: UserId, codeHash: ByteArray, burnAt: Int)

    /**
     * Uses [userId]'s code to set a new password: if it is still the one hashed as [codeHash], has
     * fewer than [maxFailedAttempts] failed attempts and expires at or after [now], deletes it, stores
     * [newPasswordHash] and deletes **every** session of the account — all in one transaction — and
     * returns `true`. Otherwise nothing changes and the answer is `false`, so a code can be used once
     * only, even by two tries at the same moment.
     */
    suspend fun resetPassword(
        userId: UserId,
        codeHash: ByteArray,
        maxFailedAttempts: Int,
        now: Instant,
        newPasswordHash: String,
    ): Boolean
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

    override suspend fun recordFailure(userId: UserId, codeHash: ByteArray, burnAt: Int) {
        withContext(Dispatchers.IO) {
            transaction(database) {
                val sameCode = (PasswordResetCodesTable.userId eq userId.value) and
                    (PasswordResetCodesTable.codeHash eq codeHash)
                PasswordResetCodesTable.update({ sameCode }) {
                    it[failedAttempts] = failedAttempts + 1
                }
                PasswordResetCodesTable.deleteWhere { sameCode and (failedAttempts greaterEq burnAt) }
            }
        }
    }

    override suspend fun resetPassword(
        userId: UserId,
        codeHash: ByteArray,
        maxFailedAttempts: Int,
        now: Instant,
        newPasswordHash: String,
    ): Boolean = withContext(Dispatchers.IO) {
        transaction(database) {
            // Deleting the code is the check: of two tries with the same code only one deletes it.
            val used = PasswordResetCodesTable.deleteWhere {
                (PasswordResetCodesTable.userId eq userId.value) and
                    (PasswordResetCodesTable.codeHash eq codeHash) and
                    (failedAttempts less maxFailedAttempts) and
                    (expiresAt greaterEq now.toTimestamp())
            } > 0
            if (used) {
                UsersTable.update({ UsersTable.id eq userId.value }) { it[passwordHash] = newPasswordHash }
                SessionsTable.deleteWhere { SessionsTable.userId eq userId.value }
            }
            used
        }
    }
}
