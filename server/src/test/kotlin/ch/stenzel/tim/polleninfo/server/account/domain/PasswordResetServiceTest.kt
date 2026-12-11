package ch.stenzel.tim.polleninfo.server.account.domain

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import ch.stenzel.tim.polleninfo.server.account.store.FakePasswordResetStore
import ch.stenzel.tim.polleninfo.server.account.store.RegisterResult
import ch.stenzel.tim.polleninfo.server.account.store.StoredCredentials
import ch.stenzel.tim.polleninfo.server.account.store.UserStore
import ch.stenzel.tim.polleninfo.server.email.FakeEmailSender
import ch.stenzel.tim.polleninfo.server.pollen.measurement.MutableClock
import java.io.IOException
import java.security.SecureRandom
import java.time.Duration
import java.time.Instant
import java.util.UUID
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import org.slf4j.LoggerFactory

class PasswordResetServiceTest {

    private val users = FakeUserStore()
    private val resets = FakePasswordResetStore()
    private val sender = FakeEmailSender()
    private val templates = ResetEmailTemplates()
    private val clock = MutableClock(Instant.parse("2026-10-12T08:30:00Z"))
    private val logger = LoggerFactory.getLogger("PasswordResetServiceTest") as Logger
    private val appender = ListAppender<ILoggingEvent>()

    private val service = PasswordResetService(
        users = users,
        resets = resets,
        email = sender,
        templates = templates,
        clock = clock,
        random = SecureRandom.getInstance("SHA1PRNG").apply { setSeed(42L) },
        logger = logger,
    )

    @BeforeTest
    fun captureLog() {
        appender.start()
        logger.addAppender(appender)
    }

    @AfterTest
    fun releaseLog() {
        logger.detachAppender(appender)
        appender.stop()
    }

    /** The six-digit code of the last email sent. */
    private fun lastCode(): String =
        assertNotNull(Regex("\\b\\d{6}\\b").find(sender.sent.last().message.subject)).value

    @Test
    fun `an address without an account gets no email and no code`() = runTest {
        users.add("tim@example.com")

        service.request("anna@example.com", "en")

        assertTrue(sender.sent.isEmpty())
        assertTrue(resets.codes.isEmpty())
    }

    @Test
    fun `an address that cannot be one gets no email`() = runTest {
        service.request("not an address", "en")

        assertTrue(sender.sent.isEmpty())
    }

    @Test
    fun `a request sends one email to the normalised address in the requested language with a six-digit code`() =
        runTest {
            users.add("tim@example.com")

            service.request("  Tim@Example.COM ", "de")

            val sent = sender.sent.single()
            assertEquals("tim@example.com", sent.to)
            val code = lastCode()
            assertEquals(templates.render("de", code), sent.message)
        }

    @Test
    fun `the code is stored as its hash only and valid for 15 minutes from the request`() = runTest {
        val id = users.add("tim@example.com")

        service.request("tim@example.com", "en")

        val stored = assertNotNull(resets.codes[id])
        val code = lastCode()
        assertContentEquals(resetCodeHash(id, code), stored.codeHash)
        assertFalse(stored.codeHash.contentEquals(code.toByteArray()))
        assertEquals(clock.now.plus(Duration.ofMinutes(15)), stored.expiresAt)
        assertEquals(0, stored.failedAttempts)
    }

    @Test
    fun `a second request replaces the first code`() = runTest {
        val id = users.add("tim@example.com")
        service.request("tim@example.com", "en")
        val first = lastCode()

        clock.advanceBy(Duration.ofMinutes(2))
        service.request("tim@example.com", "en")

        assertEquals(2, sender.sent.size)
        val second = lastCode()
        assertContentEquals(resetCodeHash(id, second), assertNotNull(resets.codes[id]).codeHash)
        if (first != second) assertFalse(resetCodeHash(id, first).contentEquals(resets.codes.getValue(id).codeHash))
        assertEquals(clock.now.plus(Duration.ofMinutes(15)), resets.codes.getValue(id).expiresAt)
    }

    @Test
    fun `codes are always six digits including leading zeros`() = runTest {
        users.add("tim@example.com")

        repeat(50) { service.request("tim@example.com", "en") }

        sender.sent.forEach { assertTrue(Regex(": \\d{6}$").containsMatchIn(it.message.subject), it.message.subject) }
    }

    @Test
    fun `the same code of two accounts hashes differently`() {
        val a = UserId(UUID.randomUUID())
        val b = UserId(UUID.randomUUID())

        assertFalse(resetCodeHash(a, "123456").contentEquals(resetCodeHash(b, "123456")))
        assertContentEquals(resetCodeHash(a, "123456"), resetCodeHash(a, "123456"))
    }

    @Test
    fun `a sender that throws still returns and keeps the code and logs a warning without address or code`() =
        runTest {
            val id = users.add("tim@example.com")
            sender.failure = IOException("could not deliver to tim@example.com")

            service.request("tim@example.com", "en")

            val stored = assertNotNull(resets.codes[id])
            val warning = appender.list.single()
            assertEquals(Level.WARN, warning.level)
            val text = warning.formattedMessage + (warning.throwableProxy?.message ?: "")
            assertFalse("tim@example.com" in text, text)
            // The code is unknown to the test, so check that no six digits made it into the line.
            assertFalse(Regex("\\d{6}").containsMatchIn(text), text)
            assertEquals(1, resets.sends.size)
            assertEquals(clock.now.plus(Duration.ofMinutes(15)), stored.expiresAt)
        }
}

/** Accounts in memory; only [credentials] matters to the reset. */
private class FakeUserStore : UserStore {
    private val accounts = mutableMapOf<String, StoredCredentials>()

    fun add(email: String): UserId = UserId(UUID.randomUUID()).also { accounts[email] = StoredCredentials(it, "hash") }

    override suspend fun register(spec: AccountSpec, passwordHash: String, now: Instant): RegisterResult =
        error("not used")

    override suspend fun credentials(email: String): StoredCredentials? = accounts[email]

    override suspend fun passwordHash(userId: UserId): String? = error("not used")

    override suspend fun delete(userId: UserId): Boolean = error("not used")
}
