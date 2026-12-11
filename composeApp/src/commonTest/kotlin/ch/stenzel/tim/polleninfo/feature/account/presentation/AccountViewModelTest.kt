package ch.stenzel.tim.polleninfo.feature.account.presentation

import ch.stenzel.tim.polleninfo.core.credentials.FakeCredentialStore
import ch.stenzel.tim.polleninfo.core.credentials.SavedCredential
import ch.stenzel.tim.polleninfo.core.result.AppError
import ch.stenzel.tim.polleninfo.core.result.Result
import ch.stenzel.tim.polleninfo.core.session.FakeSessionRepository
import ch.stenzel.tim.polleninfo.core.session.domain.model.EmailTakenException
import ch.stenzel.tim.polleninfo.core.session.domain.model.InvalidCredentialsException
import ch.stenzel.tim.polleninfo.core.ui.field.type
import ch.stenzel.tim.polleninfo.feature.account.domain.model.AccountMode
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
class AccountViewModelTest {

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

    private fun viewModel(mode: AccountMode = AccountMode.REGISTER) = AccountViewModel(mode, sessions, credentials)

    private fun AccountViewModel.fillValidRegistration() {
        email.type("tim@example.com")
        password.type("correct horse")
        confirmation.type("correct horse")
        onConsentChanged(true)
    }

    /** Drains the one-shot event channel; see `OnboardingViewModelTest.collectEvents`. */
    private fun TestScope.events(viewModel: AccountViewModel): List<AccountEvent> {
        val received = mutableListOf<AccountEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.events.collect { received += it }
        }
        return received
    }

    @Test
    fun `opens in the mode it was given with an empty form`() {
        assertEquals(AccountMode.REGISTER, viewModel(AccountMode.REGISTER).uiState.value.form.mode)
        val login = viewModel(AccountMode.LOGIN).uiState.value
        assertEquals(AccountMode.LOGIN, login.form.mode)
        assertEquals("", login.form.email)
        assertFalse(login.canSubmit)
    }

    @Test
    fun `submitting a valid registration registers with the email and password`() = runTest {
        val viewModel = viewModel()
        viewModel.fillValidRegistration()

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(listOf("tim@example.com" to "correct horse"), sessions.registrations)
    }

    @Test
    fun `isSubmitting holds while the registration is in flight and the consent is frozen`() = runTest {
        sessions.registerGate = CompletableDeferred()
        val viewModel = viewModel()
        viewModel.fillValidRegistration()

        viewModel.submit()
        runCurrent()

        val submitting = viewModel.uiState.value
        assertTrue(submitting.isSubmitting)
        assertFalse(submitting.canSubmit)
        viewModel.onConsentChanged(false)
        viewModel.onModeChanged(AccountMode.LOGIN)
        assertTrue(viewModel.uiState.value.form.consent)
        assertEquals(AccountMode.REGISTER, viewModel.uiState.value.form.mode)

        sessions.registerGate?.complete(Unit)
        advanceUntilIdle()
    }

    @Test
    fun `a registration sends the text as it was when tapped`() = runTest {
        sessions.registerGate = CompletableDeferred()
        val viewModel = viewModel()
        viewModel.fillValidRegistration()

        viewModel.submit()
        runCurrent()
        // The fields are read-only while submitting; a change in code must not reach the request either.
        viewModel.email.type("other@example.com")
        viewModel.password.type("other password")
        runCurrent()
        sessions.registerGate?.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf("tim@example.com" to "correct horse"), sessions.registrations)
        assertEquals(listOf("tim@example.com" to "correct horse"), credentials.saved)
    }

    @Test
    fun `typed text reaches the form and enables the button`() = runTest {
        val viewModel = viewModel()
        viewModel.fillValidRegistration()

        runCurrent()

        val state = viewModel.uiState.value
        assertEquals("tim@example.com", state.form.email)
        assertEquals("correct horse", state.form.password)
        assertEquals("correct horse", state.form.confirmation)
        assertTrue(state.canSubmit)
    }

    @Test
    fun `a second submit while one is in flight sends nothing more`() = runTest {
        sessions.registerGate = CompletableDeferred()
        val viewModel = viewModel()
        viewModel.fillValidRegistration()

        viewModel.submit()
        runCurrent()
        viewModel.submit()
        sessions.registerGate?.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, sessions.registrations.size)
    }

    @Test
    fun `a successful registration sends Done exactly once and stays submitting`() = runTest {
        val viewModel = viewModel()
        val events = events(viewModel)
        viewModel.fillValidRegistration()

        viewModel.submit()
        advanceUntilIdle()
        viewModel.submit()
        advanceUntilIdle()

        assertEquals(listOf<AccountEvent>(AccountEvent.Done), events)
        assertTrue(viewModel.uiState.value.isSubmitting)
        assertEquals(1, sessions.registrations.size)
    }

    @Test
    fun `an incomplete form is not submitted`() = runTest {
        val viewModel = viewModel()
        val events = events(viewModel)
        viewModel.fillValidRegistration()
        viewModel.onConsentChanged(false)

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(emptyList(), sessions.registrations)
        assertEquals(emptyList(), events)
        assertFalse(viewModel.uiState.value.isSubmitting)
    }

    @Test
    fun `a taken email shows EmailTaken and keeps the form`() = runTest {
        sessions.registerResult = Result.Failure(EmailTakenException())
        val viewModel = viewModel()
        val events = events(viewModel)
        viewModel.fillValidRegistration()

        viewModel.submit()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(AppError.EmailTaken, state.error)
        assertFalse(state.isSubmitting)
        assertEquals("tim@example.com", state.form.email)
        assertTrue(state.canSubmit)
        assertEquals(emptyList(), events)
    }

    @Test
    fun `no connection shows Network`() = runTest {
        sessions.registerResult = Result.Failure(IOException("offline"))
        val viewModel = viewModel()
        viewModel.fillValidRegistration()

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(AppError.Network, viewModel.uiState.value.error)
    }

    @Test
    fun `the error is cleared by the next edit`() = runTest {
        sessions.registerResult = Result.Failure(EmailTakenException())
        val viewModel = viewModel()
        viewModel.fillValidRegistration()
        viewModel.submit()
        advanceUntilIdle()

        viewModel.email.type("anna@example.com")
        runCurrent()

        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `an edit to either password clears the error`() = runTest {
        sessions.registerResult = Result.Failure(EmailTakenException())
        val viewModel = viewModel()
        viewModel.fillValidRegistration()
        viewModel.submit()
        advanceUntilIdle()

        viewModel.confirmation.type("correct horse!")
        runCurrent()

        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `the error is cleared by the next submit`() = runTest {
        sessions.registerResult = Result.Failure(EmailTakenException())
        val viewModel = viewModel()
        viewModel.fillValidRegistration()
        viewModel.submit()
        advanceUntilIdle()
        sessions.registerGate = CompletableDeferred()

        viewModel.submit()
        runCurrent()

        assertNull(viewModel.uiState.value.error)
        assertTrue(viewModel.uiState.value.isSubmitting)
        sessions.registerGate?.complete(Unit)
        advanceUntilIdle()
    }

    @Test
    fun `toggling the password visibility keeps the error`() = runTest {
        sessions.registerResult = Result.Failure(EmailTakenException())
        val viewModel = viewModel()
        viewModel.fillValidRegistration()
        viewModel.submit()
        advanceUntilIdle()

        viewModel.onPasswordVisibilityToggled()
        viewModel.onConfirmationVisibilityToggled()

        val state = viewModel.uiState.value
        assertEquals(AppError.EmailTaken, state.error)
        assertTrue(state.form.passwordVisible)
        assertTrue(state.form.confirmationVisible)
    }

    @Test
    fun `switching to log in keeps the email and clears both passwords`() {
        val viewModel = viewModel()
        viewModel.fillValidRegistration()

        viewModel.onModeChanged(AccountMode.LOGIN)

        val form = viewModel.uiState.value.form
        assertEquals(AccountMode.LOGIN, form.mode)
        assertEquals("tim@example.com", form.email)
        assertEquals("", form.password)
        assertEquals("tim@example.com", viewModel.email.text.toString())
        assertEquals("", viewModel.password.text.toString())
        assertEquals("", viewModel.confirmation.text.toString())
    }

    // --- Logging in ---

    private fun AccountViewModel.fillLogin() {
        email.type("tim@example.com")
        password.type("correct horse")
    }

    @Test
    fun `submitting the login form logs in with the email and password and never registers`() = runTest {
        val viewModel = viewModel(AccountMode.LOGIN)
        viewModel.fillLogin()

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(listOf("tim@example.com" to "correct horse"), sessions.logins)
        assertEquals(emptyList(), sessions.registrations)
    }

    @Test
    fun `isSubmitting holds while the login is in flight`() = runTest {
        sessions.loginGate = CompletableDeferred()
        val viewModel = viewModel(AccountMode.LOGIN)
        viewModel.fillLogin()

        viewModel.submit()
        runCurrent()

        assertTrue(viewModel.uiState.value.isSubmitting)
        viewModel.password.type("other")
        runCurrent()
        sessions.loginGate?.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf("tim@example.com" to "correct horse"), sessions.logins)
    }

    @Test
    fun `a successful login sends Done exactly once`() = runTest {
        val viewModel = viewModel(AccountMode.LOGIN)
        val events = events(viewModel)
        viewModel.fillLogin()

        viewModel.submit()
        advanceUntilIdle()
        viewModel.submit()
        advanceUntilIdle()

        assertEquals(listOf<AccountEvent>(AccountEvent.Done), events)
        assertEquals(1, sessions.logins.size)
        assertEquals("tim@example.com", sessions.current?.email)
    }

    @Test
    fun `wrong credentials show InvalidCredentials keep the form and send nothing`() = runTest {
        sessions.loginResult = Result.Failure(InvalidCredentialsException())
        val viewModel = viewModel(AccountMode.LOGIN)
        val events = events(viewModel)
        viewModel.fillLogin()

        viewModel.submit()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(AppError.InvalidCredentials, state.error)
        assertFalse(state.isSubmitting)
        assertEquals("tim@example.com", state.form.email)
        assertEquals(emptyList(), events)

        viewModel.password.type("correct horse!")
        runCurrent()
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `no connection on login shows Network`() = runTest {
        sessions.loginResult = Result.Failure(IOException("offline"))
        val viewModel = viewModel(AccountMode.LOGIN)
        viewModel.fillLogin()

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(AppError.Network, viewModel.uiState.value.error)
    }

    @Test
    fun `a login switched to from registration logs in`() = runTest {
        val viewModel = viewModel(AccountMode.REGISTER)
        viewModel.fillValidRegistration()
        viewModel.onModeChanged(AccountMode.LOGIN)
        viewModel.password.type("correct horse")

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(listOf("tim@example.com" to "correct horse"), sessions.logins)
        assertEquals(emptyList(), sessions.registrations)
    }

    // --- The password manager ---

    @Test
    fun `a successful registration offers the email and password for saving once before Done`() = runTest {
        val viewModel = viewModel()
        val events = events(viewModel)
        viewModel.fillValidRegistration()

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(listOf("tim@example.com" to "correct horse"), credentials.saved)
        assertEquals(listOf<AccountEvent>(AccountEvent.Done), events)
    }

    @Test
    fun `a successful login offers the email and password for saving once`() = runTest {
        val viewModel = viewModel(AccountMode.LOGIN)
        val events = events(viewModel)
        viewModel.fillLogin()

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(listOf("tim@example.com" to "correct horse"), credentials.saved)
        assertEquals(listOf<AccountEvent>(AccountEvent.Done), events)
    }

    @Test
    fun `nothing is offered for saving while the registration is in flight`() = runTest {
        sessions.registerGate = CompletableDeferred()
        val viewModel = viewModel()
        viewModel.fillValidRegistration()

        viewModel.submit()
        runCurrent()

        assertEquals(emptyList(), credentials.saved)
        sessions.registerGate?.complete(Unit)
        advanceUntilIdle()
        assertEquals(1, credentials.saved.size)
    }

    @Test
    fun `a failed registration is not offered for saving`() = runTest {
        sessions.registerResult = Result.Failure(EmailTakenException())
        val viewModel = viewModel()
        viewModel.fillValidRegistration()

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(emptyList(), credentials.saved)
    }

    @Test
    fun `a failed login is not offered for saving`() = runTest {
        sessions.loginResult = Result.Failure(InvalidCredentialsException())
        val viewModel = viewModel(AccountMode.LOGIN)
        viewModel.fillLogin()

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(emptyList(), credentials.saved)
    }

    @Test
    fun `a save that throws still sends Done`() = runTest {
        credentials.saveFailure = IllegalStateException("no password manager")
        val viewModel = viewModel()
        val events = events(viewModel)
        viewModel.fillValidRegistration()

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(listOf<AccountEvent>(AccountEvent.Done), events)
    }

    @Test
    fun `an offered login fills the form and logs in with it`() = runTest {
        credentials.offered = SavedCredential("tim@example.com", "correct horse")
        val viewModel = viewModel(AccountMode.LOGIN)
        val events = events(viewModel)

        advanceUntilIdle()

        assertEquals(1, credentials.offerCalls)
        assertEquals("tim@example.com", viewModel.uiState.value.form.email)
        assertEquals("correct horse", viewModel.uiState.value.form.password)
        assertEquals("tim@example.com", viewModel.email.text.toString())
        assertEquals("correct horse", viewModel.password.text.toString())
        assertEquals(listOf("tim@example.com" to "correct horse"), sessions.logins)
        assertEquals(listOf<AccountEvent>(AccountEvent.Done), events)
    }

    @Test
    fun `logging in with the offered login does not offer it for saving again`() = runTest {
        credentials.offered = SavedCredential("tim@example.com", "correct horse")
        viewModel(AccountMode.LOGIN)

        advanceUntilIdle()

        assertEquals(emptyList(), credentials.saved)
    }

    @Test
    fun `an offered login the backend refuses shows the error and a corrected password is offered for saving`() = runTest {
        credentials.offered = SavedCredential("tim@example.com", "old password")
        sessions.loginResult = Result.Failure(InvalidCredentialsException())
        val viewModel = viewModel(AccountMode.LOGIN)
        advanceUntilIdle()
        assertEquals(AppError.InvalidCredentials, viewModel.uiState.value.error)

        sessions.loginResult = Result.Success(Unit)
        viewModel.password.type("correct horse")
        viewModel.submit()
        advanceUntilIdle()

        assertEquals(listOf("tim@example.com" to "correct horse"), credentials.saved)
    }

    @Test
    fun `no offered login leaves the login form empty and logs nothing in`() = runTest {
        val viewModel = viewModel(AccountMode.LOGIN)
        val events = events(viewModel)

        advanceUntilIdle()

        assertEquals(1, credentials.offerCalls)
        assertEquals("", viewModel.uiState.value.form.email)
        assertEquals("", viewModel.uiState.value.form.password)
        assertFalse(viewModel.uiState.value.isSubmitting)
        assertEquals(emptyList(), sessions.logins)
        assertEquals(emptyList(), events)
    }

    @Test
    fun `the registration form never asks for a saved login`() = runTest {
        credentials.offered = SavedCredential("tim@example.com", "correct horse")
        val viewModel = viewModel(AccountMode.REGISTER)
        viewModel.onModeChanged(AccountMode.LOGIN)

        advanceUntilIdle()

        assertEquals(0, credentials.offerCalls)
        assertEquals("", viewModel.uiState.value.form.email)
        assertEquals(emptyList(), sessions.logins)
    }

    @Test
    fun `an offered login is not used once the user has switched to registering`() = runTest {
        credentials.offered = SavedCredential("tim@example.com", "correct horse")
        val viewModel = viewModel(AccountMode.LOGIN)
        viewModel.onModeChanged(AccountMode.REGISTER)

        advanceUntilIdle()

        assertEquals("", viewModel.uiState.value.form.email)
        assertEquals(emptyList(), sessions.logins)
        assertEquals(emptyList(), sessions.registrations)
    }

    // --- Forgot password ---

    @Test
    fun `forgot password is offered in log-in mode only`() = runTest {
        val viewModel = viewModel(AccountMode.LOGIN)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.showsForgotPassword)

        viewModel.onModeChanged(AccountMode.REGISTER)
        assertFalse(viewModel.uiState.value.showsForgotPassword)
        assertFalse(viewModel(AccountMode.REGISTER).uiState.value.showsForgotPassword)
    }

    @Test
    fun `forgot password opens the reset with the typed address trimmed`() = runTest {
        val viewModel = viewModel(AccountMode.LOGIN)
        val received = events(viewModel)
        advanceUntilIdle()
        viewModel.email.type("  Tim@Example.com ")
        advanceUntilIdle()

        viewModel.onForgotPassword()
        advanceUntilIdle()

        val event = received.single()
        assertTrue(event is AccountEvent.ForgotPassword)
        assertEquals("Tim@Example.com", event.email)
        assertFalse("Tim" in event.toString())
    }

    @Test
    fun `forgot password with nothing typed opens the reset with an empty address`() = runTest {
        val viewModel = viewModel(AccountMode.LOGIN)
        val received = events(viewModel)
        advanceUntilIdle()

        viewModel.onForgotPassword()
        advanceUntilIdle()

        assertEquals("", (received.single() as AccountEvent.ForgotPassword).email)
    }

    @Test
    fun `forgot password does nothing in registration mode or while logging in`() = runTest {
        val register = viewModel(AccountMode.REGISTER)
        val registerEvents = events(register)
        register.onForgotPassword()
        advanceUntilIdle()
        assertTrue(registerEvents.isEmpty())

        sessions.loginGate = CompletableDeferred()
        val login = viewModel(AccountMode.LOGIN)
        val loginEvents = events(login)
        advanceUntilIdle()
        login.email.type("tim@example.com")
        login.password.type("correct horse")
        advanceUntilIdle()
        login.submit()
        runCurrent()
        login.onForgotPassword()
        runCurrent()
        assertTrue(loginEvents.none { it is AccountEvent.ForgotPassword })
    }
}
