package ch.stenzel.tim.polleninfo.server.pollen.upstream

import ch.stenzel.tim.polleninfo.server.pollen.domain.PollenSeverity
import ch.stenzel.tim.polleninfo.server.pollen.domain.PollenSpecies
import ch.stenzel.tim.polleninfo.server.pollen.domain.PollenStation
import ch.stenzel.tim.polleninfo.server.pollen.domain.PollenThresholds
import ch.stenzel.tim.polleninfo.server.pollen.domain.SWISS_ZONE
import ch.stenzel.tim.polleninfo.server.pollen.domain.SpeciesThresholds
import java.nio.charset.StandardCharsets
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.SplittableRandom
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A **development-only** [PollenService] for store screenshots: generates files in MeteoSwiss's
 * format instead of fetching them, so the app shows a spring day in any season. Switched on by
 * `POLLENINFO_DEMO=true`, which production refuses ([ch.stenzel.tim.polleninfo.server.config.ServerConfig]).
 *
 * - [hourlyNow]: today's Swiss date, one row per hour up to the current one, a spring profile per
 *   station ([SPRING_DAY]) — birch and grasses High or Very high at most lowland stations, lower in
 *   the mountains. Each value is kept inside its intended band of [thresholds], so the severities
 *   the app shows are exactly the ones chosen here.
 * - [dailyRecent] / [dailyHistorical]: seasonal curves per species (hazel and alder early, the
 *   spring trees in April and May, grasses May to July) for 1 January to yesterday, and for the
 *   two years before this one, ending 31 December of last year. The seasons are counted from
 *   today as [SPRING_DAY_OF_YEAR], like the spring day of [hourlyNow]: the weeks before today
 *   always show the birch season rising, whatever the real date (the diary's Month view in the
 *   screenshots); the Year view's months then no longer match the real seasons.
 *
 * Everything is deterministic: the same station, date and hour always give the same value, so a
 * screenshot can be taken again.
 *
 * The bytes go through the real [PollenCsvParser], like MeteoSwiss's: ISO-8859-1, `;`, CRLF, UTC
 * timestamps `dd.MM.yyyy HH:mm`, the published column names.
 */
class DemoPollenService(
    private val clock: Clock,
    private val thresholds: PollenThresholds = PollenThresholds(),
) : PollenService {

    override suspend fun hourlyNow(station: PollenStation): ByteArray {
        val now = clock.instant()
        val today = now.atZone(SWISS_ZONE).toLocalDate()
        val currentHour = now.truncatedTo(ChronoUnit.HOURS)
        // The Swiss day's first full hour, in UTC like every timestamp in the file.
        var hour = today.atStartOfDay(SWISS_ZONE).toInstant().truncatedTo(ChronoUnit.HOURS)
        val rows = buildList {
            while (hour <= currentHour) {
                add(hour to hourlyValues(station, hour))
                hour = hour.plus(1, ChronoUnit.HOURS)
            }
        }
        return csv(station, PollenSpecies.entries.map { it.hourlyCode }, rows)
    }

    override suspend fun dailyRecent(station: PollenStation): ByteArray {
        val today = clock.instant().atZone(SWISS_ZONE).toLocalDate()
        return dailyCsv(station, today.withDayOfYear(1), today.minusDays(1))
    }

    override suspend fun dailyHistorical(station: PollenStation): ByteArray {
        val thisYear = clock.instant().atZone(SWISS_ZONE).toLocalDate().withDayOfYear(1)
        return dailyCsv(station, thisYear.minusYears(HISTORICAL_YEARS), thisYear.minusDays(1))
    }

    /** The spring profile of [station] at [hour]: each taxon in its band, varying over the day. */
    private fun hourlyValues(station: PollenStation, hour: Instant): List<Int> {
        val profile = SPRING_DAY.getValue(station)
        val swissHour = hour.atZone(SWISS_ZONE).hour
        // Pollen counts climb through the morning and peak in the early afternoon.
        val daily = 1.0 + DIURNAL_SWING * sin((swissHour - 7) / 24.0 * 2 * Math.PI)
        return PollenSpecies.entries.map { species ->
            val severity = profile[species] ?: PollenSeverity.NONE
            val bounds = thresholds.forSpecies(species)
            val jitter = 1.0 + JITTER * (noise(station, species, hour.epochSecond) * 2 - 1)
            (representative(bounds, severity) * daily * jitter).roundToInt().coerceIn(band(bounds, severity))
        }
    }

    private fun dailyCsv(station: PollenStation, from: LocalDate, until: LocalDate): ByteArray {
        val rows = from.datesUntil(until.plusDays(1)).toList().map { date ->
            date.atStartOfDay().toInstant(ZoneOffset.UTC) to PollenSpecies.entries.map { dailyValue(station, it, date) }
        }
        return csv(station, PollenSpecies.entries.map { it.dailyCode }, rows)
    }

    /** A bell curve around the taxon's peak, scaled per station and varied from week to week. */
    private fun dailyValue(station: PollenStation, species: PollenSpecies, date: LocalDate): Int {
        val season = SEASONS.getValue(species)
        val distance = (seasonDay(date) - season.peakDay) / season.width
        // Varied by week rather than by day, so the year chart shows a season, not static.
        val jitter = 0.7 + 0.6 * noise(station, species, date.toEpochDay() / 7)
        val value = season.peak * exp(-distance * distance) * stationFactor(station) * jitter
        return if (value < 1) 0 else value.roundToInt()
    }

    /**
     * The day of the demo's seasons that [date] stands for: today is [SPRING_DAY_OF_YEAR], every
     * other date keeps its distance to today, wrapped into a year of 365 days.
     */
    private fun seasonDay(date: LocalDate): Int {
        val today = clock.instant().atZone(SWISS_ZONE).toLocalDate()
        return Math.floorMod(SPRING_DAY_OF_YEAR - 1 + ChronoUnit.DAYS.between(today, date), 365L).toInt() + 1
    }

    private fun stationFactor(station: PollenStation): Double = when (station) {
        PollenStation.DAVOS -> 0.25
        PollenStation.LA_CHAUX_DE_FONDS -> 0.45
        else -> 0.8 + 0.4 * noise(station, PollenSpecies.BIRCH, 0)
    }

    private fun csv(station: PollenStation, codes: List<String>, rows: List<Pair<Instant, List<Int>>>): ByteArray {
        val text = buildString {
            append((listOf("station_abbr", "reference_timestamp") + codes).joinToString(";")).append("\r\n")
            rows.forEach { (at, values) ->
                append(station.abbr).append(';').append(TIMESTAMP_FORMAT.format(at.atZone(ZoneOffset.UTC)))
                values.forEach { append(';').append(it) }
                append("\r\n")
            }
        }
        return text.toByteArray(StandardCharsets.ISO_8859_1)
    }

    /** A number in `[0, 1)` that depends only on its arguments. */
    private fun noise(station: PollenStation, species: PollenSpecies, at: Long): Double =
        SplittableRandom(at * 1_000_003 + station.ordinal * 101L + species.ordinal).nextDouble()

    private class Season(val peakDay: Int, val width: Double, val peak: Double)

    internal companion object {
        private const val HISTORICAL_YEARS = 2L

        /**
         * The day of the year today stands for in the daily curves: 18 April, just after the birch
         * peak (day 102), so the 30 days before it climb to Very high. `deploy/demo/seed-demo.sh`
         * uses the same day for the diary answers.
         */
        const val SPRING_DAY_OF_YEAR = 108
        private const val DIURNAL_SWING = 0.15
        private const val JITTER = 0.1

        private val TIMESTAMP_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

        /** Peak day of the year, spread in days, peak daily mean in grains/m³. */
        private val SEASONS = mapOf(
            PollenSpecies.HAZEL to Season(peakDay = 41, width = 18.0, peak = 250.0),
            PollenSpecies.ALDER to Season(peakDay = 56, width = 20.0, peak = 300.0),
            PollenSpecies.ASH to Season(peakDay = 95, width = 15.0, peak = 300.0),
            PollenSpecies.BIRCH to Season(peakDay = 102, width = 12.0, peak = 900.0),
            PollenSpecies.BEECH to Season(peakDay = 115, width = 10.0, peak = 150.0),
            PollenSpecies.OAK to Season(peakDay = 121, width = 14.0, peak = 200.0),
            PollenSpecies.GRASSES to Season(peakDay = 156, width = 28.0, peak = 120.0),
        )

        private fun lowland(birch: PollenSeverity, grasses: PollenSeverity) = mapOf(
            PollenSpecies.BIRCH to birch,
            PollenSpecies.GRASSES to grasses,
            PollenSpecies.ASH to PollenSeverity.MODERATE,
            PollenSpecies.OAK to PollenSeverity.LOW,
            PollenSpecies.BEECH to PollenSeverity.LOW,
            PollenSpecies.ALDER to PollenSeverity.LOW,
        )

        private fun mountain(birch: PollenSeverity, grasses: PollenSeverity) = mapOf(
            PollenSpecies.BIRCH to birch,
            PollenSpecies.GRASSES to grasses,
            PollenSpecies.ALDER to PollenSeverity.MODERATE,
            PollenSpecies.HAZEL to PollenSeverity.LOW,
        )

        /** The spring day per station; a taxon left out reads `0` (None). */
        val SPRING_DAY: Map<PollenStation, Map<PollenSpecies, PollenSeverity>> = mapOf(
            // Zürich is the screenshots' station: Home shows "High", the stronger "Very high" is left
            // to the map.
            PollenStation.ZUERICH to lowland(PollenSeverity.HIGH, PollenSeverity.HIGH),
            PollenStation.BERN to lowland(PollenSeverity.HIGH, PollenSeverity.VERY_HIGH),
            PollenStation.BASEL to lowland(PollenSeverity.VERY_HIGH, PollenSeverity.HIGH),
            PollenStation.LUZERN to lowland(PollenSeverity.HIGH, PollenSeverity.HIGH),
            PollenStation.GENEVE to lowland(PollenSeverity.HIGH, PollenSeverity.VERY_HIGH),
            PollenStation.LAUSANNE to lowland(PollenSeverity.HIGH, PollenSeverity.HIGH),
            PollenStation.LUGANO to lowland(PollenSeverity.HIGH, PollenSeverity.VERY_HIGH),
            PollenStation.LOCARNO to lowland(PollenSeverity.MODERATE, PollenSeverity.HIGH),
            PollenStation.SION to lowland(PollenSeverity.HIGH, PollenSeverity.HIGH),
            PollenStation.PAYERNE to lowland(PollenSeverity.HIGH, PollenSeverity.HIGH),
            PollenStation.NEUCHATEL to lowland(PollenSeverity.HIGH, PollenSeverity.MODERATE),
            PollenStation.MUENSTERLINGEN to lowland(PollenSeverity.VERY_HIGH, PollenSeverity.HIGH),
            PollenStation.BUCHS_SG to lowland(PollenSeverity.HIGH, PollenSeverity.MODERATE),
            PollenStation.LA_CHAUX_DE_FONDS to mountain(PollenSeverity.MODERATE, PollenSeverity.LOW),
            PollenStation.DAVOS to mountain(PollenSeverity.LOW, PollenSeverity.LOW),
        )

        /** A value well inside [severity]'s band, so the hourly swing keeps it there. */
        fun representative(bounds: SpeciesThresholds, severity: PollenSeverity): Double = when (severity) {
            PollenSeverity.NONE -> 0.0
            PollenSeverity.LOW -> (bounds.moderate / 3.0).coerceAtLeast(1.0)
            PollenSeverity.MODERATE -> sqrt(bounds.moderate.toDouble() * bounds.high)
            PollenSeverity.HIGH -> sqrt(bounds.high.toDouble() * bounds.veryHigh)
            PollenSeverity.VERY_HIGH -> bounds.veryHigh * 1.6
        }

        /** The concentrations that classify to [severity] under [bounds]. */
        fun band(bounds: SpeciesThresholds, severity: PollenSeverity): IntRange = when (severity) {
            PollenSeverity.NONE -> 0..0
            PollenSeverity.LOW -> 1..<bounds.moderate
            PollenSeverity.MODERATE -> bounds.moderate..<bounds.high
            PollenSeverity.HIGH -> bounds.high..<bounds.veryHigh
            PollenSeverity.VERY_HIGH -> bounds.veryHigh..Int.MAX_VALUE
        }
    }
}
