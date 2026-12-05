package ch.stenzel.tim.polleninfo.core.push

import ch.stenzel.tim.polleninfo.core.language.AppLanguage
import ch.stenzel.tim.polleninfo.core.ui.format.englishDates
import ch.stenzel.tim.polleninfo.core.ui.format.frenchDates
import ch.stenzel.tim.polleninfo.core.ui.format.germanDates
import ch.stenzel.tim.polleninfo.core.ui.format.italianDates
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

/**
 * The payload-to-text path the iPhone's notification extension takes, with the language passed in.
 * The fake loader writes each string as `<language>:key(arg1|arg2)` (`system` for "System default"),
 * so a test sees which language reached the lookup without asserting on translated sentences; the
 * date words are the real fixtures of that language.
 */
class AlarmNotificationWordingTest {

    private val requested = mutableListOf<AppLanguage>()

    private val words = NotificationWordsLoader { language ->
        requested += language
        val marker = language.tag ?: "system"
        val dates = when (language) {
            AppLanguage.SYSTEM, AppLanguage.EN -> englishDates
            AppLanguage.DE -> germanDates
            AppLanguage.FR -> frenchDates
            AppLanguage.IT -> italianDates
        }
        NotificationWords(
            strings = { resource, args -> "$marker:${resource.key}(${args.joinToString("|")})" },
            dates = dates,
        )
    }

    /** Monday 3 August 2026, 08:00 in Zürich (summer time, UTC+2). */
    private val mondayMorning = object : Clock {
        override fun now() = Instant.parse("2026-08-03T06:00:00Z")
    }

    private fun payload(vararg extra: Pair<String, String>) = mapOf(
        "channel" to "daily_report",
        "stationAbbr" to "PZH",
        "stationName" to "Zürich",
        "alarmId" to "alarm-1",
    ) + extra

    private val levelsPayload = payload("kind" to "report", "levels" to "GRASSES:HIGH,BIRCH:MODERATE")

    private suspend fun word(data: Map<String, String>, language: AppLanguage = AppLanguage.EN) =
        wordAlarmNotification(data, language, mondayMorning, words)

    @Test
    fun `a levels payload in English names the station and each type with its level`() = runTest {
        val text = word(levelsPayload)

        assertEquals("en:notification_title(Zürich)", text.title)
        assertEquals(
            "en:notification_level(en:species_grasses()|en:severity_high()) · " +
                "en:notification_level(en:species_birch()|en:severity_moderate())",
            text.body,
        )
    }

    @Test
    fun `each app language and the system default reach the lookup`() = runTest {
        AppLanguage.entries.forEach { language ->
            val marker = language.tag ?: "system"

            val text = word(levelsPayload, language)

            assertEquals("$marker:notification_title(Zürich)", text.title)
            assertEquals(
                "$marker:notification_level($marker:species_grasses()|$marker:severity_high()) · " +
                    "$marker:notification_level($marker:species_birch()|$marker:severity_moderate())",
                text.body,
            )
        }
        assertEquals<List<AppLanguage>>(AppLanguage.entries, requested)
    }

    @Test
    fun `a French payload is worded in French`() = runTest {
        val text = word(levelsPayload, AppLanguage.FR)

        assertEquals("fr:notification_title(Zürich)", text.title)
        assertEquals(
            "fr:notification_level(fr:species_grasses()|fr:severity_high()) · " +
                "fr:notification_level(fr:species_birch()|fr:severity_moderate())",
            text.body,
        )
    }

    @Test
    fun `an alert is worded like a report`() = runTest {
        val text = word(payload("kind" to "alert", "channel" to "threshold_alert", "levels" to "ASH:VERY_HIGH"))

        assertEquals("en:notification_title(Zürich)", text.title)
        assertEquals("en:notification_level(en:species_ash()|en:severity_very_high())", text.body)
    }

    @Test
    fun `the fixed kinds use their own texts`() = runTest {
        assertEquals("en:notification_no_pollen()", word(payload("kind" to "no_pollen")).body)
        assertEquals("en:notification_not_reported()", word(payload("kind" to "not_reported")).body)
        assertEquals("en:notification_unavailable(Zürich)", word(payload("kind" to "unavailable")).body)
    }

    @Test
    fun `an old reading from today is named by its Swiss time`() = runTest {
        val text = word(payload("kind" to "no_current_reading", "measuredAt" to "2026-08-03T03:00:00Z"))

        assertEquals("en:notification_no_current_reading_today(Zürich|05:00)", text.body)
    }

    @Test
    fun `an old reading from just before Swiss midnight is yesterday`() = runTest {
        val text = word(payload("kind" to "no_current_reading", "measuredAt" to "2026-08-02T21:59:00Z"))

        assertEquals("en:notification_no_current_reading_yesterday(Zürich|23:59)", text.body)
    }

    @Test
    fun `an earlier reading is named by its date in the chosen language`() = runTest {
        val data = payload("kind" to "no_current_reading", "measuredAt" to "2026-07-29T07:00:00Z")

        assertEquals("en:notification_no_current_reading_earlier(Zürich|29 July)", word(data).body)
        assertEquals("de:notification_no_current_reading_earlier(Zürich|29. Juli)", word(data, AppLanguage.DE).body)
        assertEquals("fr:notification_no_current_reading_earlier(Zürich|29 juillet)", word(data, AppLanguage.FR).body)
        assertEquals("it:notification_no_current_reading_earlier(Zürich|29 luglio)", word(data, AppLanguage.IT).body)
    }

    @Test
    fun `an unknown kind is the generic text`() = runTest {
        val text = word(payload("kind" to "forecast"))

        assertEquals("en:notification_title(Zürich)", text.title)
        assertEquals("en:notification_generic()", text.body)
    }

    @Test
    fun `an unknown pollen type makes the whole message generic`() = runTest {
        val text = word(payload("kind" to "report", "levels" to "GRASSES:HIGH,RAGWEED:LOW"))

        assertEquals("en:notification_generic()", text.body)
    }

    @Test
    fun `an unknown level makes the whole message generic`() = runTest {
        val text = word(payload("kind" to "report", "levels" to "GRASSES:EXTREME"))

        assertEquals("en:notification_generic()", text.body)
    }

    @Test
    fun `a missing station name falls back to the abbreviation`() = runTest {
        val text = word(levelsPayload - "stationName")

        assertEquals("en:notification_title(PZH)", text.title)
    }

    @Test
    fun `without any station the title is the station-less one`() = runTest {
        val text = word(mapOf("kind" to "no_pollen"))

        assertEquals("en:notification_title_no_station()", text.title)
    }
}
