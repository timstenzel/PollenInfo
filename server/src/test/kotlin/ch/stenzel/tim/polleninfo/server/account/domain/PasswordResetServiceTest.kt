package ch.stenzel.tim.polleninfo.server.account.domain

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import ch.stenzel.tim.polleninfo.server.account.store.FakePasswordResetStore
import ch.stenzel.tim.polleninfo.server.account.store.RegisterResult
import ch.stenzel.tim.polleninfo.server.account.store.SessionStore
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
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import org.slf4j.LoggerFactory

class PasswordResetServiceTest {

    private val users = FakeUserStore()
    private val sessions = FakeSessionStore()
    private val resets = FakePasswordResetStore(onReset = sessions::endAll)
    private val hasher = cheapHasher()
    private val sender = FakeEmailSender()
    private val templates = ResetEmailTemplates()
    private val clock = MutableClock(Instant.parse("2026-10-12T08:30:00Z"))
    private val logger = LoggerFactory.getLogger("PasswordResetServiceTest") as Logger
    private val appender = ListAppender<ILoggingEvent>()

    private val service = PasswordResetService(
        users = users,
        sessions = sessions,
        resets = resets,
        hasher = hasher,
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

        // Six hours apart, so no limit stops one of them.
        repeat(50) {
            service.request("tim@example.com", "en")
            clock.advanceBy(Duration.ofHours(6))
        }

        assertEquals(50, sender.sent.size)

        sender.sent.forEach { assertTrue(Regex(": \\d{6}$").containsMatchIn(it.message.subject), it.message.subject) }
    }

    @Test
    fun `the same code of two accounts hashes differently`() {
        val a = UserId(UUID.randomUUID())
        val b = UserId(UUID.randomUUID())

        assertFalse(resetCodeHash(a, "123456").contentEquals(resetCodeHash(b, "123456")))
        assertContentEquals(resetCodeHash(a, "123456"), resetCodeHash(a, "123456"))
    }

    /** Registers tim@example.com, asks for a code and returns the account with the emailed code. */
    private suspend fun requested(): Pair<UserId, String> {
        val id = users.add("tim@example.com")
        service.request("tim@example.com", "en")
        return id to lastCode()
    }

    /** A six-digit code other than [code]. */
    private fun wrong(code: String): String = ((code.toInt() + 1) % 1_000_000).toString().padStart(6, '0')

    private suspend fun confirm(code: String, password: String = NEW_PASSWORD): ConfirmResult =
        service.confirm("tim@example.com", code, password)

    @Test
    fun `a code is accepted exactly 15 minutes after it was issued`() = runTest {
        val (id, code) = requested()

        clock.advanceBy(Duration.ofMinutes(15))

        assertIs<ConfirmResult.Reset>(confirm(code))
        assertTrue(hasher.verify(NEW_PASSWORD, resets.passwords.getValue(id)))
    }

    @Test
    fun `a code is refused 15 minutes and one second after it was issued`() = runTest {
        val (id, code) = requested()

        clock.advanceBy(Duration.ofMinutes(15).plusSeconds(1))

        assertEquals(ConfirmResult.InvalidCode, confirm(code))
        assertNull(resets.passwords[id])
    }

    @Test
    fun `four wrong codes and then the right one reset the password`() = runTest {
        val (id, code) = requested()

        repeat(4) { assertEquals(ConfirmResult.InvalidCode, confirm(wrong(code))) }

        assertEquals(4, resets.codes.getValue(id).failedAttempts)
        assertIs<ConfirmResult.Reset>(confirm(code))
    }

    @Test
    fun `five wrong codes burn the code so the right one fails`() = runTest {
        val (id, code) = requested()

        repeat(5) { assertEquals(ConfirmResult.InvalidCode, confirm(wrong(code))) }

        assertNull(resets.codes[id])
        assertEquals(ConfirmResult.InvalidCode, confirm(code))
        assertNull(resets.passwords[id])
    }

    @Test
    fun `a code that is not six digits counts as a wrong try`() = runTest {
        val (id, _) = requested()

        assertEquals(ConfirmResult.InvalidCode, confirm("12345"))
        assertEquals(ConfirmResult.InvalidCode, confirm("abcdef"))

        assertEquals(2, resets.codes.getValue(id).failedAttempts)
    }

    @Test
    fun `a used code fails a second time`() = runTest {
        val (_, code) = requested()
        assertIs<ConfirmResult.Reset>(confirm(code))

        assertEquals(ConfirmResult.InvalidCode, confirm(code, "another password"))
    }

    @Test
    fun `only the latest code works`() = runTest {
        val (_, first) = requested()
        clock.advanceBy(Duration.ofMinutes(1))
        service.request("tim@example.com", "en")
        val second = lastCode()
        if (first == second) return@runTest // the seeded random cannot repeat, but stay honest if it did

        assertEquals(ConfirmResult.InvalidCode, confirm(first))
        assertIs<ConfirmResult.Reset>(confirm(second))
    }

    @Test
    fun `an invalid new password is refused without costing a try`() = runTest {
        val (id, code) = requested()
        repeat(4) { confirm(wrong(code)) }

        val tooShort = confirm(code, "1234567")
        val tooLong = confirm(code, "x".repeat(129))

        assertEquals(ConfirmResult.InvalidPassword("password must be 8 to 128 characters long"), tooShort)
        assertEquals(ConfirmResult.InvalidPassword("password must be 8 to 128 characters long"), tooLong)
        assertEquals(4, resets.codes.getValue(id).failedAttempts)
        assertIs<ConfirmResult.Reset>(confirm(code, "12345678"))
    }

    @Test
    fun `an address without an account or a code is an invalid code`() = runTest {
        users.add("tim@example.com")

        assertEquals(ConfirmResult.InvalidCode, service.confirm("anna@example.com", "123456", NEW_PASSWORD))
        assertEquals(ConfirmResult.InvalidCode, service.confirm("not an address", "123456", NEW_PASSWORD))
        assertEquals(ConfirmResult.InvalidCode, confirm("123456"))
    }

    @Test
    fun `a reset ends every session and returns a new one for the account`() = runTest {
        val (id, code) = requested()
        val phoneA = sessions.create(id, clock.now)
        val phoneB = sessions.create(id, clock.now)

        val reset = assertIs<ConfirmResult.Reset>(service.confirm(" Tim@Example.com ", code, NEW_PASSWORD))

        assertNull(sessions.authenticate(phoneA, clock.now))
        assertNull(sessions.authenticate(phoneB, clock.now))
        assertEquals(id, sessions.authenticate(reset.token, clock.now))
    }

    @Test
    fun `the code is checked before the password is hashed`() = runTest {
        val (id, code) = requested()

        confirm(wrong(code))

        assertNull(resets.passwords[id])
        assertTrue(sessions.created.isEmpty())
    }

    // --- Emails per account ---

    @Test
    fun `a request 59 seconds after a send sends nothing and keeps the first code valid`() = runTest {
        val (id, first) = requested()
        val stored = resets.codes.getValue(id)

        clock.advanceBy(Duration.ofSeconds(59))
        service.request("tim@example.com", "en")

        assertEquals(1, sender.sent.size)
        assertEquals(1, resets.sends.size)
        assertSame(stored, resets.codes.getValue(id))
        assertIs<ConfirmResult.Reset>(confirm(first))
    }

    @Test
    fun `a request 60 seconds after a send sends a new code`() = runTest {
        val (id, _) = requested()

        clock.advanceBy(Duration.ofSeconds(60))
        service.request("tim@example.com", "en")

        assertEquals(2, sender.sent.size)
        assertContentEquals(resetCodeHash(id, lastCode()), resets.codes.getValue(id).codeHash)
    }

    @Test
    fun `the limit counts per account`() = runTest {
        users.add("tim@example.com")
        users.add("anna@example.com")

        service.request("tim@example.com", "en")
        service.request("anna@example.com", "en")

        assertEquals(listOf("tim@example.com", "anna@example.com"), sender.sent.map { it.to })
    }

    /** Five sends to tim@example.com, one an hour, starting now; the clock is left at the fifth. */
    private suspend fun fiveSendsAnHourApart(): UserId {
        val id = users.add("tim@example.com")
        service.request("tim@example.com", "en")
        repeat(4) {
            clock.advanceBy(Duration.ofHours(1))
            service.request("tim@example.com", "en")
        }
        assertEquals(5, sender.sent.size)
        return id
    }

    @Test
    fun `with five sends in the last 24 hours a sixth request sends nothing and keeps the code`() = runTest {
        val start = clock.now
        val id = fiveSendsAnHourApart()
        val fifth = lastCode()

        // One second before the first send turns 24 hours old.
        clock.now = start.plus(Duration.ofHours(24)).minusSeconds(1)
        service.request("tim@example.com", "en")

        assertEquals(5, sender.sent.size)
        assertContentEquals(resetCodeHash(id, fifth), resets.codes.getValue(id).codeHash)
    }

    @Test
    fun `once the oldest of five sends is 24 hours old a request sends again`() = runTest {
        val start = clock.now
        fiveSendsAnHourApart()

        clock.now = start.plus(Duration.ofHours(24))
        service.request("tim@example.com", "en")

        assertEquals(6, sender.sent.size)

        // The window slides: the second send is still younger than 24 hours, and so are four more.
        clock.advanceBy(Duration.ofMinutes(1))
        service.request("tim@example.com", "en")
        assertEquals(6, sender.sent.size)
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

private const val NEW_PASSWORD = "a new password"

/** Sessions in memory; [endAll] is what the reset store does in its transaction. */
private class FakeSessionStore : SessionStore {
    private val sessions = mutableMapOf<String, UserId>()
    val created = mutableListOf<SessionToken>()

    fun endAll(userId: UserId) {
        sessions.values.removeAll { it == userId }
    }

    override suspend fun create(userId: UserId, now: Instant): SessionToken =
        newSessionToken().also {
            sessions[it.value] = userId
            created += it
        }

    override suspend fun authenticate(token: SessionToken, now: Instant): UserId? = sessions[token.value]

    override suspend fun delete(token: SessionToken) {
        sessions.remove(token.value)
    }

    override suspend fun pruneExpired(now: Instant): Int = 0
}
