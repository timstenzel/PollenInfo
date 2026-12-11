package ch.stenzel.tim.polleninfo.feature.passwordreset.presentation

import ch.stenzel.tim.polleninfo.core.credentials.FakeCredentialStore
import ch.stenzel.tim.polleninfo.core.result.AppError
import ch.stenzel.tim.polleninfo.core.result.Result
import ch.stenzel.tim.polleninfo.core.session.FakeSessionRepository
import ch.stenzel.tim.polleninfo.core.session.domain.model.InvalidResetCodeException
import ch.stenzel.tim.polleninfo.core.session.domain.model.TooManyAttemptsException
import ch.stenzel.tim.polleninfo.core.ui.field.type
import ch.stenzel.tim.polleninfo.feature.passwordreset.domain.model.ResetStep
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ResetPasswordViewModelTest {

    private val sessions = FakeSessionRepository()
    private val credentials = FakeCredentialStore()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(email: String? = "tim@example.com") = ResetPasswordViewModel(email, sessions, credentials)

    @Test
    fun `opens on the email step with the address from the log-in form`() = runTest {
        val viewModel = viewModel("tim@example.com")
        advanceUntilIdle()

        assertEquals("tim@example.com", viewModel.email.text.toString())
        val state = viewModel.uiState.value
        assertEquals(ResetStep.EMAIL, state.form.step)
        assertEquals("tim@example.com", state.form.email)
        assertTrue(state.canSendCode)
    }

    @Test
    fun `opens with an empty address when none was typed`() = runTest {
        val viewModel = viewModel(null)
        advanceUntilIdle()

        assertEquals("", viewModel.email.text.toString())
        assertFalse(viewModel.uiState.value.canSendCode)
    }

    @Test
    fun `sending asks for a code for the trimmed address and moves to the code step`() = runTest {
        val viewModel = viewModel(null)
        viewModel.email.type("  anna@example.com ")
        advanceUntilIdle()

        viewModel.sendCode()
        advanceUntilIdle()

        assertEquals(listOf("anna@example.com"), sessions.resetRequests)
        val state = viewModel.uiState.value
        assertEquals(ResetStep.CODE, state.form.step)
        assertEquals("anna@example.com", state.sentTo)
        assertFalse(state.isSending)
        assertNull(state.error)
    }

    @Test
    fun `while sending the button is busy and a second tap sends nothing`() = runTest {
        val gate = CompletableDeferred<Unit>()
        sessions.resetRequestGate = gate
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.sendCode()
        runCurrent()
        assertTrue(viewModel.uiState.value.isSending)
        assertFalse(viewModel.uiState.value.canSendCode)
        assertEquals(ResetStep.EMAIL, viewModel.uiState.value.form.step)
        viewModel.sendCode()
        runCurrent()

        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(1, sessions.resetRequests.size)
        assertEquals(ResetStep.CODE, viewModel.uiState.value.form.step)
    }

    @Test
    fun `an implausible address sends nothing`() = runTest {
        val viewModel = viewModel("tim")
        advanceUntilIdle()

        viewModel.sendCode()
        advanceUntilIdle()

        assertTrue(sessions.resetRequests.isEmpty())
        assertEquals(ResetStep.EMAIL, viewModel.uiState.value.form.step)
    }

    @Test
    fun `too many attempts shows its error and stays on the email step`() = runTest {
        sessions.resetRequestResult = Result.Failure(TooManyAttemptsException())
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.sendCode()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(AppError.TooManyAttempts, state.error)
        assertEquals(ResetStep.EMAIL, state.form.step)
        assertFalse(state.isSending)
        assertNull(state.sentTo)
        assertTrue(state.canSendCode)
    }

    @Test
    fun `a network failure shows its error and stays on the email step`() = runTest {
        sessions.resetRequestResult = Result.Failure(IOException("offline"))
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.sendCode()
        advanceUntilIdle()

        assertEquals(AppError.Network, viewModel.uiState.value.error)
        assertEquals(ResetStep.EMAIL, viewModel.uiState.value.form.step)
    }

    @Test
    fun `editing the address clears the error and sending again can succeed`() = runTest {
        sessions.resetRequestResult = Result.Failure(IOException("offline"))
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.sendCode()
        advanceUntilIdle()

        viewModel.email.type("anna@example.com")
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.error)

        sessions.resetRequestResult = Result.Success(Unit)
        viewModel.sendCode()
        advanceUntilIdle()
        assertEquals(ResetStep.CODE, viewModel.uiState.value.form.step)
        assertEquals("anna@example.com", viewModel.uiState.value.sentTo)
    }

    @Test
    fun `the state never prints the address`() = runTest {
        val viewModel = viewModel()
        viewModel.sendCode()
        advanceUntilIdle()

        assertFalse("tim" in viewModel.uiState.value.toString())
    }

    private fun TestScope.events(viewModel: ResetPasswordViewModel): List<ResetPasswordEvent> {
        val received = mutableListOf<ResetPasswordEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.events.collect { received += it }
        }
        return received
    }

    /** A view model on the code step for tim@example.com. */
    private fun TestScope.onCodeStep(): ResetPasswordViewModel {
        val viewModel = viewModel("tim@example.com")
        advanceUntilIdle()
        viewModel.sendCode()
        advanceUntilIdle()
        assertEquals(ResetStep.CODE, viewModel.uiState.value.form.step)
        return viewModel
    }

    private fun TestScope.fill(
        viewModel: ResetPasswordViewModel,
        code: String = "123456",
        password: String = "a new password",
        confirmation: String = password,
    ) {
        viewModel.code.type(code)
        viewModel.password.type(password)
        viewModel.confirmation.type(confirmation)
        advanceUntilIdle()
    }

    @Test
    fun `reset password is enabled only with a complete code and a valid matching password`() = runTest {
        val viewModel = onCodeStep()

        fill(viewModel, code = "12345")
        assertFalse(viewModel.uiState.value.canReset)
        fill(viewModel, password = "1234567")
        assertFalse(viewModel.uiState.value.canReset)
        fill(viewModel, password = "12345678", confirmation = "12345679")
        assertFalse(viewModel.uiState.value.canReset)
        fill(viewModel, password = "12345678")
        assertTrue(viewModel.uiState.value.canReset)
    }

    @Test
    fun `an incomplete form resets nothing`() = runTest {
        val viewModel = onCodeStep()
        fill(viewModel, code = "12345")

        viewModel.reset()
        advanceUntilIdle()

        assertTrue(sessions.resets.isEmpty())
    }

    @Test
    fun `success resets for the address the code was sent to and offers the new password then is done once`() =
        runTest {
            val viewModel = onCodeStep()
            val events = events(viewModel)
            fill(viewModel)

            viewModel.reset()
            advanceUntilIdle()

            assertEquals(listOf(Triple("tim@example.com", "123456", "a new password")), sessions.resets)
            assertEquals(listOf("tim@example.com" to "a new password"), credentials.saved)
            assertEquals(listOf<ResetPasswordEvent>(ResetPasswordEvent.Done), events)
            assertEquals("tim@example.com", sessions.current?.email)
        }

    @Test
    fun `a password manager that throws still leaves logged in and done`() = runTest {
        credentials.saveFailure = IllegalStateException("broken")
        val viewModel = onCodeStep()
        val events = events(viewModel)
        fill(viewModel)

        viewModel.reset()
        advanceUntilIdle()

        assertEquals(listOf<ResetPasswordEvent>(ResetPasswordEvent.Done), events)
    }

    @Test
    fun `while resetting the button is busy the fields are kept and a second tap resets nothing`() = runTest {
        val gate = CompletableDeferred<Unit>()
        sessions.resetGate = gate
        val viewModel = onCodeStep()
        val events = events(viewModel)
        fill(viewModel)

        viewModel.reset()
        runCurrent()
        assertTrue(viewModel.uiState.value.isResetting)
        assertFalse(viewModel.uiState.value.canReset)
        viewModel.reset()
        runCurrent()
        assertTrue(events.isEmpty())
        assertTrue(credentials.saved.isEmpty())

        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(1, sessions.resets.size)
        assertEquals(listOf<ResetPasswordEvent>(ResetPasswordEvent.Done), events)
    }

    @Test
    fun `an invalid code shows its error and stays on the code step`() = runTest {
        sessions.resetResult = Result.Failure(InvalidResetCodeException())
        val viewModel = onCodeStep()
        val events = events(viewModel)
        fill(viewModel)

        viewModel.reset()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(AppError.InvalidResetCode, state.error)
        assertEquals(ResetStep.CODE, state.form.step)
        assertFalse(state.isResetting)
        assertTrue(state.canReset)
        assertTrue(events.isEmpty())
        assertTrue(credentials.saved.isEmpty())
    }

    @Test
    fun `a network failure shows its error and stays on the code step`() = runTest {
        sessions.resetResult = Result.Failure(IOException("offline"))
        val viewModel = onCodeStep()
        val events = events(viewModel)
        fill(viewModel)

        viewModel.reset()
        advanceUntilIdle()

        assertEquals(AppError.Network, viewModel.uiState.value.error)
        assertEquals(ResetStep.CODE, viewModel.uiState.value.form.step)
        assertTrue(events.isEmpty())
    }

    @Test
    fun `editing the code clears the error`() = runTest {
        sessions.resetResult = Result.Failure(InvalidResetCodeException())
        val viewModel = onCodeStep()
        fill(viewModel)
        viewModel.reset()
        advanceUntilIdle()

        viewModel.code.type("654321")
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `the visibility toggles show and hide each password`() = runTest {
        val viewModel = onCodeStep()

        viewModel.onPasswordVisibilityToggled()
        assertTrue(viewModel.uiState.value.form.passwordVisible)
        assertFalse(viewModel.uiState.value.form.confirmationVisible)
        viewModel.onConfirmationVisibilityToggled()
        viewModel.onPasswordVisibilityToggled()
        assertFalse(viewModel.uiState.value.form.passwordVisible)
        assertTrue(viewModel.uiState.value.form.confirmationVisible)
    }
}
