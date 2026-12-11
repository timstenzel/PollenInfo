package ch.stenzel.tim.polleninfo.server.email

import ch.stenzel.tim.polleninfo.server.config.SmtpConfig
import jakarta.mail.Message
import jakarta.mail.Session
import jakarta.mail.internet.InternetAddress
import jakarta.mail.internet.MimeMessage
import java.util.Date
import java.util.Properties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Hands an email to the SMTP server of [config] (Brevo's relay in production), as plain UTF-8 text
 * from `PollenInfo <from>`. The connection must be upgraded with STARTTLS — there is no plaintext
 * fallback — and every network step has a timeout, so a provider that hangs cannot hold a request.
 * Plain SMTP rather than a vendor API keeps switching provider a matter of configuration.
 *
 * No automated test: a thin adapter over Jakarta Mail, verified by hand through Brevo.
 */
class SmtpEmailSender(private val config: SmtpConfig) : EmailSender {

    private val session: Session = Session.getInstance(
        Properties().apply {
            put("mail.transport.protocol", "smtp")
            put("mail.smtp.host", config.host)
            put("mail.smtp.port", config.port.toString())
            put("mail.smtp.auth", "true")
            put("mail.smtp.starttls.enable", "true")
            put("mail.smtp.starttls.required", "true")
            put("mail.smtp.ssl.checkserveridentity", "true")
            put("mail.smtp.connectiontimeout", TIMEOUT_MILLIS.toString())
            put("mail.smtp.timeout", TIMEOUT_MILLIS.toString())
            put("mail.smtp.writetimeout", TIMEOUT_MILLIS.toString())
        },
    )

    private val sender = InternetAddress(config.from, SENDER_NAME, Charsets.UTF_8.name())

    override suspend fun send(to: String, message: EmailMessage) {
        withContext(Dispatchers.IO) {
            val mime = MimeMessage(session).apply {
                setFrom(sender)
                setRecipient(Message.RecipientType.TO, InternetAddress(to, true))
                setSubject(message.subject, Charsets.UTF_8.name())
                setText(message.body, Charsets.UTF_8.name())
                sentDate = Date()
            }
            session.getTransport("smtp").use { transport ->
                transport.connect(config.host, config.port, config.user, config.password)
                transport.sendMessage(mime, mime.allRecipients)
            }
        }
    }

    private companion object {
        const val SENDER_NAME = "PollenInfo"
        const val TIMEOUT_MILLIS = 10_000
    }
}
