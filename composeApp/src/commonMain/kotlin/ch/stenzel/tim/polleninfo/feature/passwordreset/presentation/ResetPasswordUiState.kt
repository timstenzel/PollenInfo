package ch.stenzel.tim.polleninfo.feature.passwordreset.presentation

import ch.stenzel.tim.polleninfo.core.result.AppError
import ch.stenzel.tim.polleninfo.feature.passwordreset.domain.model.ResetPasswordFormState

/**
 * The password-reset form. [isSending] is set from the tap on "Send code" until the answer arrives,
 * [isResetting] from the tap on "Reset password" until the new session is stored. [sentTo] is the
 * address the code was asked for, as sent — the code step names it and resets its password. [error]
 * is the last attempt's failure, cleared by the next edit or attempt.
 */
data class ResetPasswordUiState(
    val form: ResetPasswordFormState,
    val isSending: Boolean = false,
    val isResetting: Boolean = false,
    val sentTo: String? = null,
    val error: AppError? = null,
) {
    val canSendCode: Boolean get() = form.canSendCode && !isSending

    val canReset: Boolean get() = form.canReset && !isResetting

    /** Kept out of logs and crash reports: the address is not printed. */
    override fun toString(): String =
        "ResetPasswordUiState(form=$form, isSending=$isSending, isResetting=$isResetting, error=$error)"
}

/** One-off outcomes of the reset screen. */
sealed interface ResetPasswordEvent {

    /** The password was reset and this phone is logged in: the reset and the log-in form close. */
    data object Done : ResetPasswordEvent
}
