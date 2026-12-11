package ch.stenzel.tim.polleninfo.feature.passwordreset.domain.model

import ch.stenzel.tim.polleninfo.core.session.domain.model.isPlausibleEmail

/** The reset screen's steps: asking for a code, then using it. */
enum class ResetStep { EMAIL, CODE }

/**
 * How long a reset code stays valid, in minutes — the backend's `RESET_CODE_TTL`, said on the
 * screen once a code was asked for.
 */
const val RESET_CODE_VALIDITY_MINUTES = 15

/**
 * Everything typed into the password-reset form, and every rule about it. Pure, like
 * `AccountFormState`, so the rules are tested without a ViewModel.
 */
data class ResetPasswordFormState(
    val step: ResetStep = ResetStep.EMAIL,
    val email: String = "",
) {

    /** Kept out of logs and crash reports: the email is not printed. */
    override fun toString(): String = "ResetPasswordFormState(step=$step)"

    /** A code can be asked for once the address could be one, as the backend checks it. */
    val canSendCode: Boolean get() = step == ResetStep.EMAIL && isPlausibleEmail(email)

    fun withEmail(email: String) = copy(email = email)

    /** The code was asked for [email]: the code step, which names the address. */
    fun codeSent() = copy(step = ResetStep.CODE)
}
