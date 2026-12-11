package ch.stenzel.tim.polleninfo.server.alarm.scheduler

import ch.stenzel.tim.polleninfo.server.account.store.PasswordResetStore
import ch.stenzel.tim.polleninfo.server.account.store.SessionStore
import ch.stenzel.tim.polleninfo.server.alarm.domain.ALARM_ZONE
import ch.stenzel.tim.polleninfo.server.alarm.domain.Alarm
import ch.stenzel.tim.polleninfo.server.alarm.domain.AlarmRules
import ch.stenzel.tim.polleninfo.server.alarm.domain.AlarmSchedule
import ch.stenzel.tim.polleninfo.server.alarm.push.PushResult
import ch.stenzel.tim.polleninfo.server.alarm.push.PushSender
import ch.stenzel.tim.polleninfo.server.alarm.store.AlarmStore
import ch.stenzel.tim.polleninfo.server.alarm.store.AlarmWithToken
import ch.stenzel.tim.polleninfo.server.alarm.store.DeviceStore
import ch.stenzel.tim.polleninfo.server.alarm.store.NotificationLog
import ch.stenzel.tim.polleninfo.server.alarm.store.SchedulerState
import ch.stenzel.tim.polleninfo.server.pollen.domain.PollenStation
import ch.stenzel.tim.polleninfo.server.pollen.measurement.CacheResult
import ch.stenzel.tim.polleninfo.server.pollen.measurement.MeasurementService
import ch.stenzel.tim.polleninfo.server.pollen.measurement.StationMeasurement
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import org.slf4j.Logger
import org.slf4j.LoggerFactory

/**
 * Decides, once a minute, which alarms are due and sends them.
 *
 * Readings come from the same [MeasurementService] the routes use, so alarms and people looking at
 * a station share one cached reading and one upstream request per cache period. A station is only
 * fetched when one of its alarms needs it this minute — a daily report due now, or a threshold
 * alert whose window is open; a station nobody has an alarm for is never fetched at all.
 *
 * A threshold alert is evaluated on every tick of its window, and [log] remembers which pollen
 * types it has notified about today. A type is recorded only once its message was delivered, so a
 * failed send is retried on the next tick; the log is persisted, so a restart never repeats one.
 *
 * Each minute is processed once. [state] holds the last finished minute across restarts, so a tick
 * first processes, oldest first, the minutes it missed since then — a restart, a tick that overran —
 * as long as they are at most [MAX_CATCH_UP] old, and never processes a minute already finished.
 * Older minutes are not replayed: an "08:00 report" at 08:40 is worse than none.
 */
class AlarmScheduler(
    private val alarms: AlarmStore,
    private val devices: DeviceStore,
    private val sessions: SessionStore,
    private val resets: PasswordResetStore,
    private val log: NotificationLog,
    private val state: SchedulerState,
    private val measurements: MeasurementService,
    private val push: PushSender,
    private val clock: Clock,
    private val logger: Logger = LoggerFactory.getLogger(AlarmScheduler::class.java),
) {

    /**
     * The last minute processed, so a second tick within one minute sends nothing again; read from
     * [state] on the first tick.
     */
    private var lastMinute: ZonedDateTime? = null

    /** The Swiss date the log was last pruned for; pruning runs on the first tick of each day. */
    private var prunedFor: LocalDate? = null

    /** The Swiss date inactive devices were last pruned on, tracked apart so each step retries alone. */
    private var devicesPrunedFor: LocalDate? = null

    /** The Swiss date expired sessions were last pruned on, tracked apart like [devicesPrunedFor]. */
    private var sessionsPrunedFor: LocalDate? = null

    /** The Swiss date expired reset codes and old sends were last pruned on, tracked apart likewise. */
    private var resetsPrunedFor: LocalDate? = null

    /**
     * Processes the current minute, after the missed ones no older than [MAX_CATCH_UP]. A minute at or
     * before the last one processed — a second tick within a minute, a clock set back — is skipped.
     */
    suspend fun tick() {
        val now = ZonedDateTime.now(clock).withZoneSameInstant(ALARM_ZONE).truncatedTo(ChronoUnit.MINUTES)
        val last = lastMinute ?: state.lastMinute()?.atZone(ALARM_ZONE)
        val earliest = now.minus(MAX_CATCH_UP)
        var minute = when {
            last == null -> now
            last.isBefore(earliest) -> earliest
            else -> last.plusMinutes(1)
        }
        while (!minute.isAfter(now)) {
            if (minute.isBefore(now)) logger.info("Catching up the alarms of $minute")
            process(minute)
            minute = minute.plusMinutes(1)
        }
    }

    /**
     * Sends [now]'s alarms and then records the minute as finished. It counts as processed before it
     * is sent, so a minute that fails part-way is not retried by this instance.
     */
    private suspend fun process(now: ZonedDateTime) {
        lastMinute = now
        pruneLog(now.toLocalDate())
        pruneInactiveDevices(now)
        pruneExpiredSessions(now)
        pruneExpiredResets(now)

        val due = alarms.enabledWithDeliverableDevice()
            .filter { AlarmRules.isDailyDue(it.alarm, now) || AlarmRules.isThresholdActive(it.alarm, now) }
            .groupBy { it.alarm.station }

        // Each station on its own: a slow upstream for one never delays another, and anything one
        // throws is logged and stops only that station.
        supervisorScope {
            due.forEach { (station, stationAlarms) ->
                launch {
                    try {
                        sendDue(station, stationAlarms, now)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        logger.error("Alarms for ${station.abbr} failed at $now", e)
                    }
                }
            }
        }
        recordFinished(now)
    }

    /**
     * A failed write only costs the protection against processing [minute] again after a restart,
     * so it is logged rather than thrown.
     */
    private suspend fun recordFinished(minute: ZonedDateTime) {
        try {
            state.recordMinute(minute.toInstant())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.warn("Recording $minute as finished failed", e)
        }
    }

    /** A failed prune is retried on the next tick and never costs this minute's alarms. */
    private suspend fun pruneLog(today: LocalDate) {
        if (prunedFor == today) return
        try {
            log.pruneBefore(today)
            prunedFor = today
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.warn("Pruning the notification log before $today failed", e)
        }
    }

    /**
     * Removes the devices that have no push token and have not called for 90 days, on the first tick
     * of each Swiss day. Like the log prune, a failure is retried on the next tick and never costs
     * this minute's alarms.
     */
    private suspend fun pruneInactiveDevices(now: ZonedDateTime) {
        val today = now.toLocalDate()
        if (devicesPrunedFor == today) return
        try {
            val pruned = devices.pruneInactive(clock.instant())
            devicesPrunedFor = today
            if (pruned > 0) logger.info("Removed $pruned inactive devices without a push token")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.warn("Removing inactive devices on $today failed", e)
        }
    }

    /**
     * Removes the sessions unused for more than 90 days — already refused at login — on the first tick
     * of each Swiss day. A failure is retried on the next tick and never costs this minute's alarms.
     */
    private suspend fun pruneExpiredSessions(now: ZonedDateTime) {
        val today = now.toLocalDate()
        if (sessionsPrunedFor == today) return
        try {
            val pruned = sessions.pruneExpired(clock.instant())
            sessionsPrunedFor = today
            if (pruned > 0) logger.info("Removed $pruned expired sessions")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.warn("Removing expired sessions on $today failed", e)
        }
    }

    /**
     * Removes expired password-reset codes and reset sends no longer counted by any limit, on the
     * first tick of each Swiss day. A failure is retried on the next tick and never costs this
     * minute's alarms or the other prunes.
     */
    private suspend fun pruneExpiredResets(now: ZonedDateTime) {
        val today = now.toLocalDate()
        if (resetsPrunedFor == today) return
        try {
            val pruned = resets.pruneExpired(clock.instant())
            resetsPrunedFor = today
            if (pruned > 0) logger.info("Removed $pruned expired password-reset codes and sends")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.warn("Removing expired password-reset codes on $today failed", e)
        }
    }

    private suspend fun sendDue(station: PollenStation, due: List<AlarmWithToken>, now: ZonedDateTime) {
        val reading = measurements.measurementFor(station)
        due.forEach { (alarm, token) ->
            when (alarm.schedule) {
                is AlarmSchedule.Daily -> sendDaily(alarm, token, now, reading)
                is AlarmSchedule.Threshold -> sendThreshold(alarm, token, now, reading)
            }
        }
    }

    private suspend fun sendDaily(alarm: Alarm, token: String, now: ZonedDateTime, reading: CacheResult<StationMeasurement>) {
        val message = AlarmRules.evaluateDaily(alarm, now, reading) ?: return
        when (val result = push.send(token, message)) {
            PushResult.Sent -> logger.info("Sent daily report ${alarm.id.value} for ${alarm.station.abbr}")
            PushResult.Unregistered -> dropToken(alarm, token)
            is PushResult.Failed ->
                logger.warn("Daily report ${alarm.id.value} for ${alarm.station.abbr} not delivered", result.cause)
        }
    }

    private suspend fun sendThreshold(
        alarm: Alarm,
        token: String,
        now: ZonedDateTime,
        reading: CacheResult<StationMeasurement>,
    ) {
        val measurement = when (reading) {
            is CacheResult.Fresh -> reading.value
            is CacheResult.Stale -> reading.value
            is CacheResult.Failed -> null
        }
        val today = now.toLocalDate()
        val outcome = AlarmRules.evaluateThreshold(alarm, now, measurement, log.notifiedSpecies(alarm.id, today))
            ?: return
        when (val result = push.send(token, outcome.message)) {
            PushResult.Sent -> {
                log.record(alarm.id, outcome.species, today)
                logger.info("Sent threshold alert ${alarm.id.value} for ${alarm.station.abbr}: ${outcome.species}")
            }
            // Not recorded either way: after a failure the next tick in the window tries again, and
            // after a dropped token the alert picks up once the app sends a new one.
            PushResult.Unregistered -> dropToken(alarm, token)
            is PushResult.Failed ->
                logger.warn("Threshold alert ${alarm.id.value} for ${alarm.station.abbr} not delivered", result.cause)
        }
    }

    /**
     * The push service no longer knows [token] — typically the app was uninstalled. The device and
     * its alarms are kept, but without a token none of them is loaded again until the app sends a
     * new one through `PUT /devices/me/fcm-token`.
     */
    private suspend fun dropToken(alarm: Alarm, token: String) {
        logger.warn("Alarm ${alarm.id.value}: push token no longer registered, dropping it")
        devices.clearFcmToken(alarm.deviceId, token)
    }

    companion object {
        /**
         * How far back a tick catches up missed minutes: enough to cover a restart, short enough that
         * a report never arrives noticeably late.
         */
        val MAX_CATCH_UP: Duration = Duration.ofMinutes(2)
    }
}
