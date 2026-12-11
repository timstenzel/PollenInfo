package ch.stenzel.tim.polleninfo.server.email

/**
 * Sends an email. The server's only email so far is the password-reset code; the wording is the
 * server's (`account/domain/ResetEmailTemplates`), not the phone's — unlike push messages, an email
 * cannot be worded on the device.
 */
interface EmailSender {

    /** Sends [message] to [to]; throws if it could not be handed to the email provider. */
    suspend fun send(to: String, message: EmailMessage)
}

/**
 * A plain-text email. Neither field is printed: the subject of a reset email carries its code, and
 * the body does too.
 */
class EmailMessage(val subject: String, val body: String) {

    override fun equals(other: Any?): Boolean =
        other is EmailMessage && other.subject == subject && other.body == body

    override fun hashCode(): Int = 31 * subject.hashCode() + body.hashCode()

    override fun toString(): String = "EmailMessage(…)"
}
