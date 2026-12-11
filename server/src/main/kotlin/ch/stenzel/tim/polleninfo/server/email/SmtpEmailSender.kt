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
 * The message itself is built by [mimeMessage] and tested (`SmtpEmailSenderTest`); the network part
 * is a thin adapter over Jakarta Mail, verified by hand through Brevo.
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
            // The envelope sender, stated rather than derived from the message, so it can never
            // fall back to the container's host name.
            put("mail.smtp.from", config.from)
        },
    )

    private val fromAddress = InternetAddress(config.from, SENDER_NAME, Charsets.UTF_8.name())

    override suspend fun send(to: String, message: EmailMessage) {
        withContext(Dispatchers.IO) {
            val mime = mimeMessage(to, message)
            session.getTransport("smtp").use { transport ->
                transport.connect(config.host, config.port, config.user, config.password)
                transport.sendMessage(mime, mime.allRecipients)
            }
        }
    }

    /**
     * The email as it goes out. Built without `apply`: inside a `MimeMessage` receiver, `sender` and
     * `from` name the message's own (empty) headers, which once turned the From address into
     * `setFrom(null)` — an email without a sender, refused by the provider.
     */
    internal fun mimeMessage(to: String, message: EmailMessage): MimeMessage {
        val mime = MimeMessage(session)
        mime.setFrom(fromAddress)
        mime.setRecipient(Message.RecipientType.TO, InternetAddress(to, true))
        mime.setSubject(message.subject, Charsets.UTF_8.name())
        mime.setText(message.body, Charsets.UTF_8.name())
        mime.sentDate = Date()
        mime.saveChanges()
        return mime
    }

    private companion object {
        const val SENDER_NAME = "PollenInfo"
        const val TIMEOUT_MILLIS = 10_000
    }
}
