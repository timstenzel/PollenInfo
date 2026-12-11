package ch.stenzel.tim.polleninfo.feature.passwordreset.presentation

import ch.stenzel.tim.polleninfo.core.result.AppError
import ch.stenzel.tim.polleninfo.feature.passwordreset.domain.model.ResetPasswordFormState

/**
 * The password-reset form. [isSending] is set from the tap on "Send code" until the answer arrives.
 * [sentTo] is the address the code was asked for, as sent — the code step names it. [error] is the
 * last attempt's failure, cleared by the next edit or attempt.
 */
data class ResetPasswordUiState(
    val form: ResetPasswordFormState,
    val isSending: Boolean = false,
    val sentTo: String? = null,
    val error: AppError? = null,
) {
    val canSendCode: Boolean get() = form.canSendCode && !isSending

    /** Kept out of logs and crash reports: the address is not printed. */
    override fun toString(): String = "ResetPasswordUiState(form=$form, isSending=$isSending, error=$error)"
}
