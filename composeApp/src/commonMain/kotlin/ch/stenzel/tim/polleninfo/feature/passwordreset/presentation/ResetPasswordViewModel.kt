package ch.stenzel.tim.polleninfo.feature.passwordreset.presentation

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ch.stenzel.tim.polleninfo.core.result.Result
import ch.stenzel.tim.polleninfo.core.session.domain.model.toSessionAppError
import ch.stenzel.tim.polleninfo.core.session.domain.repository.SessionRepository
import ch.stenzel.tim.polleninfo.feature.passwordreset.domain.model.ResetPasswordFormState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Resetting a forgotten password. Opens on the email step with [initialEmail] — what the log-in form
 * held — filled in. "Send code" asks the backend for a code; once it has answered, the code step
 * says that a code was sent if the address has an account (the backend never tells which). A
 * failure keeps the email step and shows its error.
 *
 * The typed email lives in [email], which the screen's field edits; it reaches the form through
 * `snapshotFlow`, and every edit clears the last error. The field is read-only while sending.
 */
class ResetPasswordViewModel(
    initialEmail: String?,
    private val sessionRepository: SessionRepository,
) : ViewModel() {

    val email = TextFieldState(initialEmail.orEmpty())

    private val _uiState = MutableStateFlow(ResetPasswordUiState(ResetPasswordFormState(email = initialEmail.orEmpty())))
    val uiState: StateFlow<ResetPasswordUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            snapshotFlow { email.text.toString() }.collect { text ->
                _uiState.update { state ->
                    val form = state.form.withEmail(text)
                    when {
                        form == state.form -> state
                        state.isSending -> state.copy(form = form)
                        else -> state.copy(form = form, error = null)
                    }
                }
            }
        }
    }

    /** Ignored unless an address could be one and nothing is being sent yet. */
    fun sendCode() {
        // The field's text now, not the form's last copy of it, which `snapshotFlow` may not have updated yet.
        val form = _uiState.value.form.withEmail(email.text.toString())
        if (!_uiState.value.copy(form = form).canSendCode) return

        val address = form.email.trim()
        _uiState.update { it.copy(form = form, isSending = true, error = null) }
        viewModelScope.launch {
            when (val result = sessionRepository.requestPasswordReset(address)) {
                is Result.Success -> _uiState.update {
                    it.copy(form = it.form.codeSent(), isSending = false, sentTo = address)
                }
                is Result.Failure -> _uiState.update {
                    it.copy(isSending = false, error = result.exception.toSessionAppError())
                }
            }
        }
    }
}
