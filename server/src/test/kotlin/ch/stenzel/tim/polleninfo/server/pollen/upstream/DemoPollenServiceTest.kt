package ch.stenzel.tim.polleninfo.server.pollen.upstream

import ch.stenzel.tim.polleninfo.server.pollen.domain.PollenSeverity
import ch.stenzel.tim.polleninfo.server.pollen.domain.PollenSpecies
import ch.stenzel.tim.polleninfo.server.pollen.domain.PollenStation
import ch.stenzel.tim.polleninfo.server.pollen.domain.PollenThresholds
import ch.stenzel.tim.polleninfo.server.pollen.domain.SWISS_ZONE
import ch.stenzel.tim.polleninfo.server.pollen.measurement.MutableClock
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class DemoPollenServiceTest {

    private val thresholds = PollenThresholds()

    /** A December morning, when every real station reads None: 09:20 in Zürich. */
    private val clock = MutableClock(Instant.parse("2026-12-13T08:20:00Z"))
    private val demo = DemoPollenService(clock, thresholds)

    @Test
    fun `the hourly file parses with the real parser and ends at the current hour of today`() = runTest {
        PollenStation.entries.forEach { station ->
            val reading = PollenCsvParser.parseHourly(demo.hourlyNow(station))!!

            assertEquals(Instant.parse("2026-12-13T08:00:00Z"), reading.measuredAt, station.abbr)
            assertEquals(LocalDate.of(2026, 12, 13), reading.measuredAt.atZone(SWISS_ZONE).toLocalDate())
            assertTrue(reading.concentrations.values.all { it != null }, "${station.abbr} reports every taxon")
        }
    }

    @Test
    fun `the hourly file moves to the next hour exactly on the hour`() = runTest {
        clock.now = Instant.parse("2026-12-13T09:59:59Z")
        assertEquals(Instant.parse("2026-12-13T09:00:00Z"), PollenCsvParser.parseHourly(demo.hourlyNow(PollenStation.BERN))!!.measuredAt)

        clock.advanceBy(Duration.ofSeconds(1))
        assertEquals(Instant.parse("2026-12-13T10:00:00Z"), PollenCsvParser.parseHourly(demo.hourlyNow(PollenStation.BERN))!!.measuredAt)
    }

    @Test
    fun `the hourly file starts at the Swiss midnight and holds only today`() = runTest {
        // 00:30 in Zürich, still the evening before in UTC.
        clock.now = Instant.parse("2026-12-12T23:30:00Z")
        val rows = lines(demo.hourlyNow(PollenStation.ZUERICH)).drop(1)

        // The Swiss midnight is 23:00 UTC, so the one row so far is stamped with the day before.
        assertEquals(listOf("12.12.2026 23:00"), rows.map { it.split(';')[1] })

        // 23:30 in Zürich: every hour of the Swiss day, 23:00 UTC of the day before through 22:00.
        clock.now = Instant.parse("2026-12-13T22:30:00Z")
        val fullDay = lines(demo.hourlyNow(PollenStation.ZUERICH)).drop(1)
        assertEquals(24, fullDay.size)
        assertEquals("12.12.2026 23:00", fullDay.first().split(';')[1])
        assertEquals("13.12.2026 22:00", fullDay.last().split(';')[1])
    }

    @Test
    fun `every station classifies to its spring profile at every hour of the day`() = runTest {
        val midnight = LocalDate.of(2026, 12, 13).atStartOfDay(SWISS_ZONE).toInstant()
        (0L..23L).forEach { hour ->
            clock.now = midnight.plus(Duration.ofHours(hour)).plusSeconds(1_800)
            PollenStation.entries.forEach { station ->
                val reading = PollenCsvParser.parseHourly(demo.hourlyNow(station))!!
                val profile = DemoPollenService.SPRING_DAY.getValue(station)
                PollenSpecies.entries.forEach { species ->
                    assertEquals(
                        profile[species] ?: PollenSeverity.NONE,
                        thresholds.severityOf(species, reading.concentrations.getValue(species)!!),
                        "${station.abbr} $species at hour $hour",
                    )
                }
            }
        }
    }

    @Test
    fun `birch and grasses read High or above at the screenshot stations and most lowland ones`() = runTest {
        fun severities(station: PollenStation) = DemoPollenService.SPRING_DAY.getValue(station)
        listOf(PollenStation.ZUERICH, PollenStation.BERN, PollenStation.BASEL, PollenStation.GENEVE, PollenStation.LUGANO).forEach { station ->
            val reading = PollenCsvParser.parseHourly(demo.hourlyNow(station))!!
            listOf(PollenSpecies.BIRCH, PollenSpecies.GRASSES).forEach { species ->
                val severity = thresholds.severityOf(species, reading.concentrations.getValue(species)!!)
                assertTrue(severity.atLeast(PollenSeverity.HIGH), "${station.abbr} $species is $severity")
                assertEquals(severities(station).getValue(species), severity)
            }
        }
        // Not every station alike: the map needs some colour other than High.
        val birch = PollenStation.entries.map { severities(it).getValue(PollenSpecies.BIRCH) }
        assertTrue(birch.count { it.atLeast(PollenSeverity.HIGH) } >= 10)
        assertTrue(birch.any { !it.atLeast(PollenSeverity.HIGH) })
    }

    @Test
    fun `the output is the same for the same clock`() = runTest {
        val again = DemoPollenService(MutableClock(clock.now), thresholds)
        PollenStation.entries.forEach { station ->
            assertContentEquals(demo.hourlyNow(station), again.hourlyNow(station))
            assertContentEquals(demo.dailyRecent(station), again.dailyRecent(station))
            assertContentEquals(demo.dailyHistorical(station), again.dailyHistorical(station))
        }
    }

    @Test
    fun `the year-to-date file runs from 1 January to yesterday`() = runTest {
        val rows = PollenCsvParser.parseDaily(demo.dailyRecent(PollenStation.ZUERICH))

        assertEquals(LocalDate.of(2026, 1, 1), rows.keys.min())
        assertEquals(LocalDate.of(2026, 12, 12), rows.keys.max())
        assertEquals(346, rows.size, "every day, none left out")
    }

    @Test
    fun `on 1 January the year-to-date file has no row and on 2 January one`() = runTest {
        clock.now = Instant.parse("2026-12-31T23:30:00Z") // 00:30 on 1 January in Zürich
        assertEquals(emptyMap(), PollenCsvParser.parseDaily(demo.dailyRecent(PollenStation.ZUERICH)))

        clock.advanceBy(Duration.ofDays(1))
        assertEquals(setOf(LocalDate.of(2027, 1, 1)), PollenCsvParser.parseDaily(demo.dailyRecent(PollenStation.ZUERICH)).keys)
    }

    @Test
    fun `the file of earlier years ends on 31 December of last year`() = runTest {
        val rows = PollenCsvParser.parseDaily(demo.dailyHistorical(PollenStation.ZUERICH))

        assertEquals(LocalDate.of(2025, 12, 31), rows.keys.max())
        assertEquals(LocalDate.of(2024, 1, 1), rows.keys.min())
    }

    @Test
    fun `the daily curves follow the seasons`() = runTest {
        val rows = PollenCsvParser.parseDaily(demo.dailyHistorical(PollenStation.ZUERICH))
        fun on(month: Int, day: Int, species: PollenSpecies) = rows.getValue(LocalDate.of(2025, month, day)).getValue(species)!!

        assertTrue(thresholds.severityOf(PollenSpecies.BIRCH, on(4, 12, PollenSpecies.BIRCH)).atLeast(PollenSeverity.HIGH))
        assertTrue(thresholds.severityOf(PollenSpecies.GRASSES, on(6, 5, PollenSpecies.GRASSES)).atLeast(PollenSeverity.HIGH))
        assertTrue(thresholds.severityOf(PollenSpecies.HAZEL, on(2, 10, PollenSpecies.HAZEL)).atLeast(PollenSeverity.MODERATE))
        PollenSpecies.entries.forEach { species -> assertEquals(0, on(11, 15, species), "$species in November") }
    }

    @Test
    fun `the files are Latin-1 with CRLF and the published header`() = runTest {
        val bytes = demo.hourlyNow(PollenStation.MUENSTERLINGEN)
        val text = String(bytes, StandardCharsets.ISO_8859_1)

        assertTrue(text.startsWith("station_abbr;reference_timestamp;kaalnuh0;kabetuh0;kacoryh0;kafaguh0;kafraxh0;kaquerh0;khpoach0\r\n"))
        assertTrue(text.endsWith("\r\n"))
        assertTrue(String(demo.dailyRecent(PollenStation.MUENSTERLINGEN), StandardCharsets.ISO_8859_1)
            .startsWith("station_abbr;reference_timestamp;kaalnud0;kabetud0;kacoryd0;kafagud0;kafraxd0;kaquerd0;khpoacd0\r\n"))
    }

    private fun lines(bytes: ByteArray) =
        String(bytes, StandardCharsets.ISO_8859_1).split("\r\n").filter { it.isNotEmpty() }
}
