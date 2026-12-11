package ch.stenzel.tim.polleninfo.server.email

/** Records every email instead of sending it; throws [failure] instead, when set. */
class FakeEmailSender : EmailSender {

    class Sent(val to: String, val message: EmailMessage)

    val sent = mutableListOf<Sent>()
    var failure: Exception? = null

    override suspend fun send(to: String, message: EmailMessage) {
        failure?.let { throw it }
        sent += Sent(to, message)
    }
}
