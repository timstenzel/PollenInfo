package ch.stenzel.tim.polleninfo.core.push

import ch.stenzel.tim.polleninfo.core.language.AppLanguage
import ch.stenzel.tim.polleninfo.core.ui.format.germanDates
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.StringArrayResource
import org.jetbrains.compose.resources.StringResource

/**
 * The iPhone extension words an explicitly chosen language from a snapshot the app took. These tests
 * pin that a snapshot words every payload exactly as the direct lookup does. The fake raw texts are
 * `key(%1$s|%2$s)` with as many placeholders as the text takes, so the snapshot's filled text reads
 * like the direct lookup's marker `key(arg1|arg2)`.
 */
class NotificationWordsSnapshotTest {

    private val placeholders = mapOf(
        "notification_title" to 1,
        "notification_level" to 2,
        "notification_no_current_reading_today" to 2,
        "notification_no_current_reading_yesterday" to 2,
        "notification_no_current_reading_earlier" to 2,
        "notification_unavailable" to 1,
    )

    private val rawString: suspend (StringResource) -> String = { resource ->
        if (resource.key == "date_day_month") {
            germanDates.dayMonthPattern
        } else {
            val count = placeholders[resource.key] ?: 0
            "${resource.key}(${(1..count).joinToString("|") { "%$it\$s" }})"
        }
    }

    private val rawArray: suspend (StringArrayResource) -> List<String> = { resource ->
        when (resource.key) {
            "date_months_full" -> germanDates.monthsFull
            "date_months_short" -> germanDates.monthsShort
            "date_weekdays_full" -> germanDates.weekdaysFull
            else -> germanDates.weekdaysShort
        }
    }

    private val direct = NotificationWords(
        strings = { resource, args -> "${resource.key}(${args.joinToString("|")})" },
        dates = germanDates,
    )

    private val clock = object : Clock {
        override fun now() = Instant.parse("2026-08-03T06:00:00Z")
    }

    private fun payload(vararg extra: Pair<String, String>) =
        mapOf("channel" to "daily_report", "stationAbbr" to "PZH", "stationName" to "Zürich") + extra

    private val payloads = listOf(
        payload("kind" to "report", "levels" to "GRASSES:HIGH,BIRCH:MODERATE,ALDER:NONE"),
        payload("kind" to "report", "levels" to "HAZEL:LOW,ASH:VERY_HIGH,BEECH:LOW,OAK:LOW"),
        payload("kind" to "alert", "channel" to "threshold_alert", "levels" to "ASH:VERY_HIGH"),
        payload("kind" to "no_pollen"),
        payload("kind" to "not_reported"),
        payload("kind" to "no_current_reading", "measuredAt" to "2026-08-03T03:00:00Z"),
        payload("kind" to "no_current_reading", "measuredAt" to "2026-08-02T21:59:00Z"),
        payload("kind" to "no_current_reading", "measuredAt" to "2026-07-29T07:00:00Z"),
        payload("kind" to "unavailable"),
        payload("kind" to "forecast"),
        mapOf("kind" to "no_pollen"),
    )

    private suspend fun snapshot() = takeNotificationWordsSnapshot("de", rawString, rawArray)

    @Test
    fun `a snapshot words every payload exactly like the direct lookup`() = runTest {
        val fromSnapshot = snapshot().words()

        payloads.forEach { data ->
            assertEquals(
                wordAlarmNotification(data, AppLanguage.DE, clock) { direct },
                wordAlarmNotification(data, AppLanguage.DE, clock) { fromSnapshot },
                "payload $data",
            )
        }
    }

    @Test
    fun `an earlier reading is dated with the snapshot's month names`() = runTest {
        val data = payload("kind" to "no_current_reading", "measuredAt" to "2026-07-29T07:00:00Z")

        val text = wordAlarmNotification(data, AppLanguage.DE, clock) { snapshot().words() }

        assertEquals("notification_no_current_reading_earlier(Zürich|29. Juli)", text.body)
    }

    @Test
    fun `a snapshot survives being stored as JSON`() = runTest {
        val taken = snapshot()

        val restored = Json.decodeFromString<NotificationWordsSnapshot>(Json.encodeToString(taken))

        assertEquals(taken, restored)
        assertEquals("de", restored.language)
    }

    @Test
    fun `a snapshot holds the notification texts and nothing else`() = runTest {
        val taken = snapshot()
        val prefixes = listOf("notification_", "species_", "severity_", "date_")

        assertTrue(taken.strings.keys.all { key -> prefixes.any(key::startsWith) }, "unexpected ${taken.strings.keys}")
        assertTrue("notification_title" in taken.strings)
        assertTrue("species_grasses" in taken.strings)
        assertTrue("severity_very_high" in taken.strings)
        assertTrue("date_day_month" in taken.strings)
        assertEquals(setOf("date_months_full", "date_months_short", "date_weekdays_full", "date_weekdays_short"), taken.arrays.keys)
    }

    @Test
    fun `a snapshot lacking a text fails instead of wording with a gap`() = runTest {
        val taken = snapshot()
        val older = taken.copy(strings = taken.strings - "species_birch")

        assertFailsWith<NoSuchElementException> {
            wordAlarmNotification(payload("kind" to "report", "levels" to "BIRCH:HIGH"), AppLanguage.DE, clock) { older.words() }
        }
    }

    @Test
    fun `placeholders are filled by position`() = runTest {
        val custom = NotificationWordsSnapshot(
            language = "fr",
            strings = snapshot().strings + ("notification_level" to "%2\$s pour %1\$s"),
            arrays = snapshot().arrays,
        )

        val text = wordAlarmNotification(payload("kind" to "report", "levels" to "BIRCH:HIGH"), AppLanguage.FR, clock) { custom.words() }

        assertEquals("severity_high() pour species_birch()", text.body)
    }
}
