package ch.stenzel.tim.polleninfo.server.account.store

import ch.stenzel.tim.polleninfo.server.account.domain.AccountSpec
import ch.stenzel.tim.polleninfo.server.account.domain.PasswordResetService
import ch.stenzel.tim.polleninfo.server.account.domain.ResetEmailTemplates
import ch.stenzel.tim.polleninfo.server.account.domain.UserId
import ch.stenzel.tim.polleninfo.server.account.domain.cheapHasher
import ch.stenzel.tim.polleninfo.server.account.domain.resetCodeHash
import ch.stenzel.tim.polleninfo.server.alarm.store.TestPostgres
import ch.stenzel.tim.polleninfo.server.email.FakeEmailSender
import ch.stenzel.tim.polleninfo.server.pollen.measurement.MutableClock
import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

class ExposedPasswordResetStoreTest {

    private val database = TestPostgres.cleanDatabase()
    private val users = ExposedUserStore(database)
    private val resets = ExposedPasswordResetStore(database)

    private val now = Instant.parse("2026-10-12T08:30:00Z")

    private suspend fun registered(email: String = "tim@example.com"): UserId =
        assertIs<RegisterResult.Registered>(users.register(AccountSpec(email, "correct horse"), "hash", now)).userId

    private fun codeRows(userId: UserId) = transaction(database) {
        PasswordResetCodesTable.selectAll().where { PasswordResetCodesTable.userId eq userId.value }.toList()
    }

    private fun sendRows(userId: UserId) = transaction(database) {
        PasswordResetSendsTable.selectAll().where { PasswordResetSendsTable.userId eq userId.value }
            .map { it[PasswordResetSendsTable.sentAt].toInstant() }
    }

    @Test
    fun `an account without a code has none`() = runTest {
        assertNull(resets.current(registered()))
    }

    @Test
    fun `an issued code is read back with its expiry no failures and its time and the send is recorded`() = runTest {
        val id = registered()

        resets.issue(id, resetCodeHash(id, "123456"), now.plusSeconds(900), now)

        val stored = assertNotNull(resets.current(id))
        assertContentEquals(resetCodeHash(id, "123456"), stored.codeHash)
        assertEquals(now.plusSeconds(900), stored.expiresAt)
        assertEquals(0, stored.failedAttempts)
        assertEquals(now, stored.createdAt)
        assertEquals(listOf(now), sendRows(id))
    }

    @Test
    fun `a second code replaces the first and both sends are recorded`() = runTest {
        val id = registered()
        resets.issue(id, resetCodeHash(id, "111111"), now.plusSeconds(900), now)

        val later = now.plusSeconds(120)
        resets.issue(id, resetCodeHash(id, "222222"), later.plusSeconds(900), later)

        assertEquals(1, codeRows(id).size)
        val stored = assertNotNull(resets.current(id))
        assertContentEquals(resetCodeHash(id, "222222"), stored.codeHash)
        assertEquals(later.plusSeconds(900), stored.expiresAt)
        assertEquals(listOf(now, later), sendRows(id).sorted())
    }

    @Test
    fun `codes of two accounts are kept apart`() = runTest {
        val tim = registered("tim@example.com")
        val anna = registered("anna@example.com")

        resets.issue(tim, resetCodeHash(tim, "111111"), now.plusSeconds(900), now)
        resets.issue(anna, resetCodeHash(anna, "222222"), now.plusSeconds(900), now)

        assertContentEquals(resetCodeHash(tim, "111111"), assertNotNull(resets.current(tim)).codeHash)
        assertContentEquals(resetCodeHash(anna, "222222"), assertNotNull(resets.current(anna)).codeHash)
    }

    @Test
    fun `a request through the service stores a hash that is not the code and expires 15 minutes later`() = runTest {
        val id = registered()
        val sender = FakeEmailSender()
        val clock = MutableClock(now)
        val service = PasswordResetService(users, ExposedSessionStore(database), resets, cheapHasher(), sender, ResetEmailTemplates(), clock)

        service.request("tim@example.com", "en")

        val code = assertNotNull(Regex("\\d{6}").find(sender.sent.single().message.subject)).value
        val stored = codeRows(id).single()
        val hash = stored[PasswordResetCodesTable.codeHash]
        assertFalse(hash.contentEquals(code.toByteArray()))
        assertFalse(code in hash.decodeToString())
        assertContentEquals(resetCodeHash(id, code), hash)
        assertEquals(now.plus(Duration.ofMinutes(15)), stored[PasswordResetCodesTable.expiresAt].toInstant())
    }

    @Test
    fun `deleting the account deletes its code and its sends`() = runTest {
        val id = registered()
        val other = registered("anna@example.com")
        resets.issue(id, resetCodeHash(id, "123456"), now.plusSeconds(900), now)
        resets.issue(other, resetCodeHash(other, "654321"), now.plusSeconds(900), now)

        assertTrue(users.delete(id))

        assertTrue(codeRows(id).isEmpty())
        assertTrue(sendRows(id).isEmpty())
        assertNull(resets.current(id))
        assertEquals(1, codeRows(other).size)
        assertEquals(1, sendRows(other).size)
    }

    private fun sessionCount(userId: UserId) = transaction(database) {
        SessionsTable.selectAll().where { SessionsTable.userId eq userId.value }.count()
    }

    private fun storedPasswordHash(userId: UserId) = transaction(database) {
        UsersTable.selectAll().where { UsersTable.id eq userId.value }.single()[UsersTable.passwordHash]
    }

    @Test
    fun `a failure counts one try and the try that reaches the cap deletes the code`() = runTest {
        val id = registered()
        val hash = resetCodeHash(id, "123456")
        resets.issue(id, hash, now.plusSeconds(900), now)

        repeat(4) { resets.recordFailure(id, hash, burnAt = 5) }
        assertEquals(4, assertNotNull(resets.current(id)).failedAttempts)

        resets.recordFailure(id, hash, burnAt = 5)
        assertNull(resets.current(id))
    }

    @Test
    fun `parallel failures are all counted`() = runTest {
        val id = registered()
        val hash = resetCodeHash(id, "123456")
        resets.issue(id, hash, now.plusSeconds(900), now)

        coroutineScope { repeat(4) { launch(Dispatchers.IO) { resets.recordFailure(id, hash, burnAt = 5) } } }

        assertEquals(4, assertNotNull(resets.current(id)).failedAttempts)
    }

    @Test
    fun `a failure against a code that was replaced leaves the new code alone`() = runTest {
        val id = registered()
        val old = resetCodeHash(id, "111111")
        resets.issue(id, old, now.plusSeconds(900), now)
        resets.issue(id, resetCodeHash(id, "222222"), now.plusSeconds(960), now.plusSeconds(60))

        resets.recordFailure(id, old, burnAt = 1)

        assertEquals(0, assertNotNull(resets.current(id)).failedAttempts)
    }

    @Test
    fun `a reset sets the password ends every session of the account only and uses the code`() = runTest {
        val id = registered()
        val other = registered("anna@example.com")
        val sessions = ExposedSessionStore(database)
        repeat(2) { sessions.create(id, now) }
        sessions.create(other, now)
        val hash = resetCodeHash(id, "123456")
        resets.issue(id, hash, now.plusSeconds(900), now)

        assertTrue(resets.resetPassword(id, hash, maxFailedAttempts = 5, now = now, newPasswordHash = "new hash"))

        assertEquals("new hash", storedPasswordHash(id))
        assertEquals(0, sessionCount(id))
        assertEquals(1, sessionCount(other))
        assertNull(resets.current(id))
        assertFalse(resets.resetPassword(id, hash, maxFailedAttempts = 5, now = now, newPasswordHash = "again"))
        assertEquals("new hash", storedPasswordHash(id))
    }

    @Test
    fun `a reset is refused for another code an expired code or a burned one and changes nothing`() = runTest {
        val id = registered()
        ExposedSessionStore(database).create(id, now)
        val hash = resetCodeHash(id, "123456")
        val expiresAt = now.plusSeconds(900)
        resets.issue(id, hash, expiresAt, now)

        assertFalse(resets.resetPassword(id, resetCodeHash(id, "654321"), 5, now, "x"))
        assertFalse(resets.resetPassword(id, hash, 5, expiresAt.plusSeconds(1), "x"))
        repeat(3) { resets.recordFailure(id, hash, burnAt = 5) }
        assertFalse(resets.resetPassword(id, hash, maxFailedAttempts = 3, now = now, newPasswordHash = "x"))

        assertEquals("hash", storedPasswordHash(id))
        assertEquals(1, sessionCount(id))
        assertNotNull(resets.current(id))
        // Exactly at the expiry the code still works.
        assertTrue(resets.resetPassword(id, hash, 5, expiresAt, "x"))
    }

    // --- Send records and pruning ---

    @Test
    fun `sends after a moment are listed oldest first per account and one at that moment is not`() = runTest {
        val tim = registered("tim@example.com")
        val anna = registered("anna@example.com")
        listOf(0L, 60L, 3_600L).forEach {
            val at = now.plusSeconds(it)
            resets.issue(tim, resetCodeHash(tim, "111111"), at.plusSeconds(900), at)
        }
        resets.issue(anna, resetCodeHash(anna, "222222"), now.plusSeconds(1_000), now.plusSeconds(100))

        assertEquals(listOf(now.plusSeconds(60), now.plusSeconds(3_600)), resets.sendsAfter(tim, now))
        assertEquals(listOf(now, now.plusSeconds(60), now.plusSeconds(3_600)), resets.sendsAfter(tim, now.minusMillis(1)))
        assertEquals(emptyList(), resets.sendsAfter(tim, now.plusSeconds(3_600)))
    }

    @Test
    fun `pruning removes codes past their expiry and keeps one expiring at that moment`() = runTest {
        val expired = registered("expired@example.com")
        val atExpiry = registered("at-expiry@example.com")
        val valid = registered("valid@example.com")
        val pruneAt = now.plusSeconds(900)
        resets.issue(expired, resetCodeHash(expired, "111111"), pruneAt.minusSeconds(1), now)
        resets.issue(atExpiry, resetCodeHash(atExpiry, "222222"), pruneAt, now)
        resets.issue(valid, resetCodeHash(valid, "333333"), pruneAt.plusSeconds(1), now)

        resets.pruneExpired(pruneAt)

        assertNull(resets.current(expired))
        assertNotNull(resets.current(atExpiry))
        assertNotNull(resets.current(valid))
    }

    @Test
    fun `pruning removes sends 24 hours old or older and keeps younger ones`() = runTest {
        val id = registered()
        val old = now.minus(Duration.ofHours(24)).minusSeconds(1)
        val exactly = now.minus(Duration.ofHours(24))
        val young = now.minus(Duration.ofHours(24)).plusSeconds(1)
        // Codes that never expire within the test, so only sends go.
        listOf(old, exactly, young, now).forEach { resets.issue(id, resetCodeHash(id, "111111"), now.plusSeconds(900), it) }

        val pruned = resets.pruneExpired(now)

        assertEquals(2, pruned)
        assertEquals(listOf(young, now), sendRows(id).sorted())
        assertNotNull(resets.current(id))
    }

    @Test
    fun `pruning counts codes and sends together`() = runTest {
        val id = registered()
        resets.issue(id, resetCodeHash(id, "111111"), now.minus(Duration.ofHours(30)), now.minus(Duration.ofHours(31)))

        assertEquals(2, resets.pruneExpired(now))
        assertNull(resets.current(id))
        assertEquals(emptyList(), sendRows(id))
        assertEquals(0, resets.pruneExpired(now))
    }
}
