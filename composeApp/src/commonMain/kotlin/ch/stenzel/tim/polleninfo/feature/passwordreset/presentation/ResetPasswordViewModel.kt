package ch.stenzel.tim.polleninfo.feature.passwordreset.presentation

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ch.stenzel.tim.polleninfo.core.credentials.CredentialStore
import ch.stenzel.tim.polleninfo.core.result.Result
import ch.stenzel.tim.polleninfo.core.session.domain.model.toSessionAppError
import ch.stenzel.tim.polleninfo.core.session.domain.repository.SessionRepository
import ch.stenzel.tim.polleninfo.feature.passwordreset.domain.model.ResetPasswordFormState
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds

/**
 * Resetting a forgotten password. Opens on the email step with [initialEmail] — what the log-in form
 * held — filled in. "Send code" asks the backend for a code; once it has answered, the code step
 * says that a code was sent if the address has an account (the backend never tells which). A
 * failure keeps the email step and shows its error.
 *
 * Each accepted request starts a countdown of [RESEND_WAIT_SECONDS] (on the main dispatcher's time);
 * at zero "Send new code" asks again for the same address and stays on the code step. "Change email"
 * goes back to the email step with the address kept.
 *
 * On the code step the user types the emailed code and a new password twice; "Reset password" sets
 * it, and the repository stores the new session exactly as after a log-in. The phone's password
 * manager ([CredentialStore]) is then offered the new password, and [ResetPasswordEvent.Done] follows
 * once, whatever the user answers. A failure keeps the code step and shows its error.
 *
 * The typed text lives in [email], [code], [password] and [confirmation], which the screen's fields
 * edit; it reaches the form through `snapshotFlow`, and every edit clears the last error. The fields
 * are read-only while a request runs.
 */
class ResetPasswordViewModel(
    initialEmail: String?,
    private val sessionRepository: SessionRepository,
    private val credentialStore: CredentialStore,
) : ViewModel() {

    val email = TextFieldState(initialEmail.orEmpty())
    val code = TextFieldState()
    val password = TextFieldState()
    val confirmation = TextFieldState()

    private val _uiState = MutableStateFlow(ResetPasswordUiState(ResetPasswordFormState(email = initialEmail.orEmpty())))
    val uiState: StateFlow<ResetPasswordUiState> = _uiState.asStateFlow()

    private val _events = Channel<ResetPasswordEvent>(Channel.BUFFERED)
    val events: Flow<ResetPasswordEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            snapshotFlow { currentText() }.collect { text ->
                _uiState.update { state ->
                    val form = state.form.withText(text)
                    when {
                        form == state.form -> state
                        state.isBusy -> state.copy(form = form)
                        else -> state.copy(form = form, error = null)
                    }
                }
            }
        }
    }

    private var countdown: Job? = null

    /** Ignored unless an address could be one and nothing is being sent yet. */
    fun sendCode() {
        // The fields' text now, not the form's last copy of it, which `snapshotFlow` may not have updated yet.
        val form = _uiState.value.form.withText(currentText())
        if (!_uiState.value.copy(form = form).canSendCode) return
        request(form, form.email.trim())
    }

    /** A new code for the address the last one was sent to; ignored while the countdown runs. */
    fun resendCode() {
        val form = _uiState.value.form.withText(currentText())
        val state = _uiState.value.copy(form = form)
        val address = state.sentTo
        if (!state.canResend || address == null) return
        request(form, address)
    }

    /** Back to the email step with the address kept; ignored while a request runs. */
    fun changeEmail() {
        if (!_uiState.value.canChangeEmail) return
        _uiState.update { it.copy(form = it.form.changeEmail(), error = null) }
    }

    /** Asks for a code for [address]; success shows the code step and starts the countdown. */
    private fun request(form: ResetPasswordFormState, address: String) {
        _uiState.update { it.copy(form = form, isSending = true, error = null) }
        viewModelScope.launch {
            when (val result = sessionRepository.requestPasswordReset(address)) {
                is Result.Success -> {
                    _uiState.update { it.copy(form = it.form.codeSent(), isSending = false, sentTo = address) }
                    startCountdown()
                }
                is Result.Failure -> _uiState.update {
                    it.copy(
                        isSending = false,
                        error = result.exception.toSessionAppError(),
                        failedRequest = ResetRequest.SEND_CODE,
                    )
                }
            }
        }
    }

    private fun startCountdown() {
        countdown?.cancel()
        _uiState.update { it.copy(resendSeconds = RESEND_WAIT_SECONDS) }
        countdown = viewModelScope.launch {
            for (left in RESEND_WAIT_SECONDS - 1 downTo 0) {
                delay(1.seconds)
                _uiState.update { it.copy(resendSeconds = left) }
            }
        }
    }

    /** Only what is shown changes, so it is allowed while resetting and keeps the error. */
    fun onPasswordVisibilityToggled() = _uiState.update { it.copy(form = it.form.togglePasswordVisible()) }

    fun onConfirmationVisibilityToggled() =
        _uiState.update { it.copy(form = it.form.toggleConfirmationVisible()) }

    /** Ignored unless the code step can be sent and nothing is being sent yet. */
    fun reset() {
        val form = _uiState.value.form.withText(currentText())
        val state = _uiState.value.copy(form = form)
        val address = state.sentTo
        if (!state.canReset || address == null) return

        _uiState.update { it.copy(form = form, isResetting = true, error = null) }
        viewModelScope.launch {
            when (val result = sessionRepository.resetPassword(address, form.code, form.password)) {
                is Result.Success -> {
                    saveLogin(address, form.password)
                    _events.send(ResetPasswordEvent.Done)
                }
                is Result.Failure -> _uiState.update {
                    it.copy(
                        isResetting = false,
                        error = result.exception.toSessionAppError(),
                        failedRequest = ResetRequest.RESET,
                    )
                }
            }
        }
    }

    /** The store promises never to throw; should one break that, the user is still logged in and leaves. */
    private suspend fun saveLogin(email: String, password: String) {
        try {
            credentialStore.save(email, password)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Nothing to show: saving was only an offer.
        }
    }

    private val ResetPasswordUiState.isBusy: Boolean get() = isSending || isResetting

    private fun currentText() =
        FormText(email.text.toString(), code.text.toString(), password.text.toString(), confirmation.text.toString())

    private fun ResetPasswordFormState.withText(text: FormText) =
        withEmail(text.email).withCode(text.code).withPassword(text.password).withConfirmation(text.confirmation)
}

/** What the four fields hold at one moment. Kept out of logs: nothing typed is printed. */
private data class FormText(val email: String, val code: String, val password: String, val confirmation: String) {
    override fun toString() = "FormText"
}
