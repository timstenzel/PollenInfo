package ch.stenzel.tim.polleninfo.feature.settings.presentation

import androidx.lifecycle.viewModelScope
import ch.stenzel.tim.polleninfo.core.result.AppError
import ch.stenzel.tim.polleninfo.core.result.Result
import ch.stenzel.tim.polleninfo.core.session.FakeSessionRepository
import ch.stenzel.tim.polleninfo.core.session.domain.model.InvalidCredentialsException
import ch.stenzel.tim.polleninfo.core.session.domain.model.SignedOutException
import ch.stenzel.tim.polleninfo.core.session.testSession
import ch.stenzel.tim.polleninfo.core.ui.field.type
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.io.IOException
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DeleteAccountViewModelTest {

    private val sessions = FakeSessionRepository().apply { current = testSession }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** The view model with its events collected into the returned list from the start. */
    private fun TestScope.viewModelWithEvents(): Pair<DeleteAccountViewModel, List<DeleteAccountEvent>> {
        val viewModel = DeleteAccountViewModel(sessions)
        val events = mutableListOf<DeleteAccountEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.toList(events) }
        advanceUntilIdle()
        return viewModel to events
    }

    @Test
    fun `starts empty and cannot be confirmed without a password`() = runTest {
        val (viewModel, events) = viewModelWithEvents()

        val state = viewModel.uiState.value
        assertEquals("", viewModel.password.text.toString())
        assertFalse(state.hasPassword)
        assertFalse(state.canDelete)
        viewModel.onDeleteConfirmed()
        advanceUntilIdle()
        assertEquals(emptyList(), sessions.deletions)
        assertEquals(emptyList(), events)
    }

    @Test
    fun `the password visibility toggles`() = runTest {
        val (viewModel, _) = viewModelWithEvents()

        viewModel.onPasswordVisibilityToggled()
        assertTrue(viewModel.uiState.value.passwordVisible)
        viewModel.onPasswordVisibilityToggled()
        assertFalse(viewModel.uiState.value.passwordVisible)
    }

    @Test
    fun `isDeleting is set while the deletion runs and later text and repeated taps are not sent`() = runTest {
        val gate = CompletableDeferred<Unit>()
        sessions.deleteGate = gate
        val (viewModel, _) = viewModelWithEvents()
        viewModel.password.type("correct horse")

        viewModel.onDeleteConfirmed()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isDeleting)
        assertFalse(state.canDelete)
        // The field is read-only while deleting; a change in code must not reach the request either.
        viewModel.password.type("other")
        advanceUntilIdle()
        viewModel.onDeleteConfirmed()

        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf("correct horse"), sessions.deletions)
    }

    @Test
    fun `a started deletion finishes even when the screen is left while it runs`() = runTest {
        val gate = CompletableDeferred<Unit>()
        sessions.deleteGate = gate
        val (viewModel, _) = viewModelWithEvents()
        viewModel.password.type("correct horse")
        viewModel.onDeleteConfirmed()
        advanceUntilIdle()

        // Leaving the screen clears the view model, which cancels its scope.
        viewModel.viewModelScope.cancel()
        gate.complete(Unit)
        advanceUntilIdle()

        // The deletion ran to its end, so the session it ended is not left on the phone.
        assertNull(sessions.current)
    }

    @Test
    fun `a successful deletion forgets the password and is done once`() = runTest {
        val (viewModel, events) = viewModelWithEvents()
        viewModel.password.type("correct horse")

        viewModel.onDeleteConfirmed()
        advanceUntilIdle()

        // The fake logs out on success, so the session ending must not send a second Done.
        assertEquals(listOf("correct horse"), sessions.deletions)
        assertEquals(listOf<DeleteAccountEvent>(DeleteAccountEvent.Done), events)
        assertEquals("", viewModel.password.text.toString())
        assertNull(sessions.current)
    }

    @Test
    fun `a wrong password stays with its error until the next edit`() = runTest {
        sessions.deleteResult = Result.Failure(InvalidCredentialsException())
        val (viewModel, events) = viewModelWithEvents()
        viewModel.password.type("wrong horse")

        viewModel.onDeleteConfirmed()
        advanceUntilIdle()

        var state = viewModel.uiState.value
        assertFalse(state.isDeleting)
        assertEquals(AppError.InvalidCredentials, state.error)
        assertEquals("wrong horse", viewModel.password.text.toString())
        assertEquals(emptyList(), events)

        viewModel.password.type("correct horse")
        advanceUntilIdle()
        state = viewModel.uiState.value
        assertNull(state.error)
        assertTrue(state.canDelete)
    }

    @Test
    fun `a transport failure stays with Network`() = runTest {
        sessions.deleteResult = Result.Failure(IOException("offline"))
        val (viewModel, events) = viewModelWithEvents()
        viewModel.password.type("correct horse")

        viewModel.onDeleteConfirmed()
        advanceUntilIdle()

        assertEquals(AppError.Network, viewModel.uiState.value.error)
        assertEquals(emptyList(), events)
    }

    @Test
    fun `a session the backend no longer knows is done`() = runTest {
        sessions.deleteResult = Result.Failure(SignedOutException())
        val (viewModel, events) = viewModelWithEvents()
        viewModel.password.type("correct horse")

        viewModel.onDeleteConfirmed()
        sessions.current = null
        advanceUntilIdle()

        assertEquals(listOf<DeleteAccountEvent>(DeleteAccountEvent.Done), events)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `logging out elsewhere is done and forgets the password`() = runTest {
        val (viewModel, events) = viewModelWithEvents()
        viewModel.password.type("correct horse")

        sessions.current = null
        advanceUntilIdle()

        assertEquals(listOf<DeleteAccountEvent>(DeleteAccountEvent.Done), events)
        assertEquals("", viewModel.password.text.toString())
        assertEquals(emptyList(), sessions.deletions)
    }
}
