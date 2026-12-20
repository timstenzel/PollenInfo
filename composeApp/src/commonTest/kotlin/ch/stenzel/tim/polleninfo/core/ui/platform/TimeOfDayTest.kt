package ch.stenzel.tim.polleninfo.core.ui.platform

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalTime

class TimeOfDayTest {

    @Test
    fun `midnight is the start of the day`() {
        assertEquals(0.0, LocalTime(0, 0).toPickerSeconds())
        assertEquals(LocalTime(0, 0), timeOfDayFromPickerSeconds(0.0))
    }

    @Test
    fun `the last minute of the day is 23 59`() {
        assertEquals(86_340.0, LocalTime(23, 59).toPickerSeconds())
        assertEquals(LocalTime(23, 59), timeOfDayFromPickerSeconds(86_340.0))
        assertEquals(LocalTime(23, 59), timeOfDayFromPickerSeconds(86_399.0))
    }

    @Test
    fun `the day wraps to 00 00 at its end`() {
        assertEquals(LocalTime(0, 0), timeOfDayFromPickerSeconds(86_400.0))
        assertEquals(LocalTime(0, 1), timeOfDayFromPickerSeconds(86_460.0))
    }

    @Test
    fun `a minute before 1970 is 23 59`() {
        assertEquals(LocalTime(23, 59), timeOfDayFromPickerSeconds(-60.0))
        assertEquals(LocalTime(23, 59), timeOfDayFromPickerSeconds(-1.0))
    }

    @Test
    fun `only the time of day counts on a later date`() {
        val dayCount = 20_000
        assertEquals(LocalTime(7, 30), timeOfDayFromPickerSeconds(dayCount * 86_400.0 + 27_000.0))
    }

    @Test
    fun `seconds within a minute are dropped`() {
        assertEquals(LocalTime(8, 0), timeOfDayFromPickerSeconds(28_859.0))
        assertEquals(LocalTime(8, 1), timeOfDayFromPickerSeconds(28_860.0))
    }

    @Test
    fun `every minute of the day survives the round trip`() {
        for (minuteOfDay in 0 until 24 * 60) {
            val time = LocalTime(minuteOfDay / 60, minuteOfDay % 60)
            assertEquals(time, timeOfDayFromPickerSeconds(time.toPickerSeconds()))
        }
    }
}
