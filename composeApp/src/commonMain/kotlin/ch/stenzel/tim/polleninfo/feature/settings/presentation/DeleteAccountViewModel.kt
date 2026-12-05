package ch.stenzel.tim.polleninfo.feature.settings.presentation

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

    private var done = false

    init {
        viewModelScope.launch {
            sessionRepository.session.first { it == null }
            finish()
        }
    }

    /** Ignored while the deletion runs, which sends the password as it was when confirmed. */
    fun onPasswordChanged(password: String) {
        if (_uiState.value.isDeleting) return
        _uiState.update { it.copy(password = password, error = null) }
    }

    fun onPasswordVisibilityToggled() {
        _uiState.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun onDeleteConfirmed() {
        val state = _uiState.value
        if (!state.canDelete) return
        _uiState.update { it.copy(isDeleting = true, error = null) }
        viewModelScope.launch {
            // Not cancellable: leaving the screen mid-request must not stop the repository between
            // the server deleting the account and the phone forgetting its session.
            val result = withContext(NonCancellable) { sessionRepository.deleteAccount(state.password) }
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
        _uiState.value = DeleteAccountUiState()
        _events.send(DeleteAccountEvent.Done)
    }
}
