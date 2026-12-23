package ch.stenzel.tim.polleninfo.core.diary.data.repository

import ch.stenzel.tim.polleninfo.core.diary.data.remote.DiaryApiService
import ch.stenzel.tim.polleninfo.core.diary.domain.model.DiaryEntry
import ch.stenzel.tim.polleninfo.core.diary.domain.model.Feeling
import ch.stenzel.tim.polleninfo.core.network.createHttpClient
import ch.stenzel.tim.polleninfo.core.result.AppError
import ch.stenzel.tim.polleninfo.core.result.Result
import ch.stenzel.tim.polleninfo.core.session.FakeSessionRepository
import ch.stenzel.tim.polleninfo.core.session.domain.model.Session
import ch.stenzel.tim.polleninfo.core.session.domain.model.SignedOutException
import ch.stenzel.tim.polleninfo.core.session.domain.model.toSessionAppError
import ch.stenzel.tim.polleninfo.core.session.testSession
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

/**
 * Through a real Ktor client backed by [MockEngine], so the JSON contract with the backend's diary
 * routes is under test alongside the session handling.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DiaryRepositoryImplTest {

    private val jsonHeaders = headersOf("Content-Type" to listOf("application/json"))
    private val sessions = FakeSessionRepository(initial = testSession)
    private val recorded = mutableListOf<HttpRequestData>()

    private fun repository(
        handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): DiaryRepositoryImpl {
        val engine = MockEngine { request ->
            recorded += request
            handler(request)
        }
        return DiaryRepositoryImpl(DiaryApiService(createHttpClient(engine), "http://backend.test:8080"), sessions)
    }

    private fun MockRequestHandleScope.entry(status: HttpStatusCode, feeling: String = "GOOD") =
        respond("""{"date":"2026-10-15","feeling":"$feeling"}""", status, jsonHeaders)

    private fun <T> Result<T>.failure(): Exception = assertIs<Result.Failure>(this).exception

    @Test
    fun `record posts the feeling with the session's bearer token`() = runTest {
        val repository = repository { entry(HttpStatusCode.Created, feeling = "VERY_BAD") }

        repository.record(Feeling.VERY_BAD)

        val request = recorded.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("http://backend.test:8080/users/me/diary", request.url.toString())
        assertEquals("Bearer ${testSession.token}", request.headers[HttpHeaders.Authorization])
        val body = Json.parseToJsonElement((request.body as TextContent).text).jsonObject
        assertEquals(setOf("feeling"), body.keys)
        assertEquals(JsonPrimitive("VERY_BAD"), body["feeling"])
    }

    @Test
    fun `record maps a 201 to the stored answer`() = runTest {
        val repository = repository { entry(HttpStatusCode.Created) }

        assertEquals(
            Result.Success(DiaryEntry(LocalDate(2026, 10, 15), Feeling.GOOD)),
            repository.record(Feeling.GOOD),
        )
    }

    @Test
    fun `record maps a 200 to the first answer the account kept`() = runTest {
        // Today was answered already; the backend returns that answer, not the one just sent.
        val repository = repository { entry(HttpStatusCode.OK, feeling = "GOOD") }

        assertEquals(
            Result.Success(DiaryEntry(LocalDate(2026, 10, 15), Feeling.GOOD)),
            repository.record(Feeling.VERY_BAD),
        )
    }

    /** Everything [DiaryRepositoryImpl.recorded] emits from now on, collected for the test's length. */
    private fun TestScope.recordedBy(repository: DiaryRepositoryImpl): List<DiaryEntry> {
        val emitted = mutableListOf<DiaryEntry>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { repository.recorded.collect { emitted += it } }
        return emitted
    }

    @Test
    fun `recorded emits the stored answer of a 201`() = runTest {
        val repository = repository { entry(HttpStatusCode.Created, feeling = "BAD") }
        val emitted = recordedBy(repository)

        repository.record(Feeling.BAD)

        assertEquals(listOf(DiaryEntry(LocalDate(2026, 10, 15), Feeling.BAD)), emitted)
    }

    @Test
    fun `recorded emits the first answer of a 200 rather than the one sent`() = runTest {
        val repository = repository { entry(HttpStatusCode.OK, feeling = "GOOD") }
        val emitted = recordedBy(repository)

        repository.record(Feeling.VERY_BAD)

        assertEquals(listOf(DiaryEntry(LocalDate(2026, 10, 15), Feeling.GOOD)), emitted)
    }

    @Test
    fun `recorded emits nothing for a server error`() = runTest {
        val repository = repository { respondError(HttpStatusCode.BadGateway) }
        val emitted = recordedBy(repository)

        repository.record(Feeling.GOOD)

        assertEquals(emptyList(), emitted)
    }

    @Test
    fun `recorded emits nothing for a 401`() = runTest {
        val repository = repository { respondError(HttpStatusCode.Unauthorized) }
        val emitted = recordedBy(repository)

        repository.record(Feeling.GOOD)

        assertEquals(emptyList(), emitted)
    }

    @Test
    fun `recorded emits nothing without a session`() = runTest {
        sessions.current = null
        val repository = repository { entry(HttpStatusCode.Created) }
        val emitted = recordedBy(repository)

        repository.record(Feeling.GOOD)

        assertEquals(emptyList(), emitted)
    }

    @Test
    fun `recorded replays nothing to a later collector`() = runTest {
        val repository = repository { entry(HttpStatusCode.Created) }
        repository.record(Feeling.GOOD)

        assertEquals(emptyList(), recordedBy(repository))
    }

    @Test
    fun `today and entries emit nothing on recorded`() = runTest {
        val repository = repository { request ->
            if (request.url.encodedPath.endsWith("/today")) entry(HttpStatusCode.OK) else respond("[]", HttpStatusCode.OK, jsonHeaders)
        }
        val emitted = recordedBy(repository)

        repository.today()
        repository.entries(sep4, oct3)

        assertEquals(emptyList(), emitted)
    }

    @Test
    fun `today maps a 200 to today's answer`() = runTest {
        val repository = repository { entry(HttpStatusCode.OK, feeling = "BAD") }

        assertEquals(Result.Success(DiaryEntry(LocalDate(2026, 10, 15), Feeling.BAD)), repository.today())
        val request = recorded.single()
        assertEquals(HttpMethod.Get, request.method)
        assertEquals("http://backend.test:8080/users/me/diary/today", request.url.toString())
        assertEquals("Bearer ${testSession.token}", request.headers[HttpHeaders.Authorization])
    }

    @Test
    fun `today maps a 204 to no answer`() = runTest {
        val repository = repository { respond("", HttpStatusCode.NoContent) }

        assertEquals(Result.Success(null), repository.today())
    }

    private val sep4 = LocalDate(2026, 9, 4)
    private val oct3 = LocalDate(2026, 10, 3)

    @Test
    fun `entries sends from and until as ISO dates with the bearer token`() = runTest {
        val repository = repository { respond("[]", HttpStatusCode.OK, jsonHeaders) }

        repository.entries(sep4, oct3)

        val request = recorded.single()
        assertEquals(HttpMethod.Get, request.method)
        assertEquals("/users/me/diary", request.url.encodedPath)
        assertEquals("2026-09-04", request.url.parameters["from"])
        assertEquals("2026-10-03", request.url.parameters["until"])
        assertEquals("Bearer ${testSession.token}", request.headers[HttpHeaders.Authorization])
    }

    @Test
    fun `entries maps the list in the backend's order`() = runTest {
        val repository = repository {
            respond(
                """[{"date":"2026-09-04","feeling":"VERY_BAD"},{"date":"2026-09-20","feeling":"GOOD"}]""",
                HttpStatusCode.OK,
                jsonHeaders,
            )
        }

        assertEquals(
            Result.Success(listOf(DiaryEntry(sep4, Feeling.VERY_BAD), DiaryEntry(LocalDate(2026, 9, 20), Feeling.GOOD))),
            repository.entries(sep4, oct3),
        )
    }

    @Test
    fun `entries maps an empty list to no answers`() = runTest {
        val repository = repository { respond("[]", HttpStatusCode.OK, jsonHeaders) }

        assertEquals(Result.Success(emptyList()), repository.entries(sep4, oct3))
    }

    @Test
    fun `a 401 on entries clears the session and fails as SignedOut`() = runTest {
        val repository = repository { respondError(HttpStatusCode.Unauthorized) }

        val failure = repository.entries(sep4, oct3).failure()

        assertIs<SignedOutException>(failure)
        assertEquals(AppError.SignedOut, failure.toSessionAppError())
        assertNull(sessions.current)
    }

    @Test
    fun `entries with an answer the app does not understand is an Unknown failure`() = runTest {
        val repository = repository {
            respond("""[{"date":"2026-09-04","feeling":"MEH"}]""", HttpStatusCode.OK, jsonHeaders)
        }

        assertEquals(AppError.Unknown, repository.entries(sep4, oct3).failure().toSessionAppError())
    }

    @Test
    fun `without a session nothing is sent and every call fails as signed out`() = runTest {
        sessions.current = null
        val repository = repository { entry(HttpStatusCode.Created) }

        assertIs<SignedOutException>(repository.record(Feeling.GOOD).failure())
        assertIs<SignedOutException>(repository.today().failure())
        assertIs<SignedOutException>(repository.entries(sep4, oct3).failure())
        assertEquals(emptyList(), recorded)
    }

    @Test
    fun `a 401 clears the session and fails as SignedOut`() = runTest {
        val repository = repository { respondError(HttpStatusCode.Unauthorized) }

        val failure = repository.record(Feeling.GOOD).failure()

        assertIs<SignedOutException>(failure)
        assertEquals(AppError.SignedOut, failure.toSessionAppError())
        assertNull(sessions.current)
    }

    @Test
    fun `a 401 on today clears the session too`() = runTest {
        val repository = repository { respondError(HttpStatusCode.Unauthorized) }

        assertIs<SignedOutException>(repository.today().failure())
        assertNull(sessions.current)
    }

    @Test
    fun `a 401 for a session already replaced keeps the new one`() = runTest {
        val newer = Session(token = "session-token-2", email = "tim@example.com")
        val repository = repository {
            // Logged in again on another screen while this request was under way.
            sessions.current = newer
            respondError(HttpStatusCode.Unauthorized)
        }

        assertIs<SignedOutException>(repository.today().failure())
        assertEquals(newer, sessions.current)
    }

    @Test
    fun `a transport failure is a Network error and keeps the session`() = runTest {
        val repository = repository { throw IOException("connection refused") }

        assertEquals(AppError.Network, repository.record(Feeling.GOOD).failure().toSessionAppError())
        assertEquals(testSession, sessions.current)
    }

    @Test
    fun `a server error is ServerUnavailable and keeps the session`() = runTest {
        val repository = repository { respondError(HttpStatusCode.BadGateway) }

        assertEquals(AppError.ServerUnavailable, repository.today().failure().toSessionAppError())
        assertEquals(testSession, sessions.current)
    }

    @Test
    fun `an answer the app does not understand is an Unknown failure`() = runTest {
        val repository = repository { entry(HttpStatusCode.OK, feeling = "MEH") }

        assertEquals(AppError.Unknown, repository.today().failure().toSessionAppError())
    }
}
