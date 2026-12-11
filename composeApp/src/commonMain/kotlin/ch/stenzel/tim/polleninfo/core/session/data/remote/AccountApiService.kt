package ch.stenzel.tim.polleninfo.core.session.data.remote

import ch.stenzel.tim.polleninfo.core.network.checkSuccess
import ch.stenzel.tim.polleninfo.core.session.data.remote.dto.AccountErrorDto
import ch.stenzel.tim.polleninfo.core.session.data.remote.dto.DeleteAccountRequestDto
import ch.stenzel.tim.polleninfo.core.session.data.remote.dto.LoginRequestDto
import ch.stenzel.tim.polleninfo.core.session.data.remote.dto.PasswordResetConfirmRequestDto
import ch.stenzel.tim.polleninfo.core.session.data.remote.dto.PasswordResetRequestDto
import ch.stenzel.tim.polleninfo.core.session.data.remote.dto.RegisterRequestDto
import ch.stenzel.tim.polleninfo.core.session.data.remote.dto.SessionResponseDto
import ch.stenzel.tim.polleninfo.core.session.domain.model.EmailTakenException
import ch.stenzel.tim.polleninfo.core.session.domain.model.InvalidCredentialsException
import ch.stenzel.tim.polleninfo.core.session.domain.model.InvalidResetCodeException
import ch.stenzel.tim.polleninfo.core.session.domain.model.SignedOutException
import ch.stenzel.tim.polleninfo.core.session.domain.model.TooManyAttemptsException
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.delete
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlin.coroutines.cancellation.CancellationException

/**
 * The backend's account endpoints. [baseUrl] is injected, as on every API service, so a test can
 * point it at its `MockEngine`. The email and password travel only in the body.
 *
 * Account statuses are mapped here before [checkSuccess]: a `409` on registration is
 * [EmailTakenException], a `401` on login and a `403` on deleting the account (a wrong password)
 * [InvalidCredentialsException], a `401` on a call made with a session token [SignedOutException],
 * a `400` "Invalid or expired code" on confirming a reset [InvalidResetCodeException], and a `429` —
 * the backend's rate limit — on registration, login, deletion or either reset call
 * [TooManyAttemptsException]. The token travels only in the `Authorization` header.
 */
class AccountApiService(
    private val client: HttpClient,
    private val baseUrl: String,
) {

    suspend fun register(email: String, password: String): SessionResponseDto {
        val response = client.post("$baseUrl/users") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequestDto(email = email, password = password, consent = true))
        }
        when (response.status) {
            HttpStatusCode.Conflict -> throw EmailTakenException()
            HttpStatusCode.TooManyRequests -> throw TooManyAttemptsException()
        }
        return response.checkSuccess().body()
    }

    suspend fun login(email: String, password: String): SessionResponseDto {
        val response = client.post("$baseUrl/users/session") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequestDto(email = email, password = password))
        }
        when (response.status) {
            HttpStatusCode.Unauthorized -> throw InvalidCredentialsException()
            HttpStatusCode.TooManyRequests -> throw TooManyAttemptsException()
        }
        return response.checkSuccess().body()
    }

    /**
     * Asks for a password-reset code for [email], written in [language]. The backend answers `202`
     * whether or not the address has an account, so success says nothing about one.
     */
    suspend fun requestPasswordReset(email: String, language: String) {
        val response = client.post("$baseUrl/users/password-reset") {
            contentType(ContentType.Application.Json)
            setBody(PasswordResetRequestDto(email = email, language = language))
        }
        if (response.status == HttpStatusCode.TooManyRequests) throw TooManyAttemptsException()
        response.checkSuccess()
    }

    /**
     * Sets [newPassword] with the emailed [code] for [email]'s account; the backend ends every
     * session of the account and answers with a new one, as a login does.
     */
    suspend fun resetPassword(email: String, code: String, newPassword: String): SessionResponseDto {
        val response = client.post("$baseUrl/users/password-reset/confirm") {
            contentType(ContentType.Application.Json)
            setBody(PasswordResetConfirmRequestDto(email = email, code = code, newPassword = newPassword))
        }
        when (response.status) {
            HttpStatusCode.TooManyRequests -> throw TooManyAttemptsException()
            // A refused password is a 400 too; the form never sends one, so it stays a generic failure.
            HttpStatusCode.BadRequest -> if (response.errorText() == INVALID_RESET_CODE) throw InvalidResetCodeException()
        }
        return response.checkSuccess().body()
    }

    private suspend fun HttpResponse.errorText(): String? = try {
        body<AccountErrorDto>().error
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    /** Ends the session [token] belongs to on the backend — this phone's only. */
    suspend fun logout(token: String) {
        val response = client.delete("$baseUrl/users/me/session") { bearerAuth(token) }
        if (response.status == HttpStatusCode.Unauthorized) throw SignedOutException()
        response.checkSuccess()
    }

    /**
     * Deletes the account [token] belongs to, with every session and diary answer, once [password]
     * confirms it. A wrong password is `403`, not `401`, so the session stays valid.
     */
    suspend fun deleteAccount(token: String, password: String) {
        val response = client.delete("$baseUrl/users/me") {
            bearerAuth(token)
            contentType(ContentType.Application.Json)
            setBody(DeleteAccountRequestDto(password = password))
        }
        when (response.status) {
            HttpStatusCode.Forbidden -> throw InvalidCredentialsException()
            HttpStatusCode.Unauthorized -> throw SignedOutException()
            HttpStatusCode.TooManyRequests -> throw TooManyAttemptsException()
        }
        response.checkSuccess()
    }
}

/** The backend's `{error}` for a reset code that does not work, whatever is wrong with it. */
private const val INVALID_RESET_CODE = "Invalid or expired code"
