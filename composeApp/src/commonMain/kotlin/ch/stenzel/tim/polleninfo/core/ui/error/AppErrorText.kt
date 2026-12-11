package ch.stenzel.tim.polleninfo.core.ui.error

import androidx.compose.runtime.Composable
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
import ch.stenzel.tim.polleninfo.resources.error_invalid_alarm
import ch.stenzel.tim.polleninfo.resources.error_invalid_credentials
import ch.stenzel.tim.polleninfo.resources.error_invalid_reset_code
import ch.stenzel.tim.polleninfo.resources.error_network
import ch.stenzel.tim.polleninfo.resources.error_no_readings
import ch.stenzel.tim.polleninfo.resources.error_no_station_selected
import ch.stenzel.tim.polleninfo.resources.error_no_stations
import ch.stenzel.tim.polleninfo.resources.error_not_found
import ch.stenzel.tim.polleninfo.resources.error_server_unavailable
import ch.stenzel.tim.polleninfo.resources.error_signed_out
import ch.stenzel.tim.polleninfo.resources.error_too_many_attempts
import ch.stenzel.tim.polleninfo.resources.error_unknown
import ch.stenzel.tim.polleninfo.resources.error_wrong_password
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** What the user was doing when the error happened; it picks the wording around the reason. */
enum class ErrorContext {
    LOAD,
    SAVE_ALARM,
    DELETE_ALARM,
    PAUSE_ALARM,
    RESUME_ALARM,
    REGISTER,
    LOGIN,
    SAVE_FEELING,
    DELETE_ACCOUNT,
    SEND_RESET_CODE,
    RESET_PASSWORD,
}

/** The contexts that act on one alarm, where the only thing that can be missing is that alarm. */
private val ALARM_CONTEXTS =
    setOf(ErrorContext.SAVE_ALARM, ErrorContext.DELETE_ALARM, ErrorContext.PAUSE_ALARM, ErrorContext.RESUME_ALARM)

/**
 * The sentences an error is shown as: [action] says what failed ("Couldn't save the alarm.") and is
 * `null` while loading, where the screen's own heading already says so; [reason] says why.
 */
data class ErrorText(val action: StringResource?, val reason: StringResource)

/** Pure, so the choice of wording is tested without composing anything. */
fun AppError.text(context: ErrorContext): ErrorText {
    val reason = when (this) {
        AppError.Network -> Res.string.error_network
        AppError.ServerUnavailable -> Res.string.error_server_unavailable
        // The only thing an alarm action can fail to find is the alarm itself.
        AppError.NotFound ->
            if (context in ALARM_CONTEXTS) Res.string.error_alarm_not_found else Res.string.error_not_found
        AppError.NoStationSelected -> Res.string.error_no_station_selected
        AppError.NoReadings -> Res.string.error_no_readings
        AppError.NoStations -> Res.string.error_no_stations
        AppError.AlarmLimitReached -> Res.string.error_alarm_limit_reached
        AppError.InvalidAlarm -> Res.string.error_invalid_alarm
        AppError.EmailTaken -> Res.string.error_email_taken
        // Deleting asks for the password alone; the email is not in question there.
        AppError.InvalidCredentials ->
            if (context == ErrorContext.DELETE_ACCOUNT) Res.string.error_wrong_password else Res.string.error_invalid_credentials
        AppError.SignedOut -> Res.string.error_signed_out
        AppError.TooManyAttempts -> Res.string.error_too_many_attempts
        AppError.InvalidResetCode -> Res.string.error_invalid_reset_code
        AppError.Unknown -> Res.string.error_unknown
    }
    val action = when (context) {
        ErrorContext.LOAD -> null
        ErrorContext.SAVE_ALARM -> Res.string.error_action_save_alarm
        ErrorContext.DELETE_ALARM -> Res.string.error_action_delete_alarm
        ErrorContext.PAUSE_ALARM -> Res.string.error_action_pause_alarm
        ErrorContext.RESUME_ALARM -> Res.string.error_action_resume_alarm
        ErrorContext.REGISTER -> Res.string.error_action_register
        ErrorContext.LOGIN -> Res.string.error_action_login
        ErrorContext.SAVE_FEELING -> Res.string.error_action_save_feeling
        ErrorContext.DELETE_ACCOUNT -> Res.string.error_action_delete_account
        ErrorContext.SEND_RESET_CODE -> Res.string.error_action_send_reset_code
        ErrorContext.RESET_PASSWORD -> Res.string.error_action_reset_password
    }
    return ErrorText(action, reason)
}

/** The error as one or two sentences in the app's language — never exception text. */
@Composable
fun AppError.message(context: ErrorContext = ErrorContext.LOAD): String {
    val text = text(context)
    val reason = stringResource(text.reason)
    return text.action?.let { "${stringResource(it)} $reason" } ?: reason
}

/** [message] for code outside composition, such as a snackbar shown from an event. */
suspend fun AppError.loadMessage(context: ErrorContext = ErrorContext.LOAD): String {
    val text = text(context)
    val reason = getString(text.reason)
    return text.action?.let { "${getString(it)} $reason" } ?: reason
}
