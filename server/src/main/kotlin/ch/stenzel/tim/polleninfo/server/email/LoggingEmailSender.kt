package ch.stenzel.tim.polleninfo.server.email

import org.slf4j.Logger
import org.slf4j.LoggerFactory

/**
 * **Development only.** Stands in for an email provider so a local backend runs without one: it
 * logs the email's subject — which for a reset email carries the code, so the flow can be tested
 * locally — and reports it as sent. The address is never logged.
 *
 * Production never uses it: a server that logs reset codes instead of sending them would leak them.
 */
class LoggingEmailSender(
    private val logger: Logger = LoggerFactory.getLogger(LoggingEmailSender::class.java),
) : EmailSender {

    override suspend fun send(to: String, message: EmailMessage) {
        logger.info("Email (development only, not sent): {}", message.subject)
    }
}
