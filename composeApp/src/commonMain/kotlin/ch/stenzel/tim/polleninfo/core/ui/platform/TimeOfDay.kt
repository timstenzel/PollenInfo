package ch.stenzel.tim.polleninfo.core.ui.platform

import kotlin.math.floor
import kotlinx.datetime.LocalTime

/**
 * A time of day as seconds after midnight of 1 January 1970 UTC — how the iOS time picker, set to
 * UTC, holds it — so no time zone shifts it.
 */
internal fun LocalTime.toPickerSeconds(): Double = (hour * SECONDS_PER_HOUR + minute * SECONDS_PER_MINUTE).toDouble()

/**
 * The time of day, to the minute, of an instant given as seconds since 1970 UTC. Only the time of day
 * counts: the picker may carry any date, also one before 1970.
 */
internal fun timeOfDayFromPickerSeconds(seconds: Double): LocalTime {
    // mod, unlike %, is never negative: a minute before 1970 is still 23:59.
    val minuteOfDay = floor(seconds / SECONDS_PER_MINUTE).toLong().mod(MINUTES_PER_DAY.toLong()).toInt()
    return LocalTime(minuteOfDay / MINUTES_PER_HOUR, minuteOfDay % MINUTES_PER_HOUR)
}

private const val SECONDS_PER_MINUTE = 60
private const val MINUTES_PER_HOUR = 60
private const val SECONDS_PER_HOUR = SECONDS_PER_MINUTE * MINUTES_PER_HOUR
private const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR
