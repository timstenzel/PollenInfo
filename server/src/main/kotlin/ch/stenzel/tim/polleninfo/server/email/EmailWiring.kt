package ch.stenzel.tim.polleninfo.server.email

import ch.stenzel.tim.polleninfo.server.config.ServerConfig
import io.ktor.server.application.Application
import io.ktor.server.application.log

/**
 * The server's [EmailSender]: SMTP with [ServerConfig.smtp], else — in development only — a
 * [LoggingEmailSender] with a startup warning, so a local backend runs without an email provider.
 *
 * Production cannot get here without SMTP settings ([ServerConfig.load] refuses to start), so it
 * never falls back to logging: a server that logged reset codes instead of sending them would leak
 * them, and would look healthy while delivering nothing.
 */
fun Application.emailSender(config: ServerConfig): EmailSender {
    val smtp = config.smtp
    if (smtp == null) {
        check(config.environment == ServerConfig.Environment.DEVELOPMENT) { "Production needs SMTP settings" }
        log.warn("${ServerConfig.SMTP_HOST} is not set: password-reset emails are logged, not sent (development only)")
        return LoggingEmailSender()
    }
    log.info("Emails go out through ${smtp.host}:${smtp.port} from ${smtp.from}")
    return SmtpEmailSender(smtp)
}
