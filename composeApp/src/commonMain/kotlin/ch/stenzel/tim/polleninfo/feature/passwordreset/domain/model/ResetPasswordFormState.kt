package ch.stenzel.tim.polleninfo.feature.passwordreset.domain.model

import ch.stenzel.tim.polleninfo.core.session.domain.model.isPlausibleEmail
import ch.stenzel.tim.polleninfo.feature.account.domain.model.MAX_PASSWORD_LENGTH
import ch.stenzel.tim.polleninfo.feature.account.domain.model.MIN_PASSWORD_LENGTH
import ch.stenzel.tim.polleninfo.feature.account.domain.model.codePointLength

/** The reset screen's steps: asking for a code, then using it. */
enum class ResetStep { EMAIL, CODE }

/**
 * How long a reset code stays valid, in minutes — the backend's `RESET_CODE_TTL`, said on the
 * screen once a code was asked for.
 */
const val RESET_CODE_VALIDITY_MINUTES = 15

/** The number of digits in a reset code — the backend's `RESET_CODE_LENGTH`. */
const val RESET_CODE_LENGTH = 6

/**
 * Everything typed into the password-reset form, and every rule about it. Pure, like
 * `AccountFormState`, so the rules are tested without a ViewModel.
 *
 * The code step's new password follows the registration's rules ([MIN_PASSWORD_LENGTH] to
 * [MAX_PASSWORD_LENGTH] code points) and must be typed twice; each password field has its own
 * show/hide toggle.
 */
data class ResetPasswordFormState(
    val step: ResetStep = ResetStep.EMAIL,
    val email: String = "",
    val code: String = "",
    val password: String = "",
    val confirmation: String = "",
    val passwordVisible: Boolean = false,
    val confirmationVisible: Boolean = false,
) {

    /** Kept out of logs and crash reports: neither the email, the code nor a password is printed. */
    override fun toString(): String = "ResetPasswordFormState(step=$step)"

    /** A code can be asked for once the address could be one, as the backend checks it. */
    val canSendCode: Boolean get() = step == ResetStep.EMAIL && isPlausibleEmail(email)

    /** Exactly [RESET_CODE_LENGTH] ASCII digits — what the email holds. */
    val isCodeComplete: Boolean
        get() = code.length == RESET_CODE_LENGTH && code.all { it in '0'..'9' }

    val passwordTooShort: Boolean get() = codePointLength(password) < MIN_PASSWORD_LENGTH

    val passwordTooLong: Boolean get() = codePointLength(password) > MAX_PASSWORD_LENGTH

    /** Only once something has been typed into the confirmation, so an empty field is not an error. */
    val passwordsMismatch: Boolean get() = confirmation.isNotEmpty() && confirmation != password

    /** The code step can be sent once it holds exactly what the backend would accept. */
    val canReset: Boolean
        get() = step == ResetStep.CODE && isCodeComplete && !passwordTooShort && !passwordTooLong &&
            confirmation == password

    fun withEmail(email: String) = copy(email = email)

    fun withCode(code: String) = copy(code = code)

    fun withPassword(password: String) = copy(password = password)

    fun withConfirmation(confirmation: String) = copy(confirmation = confirmation)

    fun togglePasswordVisible() = copy(passwordVisible = !passwordVisible)

    fun toggleConfirmationVisible() = copy(confirmationVisible = !confirmationVisible)

    /** The code was asked for [email]: the code step, which names the address. */
    fun codeSent() = copy(step = ResetStep.CODE)

    /** Back to the email step to correct the address, which is kept. */
    fun changeEmail() = copy(step = ResetStep.EMAIL)
}
