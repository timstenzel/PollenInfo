package ch.stenzel.tim.polleninfo.feature.passwordreset.presentation

import ch.stenzel.tim.polleninfo.core.result.AppError
import ch.stenzel.tim.polleninfo.feature.passwordreset.domain.model.ResetPasswordFormState
import ch.stenzel.tim.polleninfo.feature.passwordreset.domain.model.ResetStep

/** The two requests of the reset screen, so an error is worded for the one that failed. */
enum class ResetRequest { SEND_CODE, RESET }

/**
 * The password-reset form. [isSending] is set from the tap on "Send code" or "Send new code" until
 * the answer arrives, [isResetting] from the tap on "Reset password" until the new session is
 * stored. [sentTo] is the address the code was asked for, as sent — the code step names it and
 * resets its password. [resendSeconds] counts down from [RESEND_WAIT_SECONDS] after each accepted
 * request; "Send new code" waits for zero. [error] is the last attempt's failure, from [failedRequest],
 * cleared by the next edit or attempt.
 */
data class ResetPasswordUiState(
    val form: ResetPasswordFormState,
    val isSending: Boolean = false,
    val isResetting: Boolean = false,
    val sentTo: String? = null,
    val resendSeconds: Int = 0,
    val error: AppError? = null,
    val failedRequest: ResetRequest = ResetRequest.SEND_CODE,
) {
    val canSendCode: Boolean get() = form.canSendCode && !isSending

    val canReset: Boolean get() = form.canReset && !isResetting && !isSending

    /** A new code for the same address, once the countdown is over and nothing else runs. */
    val canResend: Boolean
        get() = form.step == ResetStep.CODE && sentTo != null && resendSeconds == 0 && !isSending && !isResetting

    /** Back to the email step, unless a request is running. */
    val canChangeEmail: Boolean get() = form.step == ResetStep.CODE && !isSending && !isResetting

    /** Kept out of logs and crash reports: the address is not printed. */
    override fun toString(): String =
        "ResetPasswordUiState(form=$form, isSending=$isSending, isResetting=$isResetting, " +
            "resendSeconds=$resendSeconds, error=$error, failedRequest=$failedRequest)"
}

/**
 * Seconds "Send new code" waits after an accepted request — the backend's `RESET_RESEND_INTERVAL`, so
 * a tap at zero is never silently dropped by the per-account limit.
 */
const val RESEND_WAIT_SECONDS = 60

/** One-off outcomes of the reset screen. */
sealed interface ResetPasswordEvent {

    /** The password was reset and this phone is logged in: the reset and the log-in form close. */
    data object Done : ResetPasswordEvent
}
