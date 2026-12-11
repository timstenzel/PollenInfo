package ch.stenzel.tim.polleninfo.server.account.domain

import ch.stenzel.tim.polleninfo.server.email.EmailMessage

/**
 * The password-reset email in English, German, French and Italian — the one place the server words
 * text for a user (push messages are worded on the phone). The texts are resources
 * `email/password-reset_<language>.txt`: the first line is the subject, the rest the body, with
 * `{code}` and `{minutes}` filled in. No links, ever: a reset email must never look like phishing.
 *
 * Pure apart from reading the four resources once, at construction, so a missing one fails at start.
 */
class ResetEmailTemplates {

    private val templates: Map<String, Template> = LANGUAGES.associateWith(::load)

    /**
     * The email carrying [code], in [language] (`en`, `de`, `fr` or `it`, case ignored); a missing,
     * blank or other language gets English.
     */
    fun render(language: String?, code: String): EmailMessage {
        val template = templates[language?.trim()?.lowercase()] ?: templates.getValue(FALLBACK)
        return EmailMessage(subject = template.subject.fill(code), body = template.body.fill(code))
    }

    private fun String.fill(code: String): String =
        replace(CODE, code).replace(MINUTES, RESET_CODE_TTL.inWholeMinutes.toString())

    private class Template(val subject: String, val body: String)

    private companion object {
        const val FALLBACK = "en"
        val LANGUAGES = listOf("en", "de", "fr", "it")
        const val CODE = "{code}"
        const val MINUTES = "{minutes}"

        fun load(language: String): Template {
            val path = "/email/password-reset_$language.txt"
            val text = checkNotNull(ResetEmailTemplates::class.java.getResource(path)) { "Missing $path" }
                .readText(Charsets.UTF_8)
                .replace("\r\n", "\n")
            val subject = text.substringBefore('\n').trim()
            val body = text.substringAfter('\n').trim() + "\n"
            check(subject.isNotEmpty() && CODE in subject && CODE in body && MINUTES in body) {
                "$path needs a subject and a body with $CODE, and $MINUTES in the body"
            }
            return Template(subject, body)
        }
    }
}
