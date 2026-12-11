package ch.stenzel.tim.polleninfo.server.account.domain

import ch.stenzel.tim.polleninfo.server.account.store.PasswordResetStore
import ch.stenzel.tim.polleninfo.server.account.store.UserStore
import ch.stenzel.tim.polleninfo.server.email.EmailSender
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Clock
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.minutes
import kotlin.time.toJavaDuration
import org.slf4j.Logger
import org.slf4j.LoggerFactory

/** How long a reset code stays valid after it was issued; exactly this long is still valid. */
val RESET_CODE_TTL = 15.minutes

/** The number of digits in a reset code. */
const val RESET_CODE_LENGTH = 6

/**
 * Password reset by email, with all of its rules; the routes stay thin.
 *
 * [request] never tells whether an address has an account: it returns the same way for every
 * address, and only an account's own address receives an email. The code is stored only as a hash.
 */
class PasswordResetService(
    private val users: UserStore,
    private val resets: PasswordResetStore,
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
     * The email is sent before this returns. A failed send is logged — without the address or the
     * code — and swallowed: the code stays stored, and the caller cannot tell.
     */
    suspend fun request(rawEmail: String, language: String?) {
        val address = AccountValidation.normalizeEmail(rawEmail) ?: return
        val userId = users.credentials(address)?.userId ?: return
        val now = clock.instant()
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
