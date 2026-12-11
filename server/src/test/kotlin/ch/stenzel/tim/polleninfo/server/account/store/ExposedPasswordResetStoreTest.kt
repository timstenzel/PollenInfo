package ch.stenzel.tim.polleninfo.server.account.store

import ch.stenzel.tim.polleninfo.server.account.domain.AccountSpec
import ch.stenzel.tim.polleninfo.server.account.domain.PasswordResetService
import ch.stenzel.tim.polleninfo.server.account.domain.ResetEmailTemplates
import ch.stenzel.tim.polleninfo.server.account.domain.UserId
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
        val service = PasswordResetService(users, resets, sender, ResetEmailTemplates(), clock)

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
}
