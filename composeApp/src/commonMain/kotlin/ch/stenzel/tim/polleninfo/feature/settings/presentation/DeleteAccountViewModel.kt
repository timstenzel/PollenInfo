package ch.stenzel.tim.polleninfo.feature.settings.presentation

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ch.stenzel.tim.polleninfo.core.result.Result
import ch.stenzel.tim.polleninfo.core.session.domain.model.SignedOutException
import ch.stenzel.tim.polleninfo.core.session.domain.model.toSessionAppError
import ch.stenzel.tim.polleninfo.core.session.domain.repository.SessionRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Deleting the account, opened from Settings: the password is asked again, and a wrong one — or any
 * other failure — stays on the screen under the field. A success, a backend that no longer knows the
 * session, and a logout anywhere else all end in [DeleteAccountEvent.Done], sent once.
 *
 * The typed password lives in [password], which the screen's field edits; whether there is one reaches
 * [DeleteAccountUiState.hasPassword] through `snapshotFlow`. The deletion sends the password as it was
 * when confirmed, and the field is read-only while it runs.
 *
 * A screen of its own rather than a dialog: on iOS, a text field inside a Compose dialog gets a
 * keyboard hidden behind the dialog and scrambled input (`iosApp/CHECKLIST.md`, row 28).
 */
class DeleteAccountViewModel(
    private val sessionRepository: SessionRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DeleteAccountUiState())
    val uiState: StateFlow<DeleteAccountUiState> = _uiState.asStateFlow()

    private val _events = Channel<DeleteAccountEvent>(Channel.BUFFERED)
    val events: Flow<DeleteAccountEvent> = _events.receiveAsFlow()

    val password = TextFieldState()

    private var done = false

    init {
        viewModelScope.launch {
            // `snapshotFlow` emits the text first, then on every change: each later value is an edit.
            snapshotFlow { password.text.toString() }.drop(1).collect { text ->
                _uiState.update { state ->
                    if (state.isDeleting) state.copy(hasPassword = text.isNotEmpty())
                    else state.copy(hasPassword = text.isNotEmpty(), error = null)
                }
            }
        }
        viewModelScope.launch {
            sessionRepository.session.first { it == null }
            finish()
        }
    }

    fun onPasswordVisibilityToggled() {
        _uiState.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun onDeleteConfirmed() {
        // The field's text now, not the state's last view of it, which `snapshotFlow` may not have updated yet.
        val typed = password.text.toString()
        if (typed.isEmpty() || _uiState.value.isDeleting) return
        _uiState.update { it.copy(hasPassword = true, isDeleting = true, error = null) }
        viewModelScope.launch {
            // Not cancellable: leaving the screen mid-request must not stop the repository between
            // the server deleting the account and the phone forgetting its session.
            val result = withContext(NonCancellable) { sessionRepository.deleteAccount(typed) }
            when (result) {
                is Result.Success -> finish()
                is Result.Failure ->
                    if (result.exception is SignedOutException) {
                        finish()
                    } else {
                        _uiState.update { it.copy(isDeleting = false, error = result.exception.toSessionAppError()) }
                    }
            }
        }
    }

    /** Forgets the password and leaves, at most once. */
    private suspend fun finish() {
        if (done) return
        done = true
        password.clearText()
        _uiState.value = DeleteAccountUiState()
        _events.send(DeleteAccountEvent.Done)
    }
}
