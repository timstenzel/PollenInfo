package ch.stenzel.tim.polleninfo.server.account.domain

import ch.stenzel.tim.polleninfo.server.account.store.PasswordResetStore
import ch.stenzel.tim.polleninfo.server.account.store.SessionStore
import ch.stenzel.tim.polleninfo.server.account.store.UserStore
import ch.stenzel.tim.polleninfo.server.email.EmailSender
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Clock
import java.time.Instant
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toJavaDuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.slf4j.Logger
import org.slf4j.LoggerFactory

/** How long a reset code stays valid after it was issued; exactly this long is still valid. */
val RESET_CODE_TTL = 15.minutes

/** The number of digits in a reset code. */
const val RESET_CODE_LENGTH = 6

/** Wrong tries a code survives: the one that reaches this number deletes it. */
const val MAX_RESET_ATTEMPTS = 5

/** The least time between two reset emails to one account; exactly this long after the last is allowed. */
val RESET_RESEND_INTERVAL = 60.seconds

/** The most reset emails to one account within [RESET_EMAIL_WINDOW]. */
const val MAX_RESET_EMAILS_PER_DAY = 5

/** How long a sent reset email counts against [MAX_RESET_EMAILS_PER_DAY]: while it is younger than this. */
val RESET_EMAIL_WINDOW = 24.hours

/** What confirming a reset came to. */
sealed interface ConfirmResult {

    /** The password was changed, every earlier session ended; [token] logs this phone in. */
    data class Reset(val token: SessionToken) : ConfirmResult

    /** The new password breaks a rule; [message] says which. The code and its tries are untouched. */
    data class InvalidPassword(val message: String) : ConfirmResult

    /** No account, no code, an expired, used or burned one, or a wrong one — one answer for all. */
    data object InvalidCode : ConfirmResult
}

/**
 * Password reset by email, with all of its rules; the routes stay thin.
 *
 * [request] never tells whether an address has an account: it returns the same way for every
 * address, and only an account's own address receives an email. The code is stored only as a hash.
 * [confirm] sets the new password with the code, ends every session and logs this phone in.
 */
class PasswordResetService(
    private val users: UserStore,
    private val sessions: SessionStore,
    private val resets: PasswordResetStore,
    private val hasher: PasswordHasher,
    private val email: EmailSender,
    private val templates: ResetEmailTemplates,
    private val clock: Clock,
    private val random: SecureRandom = SecureRandom(),
    private val logger: Logger = LoggerFactory.getLogger(PasswordResetService::class.java),
) {

    /**
     * Issues a new code for the account of [rawEmail], if there is one, replacing any earlier code,
     * and emails it in [language] (see [ResetEmailTemplates.render]). An address that cannot be one
     * or has no account gets nothing.
     *
     * Emails to one account are limited, silently: none within [RESET_RESEND_INTERVAL] of the last
     * one and at most [MAX_RESET_EMAILS_PER_DAY] within [RESET_EMAIL_WINDOW]. Over a limit no code is
     * issued, the earlier one stays valid, and the caller cannot tell either.
     *
     * The email is sent before this returns. A failed send is logged — without the address or the
     * code — and swallowed: the code stays stored, and the caller cannot tell.
     */
    suspend fun request(rawEmail: String, language: String?) {
        val address = AccountValidation.normalizeEmail(rawEmail) ?: return
        val userId = users.credentials(address)?.userId ?: return
        val now = clock.instant()
        if (overEmailLimit(userId, now)) return
        val code = random.nextInt(CODE_BOUND).toString().padStart(RESET_CODE_LENGTH, '0')
        resets.issue(userId, resetCodeHash(userId, code), now.plus(RESET_CODE_TTL.toJavaDuration()), now)
        try {
            email.send(address, templates.render(language, code))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Neither the address nor the code; the exception's class says what failed, while its
            // message might quote the address.
            logger.warn("A password-reset email could not be sent: {}", e.javaClass.name)
        }
    }

    /**
     * Sets [newPassword] for the account of [rawEmail] if [code] is its current code: issued at most
     * [RESET_CODE_TTL] ago, fewer than [MAX_RESET_ATTEMPTS] wrong tries, not yet used. Then every
     * session of the account is ended — other phones are logged out — and a new one is created.
     *
     * The password is checked first, so a refused one costs no try. A wrong code (including one that
     * is not six digits) counts a try; the [MAX_RESET_ATTEMPTS]th deletes the code. Every way the code
     * can fail is the same [ConfirmResult.InvalidCode], unknown address included.
     */
    suspend fun confirm(rawEmail: String, code: String, newPassword: String): ConfirmResult {
        AccountValidation.passwordProblem(newPassword)?.let { return ConfirmResult.InvalidPassword(it) }
        val userId = AccountValidation.normalizeEmail(rawEmail)
            ?.let { users.credentials(it) }
            ?.userId
            ?: return ConfirmResult.InvalidCode
        val stored = resets.current(userId) ?: return ConfirmResult.InvalidCode
        val now = clock.instant()
        if (stored.expiresAt.isBefore(now) || stored.failedAttempts >= MAX_RESET_ATTEMPTS) {
            return ConfirmResult.InvalidCode
        }
        if (!MessageDigest.isEqual(resetCodeHash(userId, code), stored.codeHash)) {
            resets.recordFailure(userId, stored.codeHash, burnAt = MAX_RESET_ATTEMPTS)
            return ConfirmResult.InvalidCode
        }
        // Argon2id is deliberately expensive; keep it off the request threads.
        val passwordHash = withContext(Dispatchers.Default) { hasher.hash(newPassword) }
        val reset = resets.resetPassword(userId, stored.codeHash, MAX_RESET_ATTEMPTS, now, passwordHash)
        if (!reset) return ConfirmResult.InvalidCode
        return ConfirmResult.Reset(sessions.create(userId, now))
    }

    /**
     * Whether another email to [userId] at [now] would break a limit. Checked before issuing, not in
     * one transaction with it: two requests at the same moment may both pass, which the per-address
     * rate limit bounds — the limits protect an inbox and the email quota, not a secret.
     */
    private suspend fun overEmailLimit(userId: UserId, now: Instant): Boolean {
        val sends = resets.sendsAfter(userId, now.minus(RESET_EMAIL_WINDOW.toJavaDuration()))
        if (sends.size >= MAX_RESET_EMAILS_PER_DAY) return true
        val last = sends.lastOrNull() ?: return false
        return now.isBefore(last.plus(RESET_RESEND_INTERVAL.toJavaDuration()))
    }

    private companion object {
        const val CODE_BOUND = 1_000_000
    }
}

/**
 * The SHA-256 over [userId] and [code] — what is stored instead of the code. The user id makes equal
 * codes of two accounts hash differently.
 */
fun resetCodeHash(userId: UserId, code: String): ByteArray {
    val id = ByteBuffer.allocate(UUID_BYTES)
        .putLong(userId.value.mostSignificantBits)
        .putLong(userId.value.leastSignificantBits)
        .array()
    return MessageDigest.getInstance("SHA-256").run {
        update(id)
        update(code.toByteArray(Charsets.UTF_8))
        digest()
    }
}

private const val UUID_BYTES = 16
