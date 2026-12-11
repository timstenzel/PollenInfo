package ch.stenzel.tim.polleninfo.server.account

import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.classic.spi.ThrowableProxyUtil
import ch.qos.logback.core.read.ListAppender
import ch.stenzel.tim.polleninfo.server.account.domain.PasswordResetService
import ch.stenzel.tim.polleninfo.server.account.domain.ResetEmailTemplates
import ch.stenzel.tim.polleninfo.server.account.domain.cheapHasher
import ch.stenzel.tim.polleninfo.server.account.model.SessionDto
import ch.stenzel.tim.polleninfo.server.account.store.ExposedDiaryStore
import ch.stenzel.tim.polleninfo.server.account.store.ExposedPasswordResetStore
import ch.stenzel.tim.polleninfo.server.account.store.ExposedSessionStore
import ch.stenzel.tim.polleninfo.server.account.store.ExposedUserStore
import ch.stenzel.tim.polleninfo.server.alarm.store.TestPostgres
import ch.stenzel.tim.polleninfo.server.config.ServerConfig
import ch.stenzel.tim.polleninfo.server.email.EmailMessage
import ch.stenzel.tim.polleninfo.server.email.EmailSender
import ch.stenzel.tim.polleninfo.server.email.SmtpEmailSender
import ch.stenzel.tim.polleninfo.server.email.emailSender
import ch.stenzel.tim.polleninfo.server.plugins.configureAccountRouting
import ch.stenzel.tim.polleninfo.server.plugins.configureLogging
import ch.stenzel.tim.polleninfo.server.plugins.configureSecurity
import ch.stenzel.tim.polleninfo.server.plugins.configureSerialization
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.delete
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import java.net.ServerSocket
import java.time.Clock
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import org.slf4j.LoggerFactory

/**
 * What a whole password reset writes to the log in production: neither the email address, the
 * code, the old or new password, a session token nor the SMTP key may appear.
 *
 * The server is configured as in production — `POLLENINFO_ENV=production` with SMTP settings — so
 * the email goes to the real [SmtpEmailSender]. It points at a local port nobody listens on, which
 * also takes the delivery-failure path; the test reads the code from the message on its way there.
 */
class PasswordResetFlowLoggingTest {

    private val database = TestPostgres.cleanDatabase()
    private val root = LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME) as Logger
    private val appender = ListAppender<ILoggingEvent>()

    @BeforeTest
    fun captureLog() {
        appender.start()
        root.addAppender(appender)
    }

    @AfterTest
    fun releaseLog() {
        root.detachAppender(appender)
        appender.stop()
    }

    private val email = "reset.flow@example.com"
    private val password = "old-password-4h8q"
    private val newPassword = "new-password-9z2w"
    private val smtpKey = "smtp-key-secret-5c1v"

    /** A production configuration whose SMTP server refuses every connection at once. */
    private fun productionConfig(): ServerConfig {
        val closedPort = ServerSocket(0).use { it.localPort }
        val files = mapOf(
            "/run/secrets/db_owner_password" to "owner-secret",
            "/run/secrets/db_app_password" to "app-secret",
            "/run/secrets/fcm_credentials.json" to """{"type":"service_account"}""",
            "/run/secrets/smtp_password" to smtpKey,
        )
        return ServerConfig.load(
            mapOf(
                "POLLENINFO_ENV" to "production",
                "DB_URL" to "jdbc:postgresql://postgres:5432/polleninfo",
                "DB_OWNER_PASSWORD_FILE" to "/run/secrets/db_owner_password",
                "DB_APP_PASSWORD_FILE" to "/run/secrets/db_app_password",
                "FCM_CREDENTIALS" to "/run/secrets/fcm_credentials.json",
                "SMTP_HOST" to "127.0.0.1",
                "SMTP_PORT" to closedPort.toString(),
                "SMTP_USER" to "smtp-login",
                "SMTP_PASSWORD_FILE" to "/run/secrets/smtp_password",
            ),
        ) { files[it.toString()] }
    }

    /** Keeps each message for the test, then hands it to [delivery]. */
    private class Intercepting(val delivery: EmailSender) : EmailSender {
        val messages = mutableListOf<EmailMessage>()

        override suspend fun send(to: String, message: EmailMessage) {
            messages += message
            delivery.send(to, message)
        }
    }

    @Test
    fun `a full password reset in production logs neither the email nor the code nor a password nor a token`() =
        testApplication {
            lateinit var sender: Intercepting
            application {
                val config = productionConfig()
                configureSerialization()
                configureSecurity()
                configureLogging()
                sender = Intercepting(emailSender(config))
                val users = ExposedUserStore(database)
                val sessions = ExposedSessionStore(database)
                configureAccountRouting(
                    users = users,
                    sessions = sessions,
                    diary = ExposedDiaryStore(database),
                    hasher = cheapHasher(),
                    passwordReset = PasswordResetService(
                        users = users,
                        sessions = sessions,
                        resets = ExposedPasswordResetStore(database),
                        hasher = cheapHasher(),
                        email = sender,
                        templates = ResetEmailTemplates(),
                        clock = Clock.systemUTC(),
                    ),
                    clock = Clock.systemUTC(),
                )
            }

            val registered = client.post("/users") {
                contentType(ContentType.Application.Json)
                setBody("""{"email":"$email","password":"$password","consent":true}""")
            }
            assertEquals(HttpStatusCode.Created, registered.status)
            val oldToken = Json.decodeFromString<SessionDto>(registered.bodyAsText()).sessionToken
            assertIs<SmtpEmailSender>(sender.delivery)

            // A code for the account (its delivery fails) and a request for an address without one.
            listOf(email, "nobody-$email").forEach {
                val requested = client.post("/users/password-reset") {
                    contentType(ContentType.Application.Json)
                    setBody("""{"email":"$it","language":"fr"}""")
                }
                assertEquals(HttpStatusCode.Accepted, requested.status)
            }
            val code = assertNotNull(Regex("""\d{6}""").find(sender.messages.single().subject)).value
            val wrongCode = if (code == "000000") "111111" else "000000"

            // A refused password, a wrong code, then the right one.
            listOf(
                Triple(code, "short", HttpStatusCode.BadRequest),
                Triple(wrongCode, newPassword, HttpStatusCode.BadRequest),
                Triple(code, newPassword, HttpStatusCode.Created),
            ).forEach { (given, chosen, expected) ->
                val confirmed = client.post("/users/password-reset/confirm") {
                    contentType(ContentType.Application.Json)
                    setBody("""{"email":"$email","code":"$given","newPassword":"$chosen"}""")
                }
                assertEquals(expected, confirmed.status, "$given / $chosen")
            }
            // The used code is refused, and the earlier session has ended.
            val reused = client.post("/users/password-reset/confirm") {
                contentType(ContentType.Application.Json)
                setBody("""{"email":"$email","code":"$code","newPassword":"$newPassword"}""")
            }
            assertEquals(HttpStatusCode.BadRequest, reused.status)
            assertEquals(HttpStatusCode.Unauthorized, client.delete("/users/me/session") { bearerAuth(oldToken) }.status)
            val loggedIn = client.post("/users/session") {
                contentType(ContentType.Application.Json)
                setBody("""{"email":"$email","password":"$newPassword"}""")
            }
            assertEquals(HttpStatusCode.Created, loggedIn.status)
            val newToken = Json.decodeFromString<SessionDto>(loggedIn.bodyAsText()).sessionToken

            val logged = appender.list.map { event ->
                event.formattedMessage + event.throwableProxy?.let(ThrowableProxyUtil::asString).orEmpty()
            }
            // Call logging and the failed delivery wrote their lines, so the capture itself works.
            assertTrue(logged.any { "POST /users/password-reset in" in it }, "captured: $logged")
            assertTrue(logged.any { "POST /users/password-reset/confirm in" in it }, "captured: $logged")
            assertTrue(logged.any { "A password-reset email could not be sent" in it }, "captured: $logged")
            listOf(email, "reset.flow", code, password, newPassword, oldToken, newToken, smtpKey).forEach { secret ->
                assertTrue(logged.none { secret in it }, "a log line contains $secret: $logged")
            }
        }
}
