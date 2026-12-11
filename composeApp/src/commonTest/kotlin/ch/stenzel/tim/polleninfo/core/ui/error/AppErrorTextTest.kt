package ch.stenzel.tim.polleninfo.core.ui.error

import ch.stenzel.tim.polleninfo.core.result.AppError
import ch.stenzel.tim.polleninfo.resources.Res
import ch.stenzel.tim.polleninfo.resources.error_action_delete_account
import ch.stenzel.tim.polleninfo.resources.error_action_delete_alarm
import ch.stenzel.tim.polleninfo.resources.error_action_login
import ch.stenzel.tim.polleninfo.resources.error_action_pause_alarm
import ch.stenzel.tim.polleninfo.resources.error_action_register
import ch.stenzel.tim.polleninfo.resources.error_action_reset_password
import ch.stenzel.tim.polleninfo.resources.error_action_resume_alarm
import ch.stenzel.tim.polleninfo.resources.error_action_save_alarm
import ch.stenzel.tim.polleninfo.resources.error_action_save_feeling
import ch.stenzel.tim.polleninfo.resources.error_action_send_reset_code
import ch.stenzel.tim.polleninfo.resources.error_alarm_limit_reached
import ch.stenzel.tim.polleninfo.resources.error_alarm_not_found
import ch.stenzel.tim.polleninfo.resources.error_email_taken
import ch.stenzel.tim.polleninfo.resources.error_invalid_credentials
import ch.stenzel.tim.polleninfo.resources.error_invalid_reset_code
import ch.stenzel.tim.polleninfo.resources.error_network
import ch.stenzel.tim.polleninfo.resources.error_not_found
import ch.stenzel.tim.polleninfo.resources.error_server_unavailable
import ch.stenzel.tim.polleninfo.resources.error_signed_out
import ch.stenzel.tim.polleninfo.resources.error_too_many_attempts
import ch.stenzel.tim.polleninfo.resources.error_unknown
import ch.stenzel.tim.polleninfo.resources.error_wrong_password
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AppErrorTextTest {

    private val allErrors = listOf(
        AppError.Network,
        AppError.ServerUnavailable,
        AppError.NotFound,
        AppError.NoStationSelected,
        AppError.NoReadings,
        AppError.NoStations,
        AppError.AlarmLimitReached,
        AppError.InvalidAlarm,
        AppError.EmailTaken,
        AppError.InvalidCredentials,
        AppError.SignedOut,
        AppError.TooManyAttempts,
        AppError.InvalidResetCode,
        AppError.Unknown,
    )

    @Test
    fun `every kind has its own reason while loading`() {
        val reasons = allErrors.map { it.text(ErrorContext.LOAD).reason }

        assertEquals(allErrors.size, reasons.toSet().size)
    }

    @Test
    fun `loading has no action sentence`() {
        allErrors.forEach { assertNull(it.text(ErrorContext.LOAD).action, "$it") }
    }

    @Test
    fun `no connection and a server problem read differently`() {
        assertEquals(Res.string.error_network, AppError.Network.text(ErrorContext.LOAD).reason)
        assertEquals(Res.string.error_server_unavailable, AppError.ServerUnavailable.text(ErrorContext.LOAD).reason)
    }

    @Test
    fun `each alarm action names what failed before the reason`() {
        assertEquals(
            ErrorText(Res.string.error_action_save_alarm, Res.string.error_alarm_limit_reached),
            AppError.AlarmLimitReached.text(ErrorContext.SAVE_ALARM),
        )
        assertEquals(
            ErrorText(Res.string.error_action_delete_alarm, Res.string.error_network),
            AppError.Network.text(ErrorContext.DELETE_ALARM),
        )
        assertEquals(
            ErrorText(Res.string.error_action_pause_alarm, Res.string.error_unknown),
            AppError.Unknown.text(ErrorContext.PAUSE_ALARM),
        )
        assertEquals(
            ErrorText(Res.string.error_action_resume_alarm, Res.string.error_server_unavailable),
            AppError.ServerUnavailable.text(ErrorContext.RESUME_ALARM),
        )
    }

    @Test
    fun `NotFound is the alarm itself outside loading`() {
        assertEquals(Res.string.error_not_found, AppError.NotFound.text(ErrorContext.LOAD).reason)
        assertEquals(Res.string.error_alarm_not_found, AppError.NotFound.text(ErrorContext.SAVE_ALARM).reason)
        assertEquals(Res.string.error_alarm_not_found, AppError.NotFound.text(ErrorContext.DELETE_ALARM).reason)
    }

    @Test
    fun `a failed registration says the account could not be created before the reason`() {
        assertEquals(
            ErrorText(Res.string.error_action_register, Res.string.error_email_taken),
            AppError.EmailTaken.text(ErrorContext.REGISTER),
        )
        assertEquals(
            ErrorText(Res.string.error_action_register, Res.string.error_network),
            AppError.Network.text(ErrorContext.REGISTER),
        )
    }

    @Test
    fun `NotFound during registration is not about an alarm`() {
        assertEquals(Res.string.error_not_found, AppError.NotFound.text(ErrorContext.REGISTER).reason)
    }

    @Test
    fun `a failed login says so before the reason`() {
        assertEquals(
            ErrorText(Res.string.error_action_login, Res.string.error_invalid_credentials),
            AppError.InvalidCredentials.text(ErrorContext.LOGIN),
        )
        assertEquals(
            ErrorText(Res.string.error_action_login, Res.string.error_network),
            AppError.Network.text(ErrorContext.LOGIN),
        )
        assertEquals(Res.string.error_not_found, AppError.NotFound.text(ErrorContext.LOGIN).reason)
    }

    @Test
    fun `a rate-limited login or registration says to try again later after its action`() {
        assertEquals(
            ErrorText(Res.string.error_action_login, Res.string.error_too_many_attempts),
            AppError.TooManyAttempts.text(ErrorContext.LOGIN),
        )
        assertEquals(
            ErrorText(Res.string.error_action_register, Res.string.error_too_many_attempts),
            AppError.TooManyAttempts.text(ErrorContext.REGISTER),
        )
    }

    @Test
    fun `an ended session asks to log in again`() {
        assertEquals(ErrorText(null, Res.string.error_signed_out), AppError.SignedOut.text(ErrorContext.LOAD))
    }

    @Test
    fun `a feeling that could not be saved says so before the reason`() {
        assertEquals(
            ErrorText(Res.string.error_action_save_feeling, Res.string.error_network),
            AppError.Network.text(ErrorContext.SAVE_FEELING),
        )
        assertEquals(
            ErrorText(Res.string.error_action_save_feeling, Res.string.error_server_unavailable),
            AppError.ServerUnavailable.text(ErrorContext.SAVE_FEELING),
        )
        // Not about an alarm: nothing on Home's prompt is one.
        assertEquals(Res.string.error_not_found, AppError.NotFound.text(ErrorContext.SAVE_FEELING).reason)
    }

    @Test
    fun `a failed account deletion says so before the reason`() {
        assertEquals(
            ErrorText(Res.string.error_action_delete_account, Res.string.error_network),
            AppError.Network.text(ErrorContext.DELETE_ACCOUNT),
        )
        assertEquals(
            ErrorText(Res.string.error_action_delete_account, Res.string.error_server_unavailable),
            AppError.ServerUnavailable.text(ErrorContext.DELETE_ACCOUNT),
        )
        assertEquals(Res.string.error_not_found, AppError.NotFound.text(ErrorContext.DELETE_ACCOUNT).reason)
    }

    @Test
    fun `a wrong password on deletion names the password alone`() {
        assertEquals(
            ErrorText(Res.string.error_action_delete_account, Res.string.error_wrong_password),
            AppError.InvalidCredentials.text(ErrorContext.DELETE_ACCOUNT),
        )
        // Logging in still names both, since the backend never says which was wrong.
        assertEquals(Res.string.error_invalid_credentials, AppError.InvalidCredentials.text(ErrorContext.LOGIN).reason)
    }

    @Test
    fun `a failed reset code request says so before the reason`() {
        assertEquals(
            ErrorText(Res.string.error_action_send_reset_code, Res.string.error_network),
            AppError.Network.text(ErrorContext.SEND_RESET_CODE),
        )
        assertEquals(
            ErrorText(Res.string.error_action_send_reset_code, Res.string.error_too_many_attempts),
            AppError.TooManyAttempts.text(ErrorContext.SEND_RESET_CODE),
        )
    }

    @Test
    fun `a failed reset says so before the reason and a wrong code has its own reason`() {
        assertEquals(
            ErrorText(Res.string.error_action_reset_password, Res.string.error_invalid_reset_code),
            AppError.InvalidResetCode.text(ErrorContext.RESET_PASSWORD),
        )
        assertEquals(
            ErrorText(Res.string.error_action_reset_password, Res.string.error_network),
            AppError.Network.text(ErrorContext.RESET_PASSWORD),
        )
    }
}
