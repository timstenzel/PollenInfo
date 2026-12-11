package ch.stenzel.tim.polleninfo.feature.account.presentation

import ch.stenzel.tim.polleninfo.core.result.AppError
import ch.stenzel.tim.polleninfo.feature.account.domain.model.AccountFormState
import ch.stenzel.tim.polleninfo.feature.account.domain.model.AccountMode

/**
 * The account form. [isSubmitting] is set from the tap until the answer arrives — and stays set
 * after a success, so the form cannot be sent twice on the way out. [error] is the last attempt's
 * failure, cleared by the next edit or submit.
 */
data class AccountUiState(
    val form: AccountFormState,
    val isSubmitting: Boolean = false,
    val error: AppError? = null,
) {
    val canSubmit: Boolean get() = form.canSubmit && !isSubmitting

    /** "Forgot password?" belongs to the log-in form alone. */
    val showsForgotPassword: Boolean get() = form.mode == AccountMode.LOGIN
}

/** What the account screen should do once. */
sealed interface AccountEvent {
    /** Logged in: go back to where the form was opened from. */
    data object Done : AccountEvent

    /** Open the password reset with [email], the address typed so far (trimmed, maybe empty). */
    class ForgotPassword(val email: String) : AccountEvent {
        /** Kept out of logs: the address is not printed. */
        override fun toString(): String = "ForgotPassword"
    }
}
