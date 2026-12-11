package ch.stenzel.tim.polleninfo.server.email

import ch.stenzel.tim.polleninfo.server.config.SmtpConfig
import jakarta.mail.Message
import jakarta.mail.internet.InternetAddress
import java.io.ByteArrayOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The email [SmtpEmailSender] hands to the provider, built without any network. */
class SmtpEmailSenderTest {

    private val sender = SmtpEmailSender(
        SmtpConfig(
            host = "smtp.example.com",
            port = 587,
            user = "login",
            password = "key",
            from = "noreply@polleninfo.ch",
        ),
    )

    private val email = EmailMessage(
        subject = "Dein PollenInfo-Code: 483920",
        body = "Dein Code lautet 483920.\nEr ist 15 Minuten gültig.",
    )

    @Test
    fun `the email comes from PollenInfo at the configured address`() {
        val mime = sender.mimeMessage("anna@example.ch", email)

        // Regression: the From header was once dropped (an empty "Sender (From)" at Brevo, refused).
        assertEquals(listOf(InternetAddress("noreply@polleninfo.ch", "PollenInfo")), mime.from.toList())
        assertEquals("PollenInfo <noreply@polleninfo.ch>", mime.getHeader("From", null))
        assertNull(mime.sender)
    }

    @Test
    fun `the envelope sender is the configured address`() {
        assertEquals("noreply@polleninfo.ch", sender.mimeMessage("anna@example.ch", email).session.getProperty("mail.smtp.from"))
    }

    @Test
    fun `the email goes to the one recipient with the subject and body as UTF-8 plain text`() {
        val mime = sender.mimeMessage("anna@example.ch", email)

        assertEquals(listOf(InternetAddress("anna@example.ch")), mime.getRecipients(Message.RecipientType.TO).toList())
        assertNull(mime.getRecipients(Message.RecipientType.CC))
        assertEquals(email.subject, mime.subject)
        assertEquals(email.body, mime.content)
        assertTrue(mime.contentType.startsWith("text/plain"), mime.contentType)
        assertTrue("charset=UTF-8" in mime.contentType, mime.contentType)
        assertTrue(mime.sentDate != null)
    }

    @Test
    fun `the written message carries the From header`() {
        val raw = ByteArrayOutputStream().also { sender.mimeMessage("anna@example.ch", email).writeTo(it) }.toString()

        assertTrue(raw.lines().any { it == "From: PollenInfo <noreply@polleninfo.ch>" }, raw)
    }
}
