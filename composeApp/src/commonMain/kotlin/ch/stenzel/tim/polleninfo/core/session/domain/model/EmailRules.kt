package ch.stenzel.tim.polleninfo.core.session.domain.model

/** The backend's limit on an email address. */
const val MAX_EMAIL_LENGTH = 254

/**
 * The same light check as the backend: at most [MAX_EMAIL_LENGTH] characters once trimmed and
 * exactly one `@` with something on each side. Shared by the account and password-reset forms.
 */
fun isPlausibleEmail(email: String): Boolean {
    val trimmed = email.trim()
    val parts = trimmed.split('@')
    return trimmed.length <= MAX_EMAIL_LENGTH && parts.size == 2 && parts.none { it.isEmpty() }
}
