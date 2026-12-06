package ch.stenzel.tim.polleninfo.feature.settings.presentation

import ch.stenzel.tim.polleninfo.core.result.AppError

/**
 * The account-deletion screen: whether a password has been typed ([hasPassword]; the text itself is
 * the ViewModel's `password` field state), shown in clear text while [passwordVisible], [isDeleting]
 * while the deletion runs, and [error] why the last attempt failed —
 * a wrong password among them — until the next edit or attempt. There is no `Loading` or `Error`:
 * nothing is fetched.
 */
data class DeleteAccountUiState(
    val hasPassword: Boolean = false,
    val passwordVisible: Boolean = false,
    val isDeleting: Boolean = false,
    val error: AppError? = null,
) {
    /** A password has been typed and no deletion is running. */
    val canDelete: Boolean get() = hasPassword && !isDeleting
}

/** One-shot instructions to the account-deletion screen — see `OnboardingEvent` for why these are not state. */
sealed interface DeleteAccountEvent {

    /** The account is gone, or this phone is no longer logged in: there is nothing left to delete. */
    data object Done : DeleteAccountEvent
}
