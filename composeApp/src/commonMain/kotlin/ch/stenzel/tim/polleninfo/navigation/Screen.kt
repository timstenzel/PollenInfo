package ch.stenzel.tim.polleninfo.navigation

import androidx.navigation.NavType
import ch.stenzel.tim.polleninfo.feature.account.domain.model.AccountMode
import kotlin.reflect.KType
import kotlin.reflect.typeOf
import kotlinx.serialization.Serializable

sealed interface Screen {
    /** Destination of the reference feature in `feature/example`. */
    @Serializable
    data object Example : Screen

    /** One-time station setup, shown on first launch. */
    @Serializable
    data object Onboarding : Screen

    /** The dashboard: readings for the station chosen during setup. The first bottom-bar tab. */
    @Serializable
    data object Home : Screen

    /** Every station's current reading side by side. The second bottom-bar tab. */
    @Serializable
    data object AllStations : Screen

    /** The user's pollen alarms, behind the notification permission. The fourth bottom-bar tab. */
    @Serializable
    data object Alarms : Screen

    /**
     * Creates an alarm, or edits the one with [alarmId]. Not a tab, so the bottom bar is hidden on
     * it.
     */
    @Serializable
    data class AlarmEditor(val alarmId: String? = null) : Screen

    /** The user's feelings against a station's daily pollen levels. The third bottom-bar tab. */
    @Serializable
    data object Diary : Screen

    /** Default station, Impressum, data source and app version. The fifth bottom-bar tab. */
    @Serializable
    data object Settings : Screen

    /**
     * Changes the default station, opened from Settings. Not a tab, so the bottom bar is hidden on
     * it.
     */
    @Serializable
    data object ChangeStation : Screen

    /**
     * Deletes the account after asking for the password, opened from Settings. Not a tab, so the
     * bottom bar is hidden on it.
     */
    @Serializable
    data object DeleteAccount : Screen

    /**
     * Logging in or creating an account, opening in [mode]; reached from the Diary's gate. Not a
     * tab, so the bottom bar is hidden on it.
     */
    @Serializable
    data class Account(val mode: AccountMode = AccountMode.LOGIN) : Screen {
        companion object {
            /** Registers [mode]'s [AccountModeNavType]; pass it to `composable<Account>`. */
            val typeMap: Map<KType, NavType<*>> = mapOf(typeOf<AccountMode>() to AccountModeNavType)
        }
    }

    /**
     * Resetting a forgotten password, opened from the log-in form with the [email] typed there. Not
     * a tab, so the bottom bar is hidden on it.
     */
    @Serializable
    data class ResetPassword(val email: String? = null) : Screen {
        /** Kept out of logs and crash reports: the address is not printed. */
        override fun toString(): String = "ResetPassword"
    }
}
