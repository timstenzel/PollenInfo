package ch.stenzel.tim.polleninfo.server.plugins

import ch.stenzel.tim.polleninfo.server.account.accountRoutes
import ch.stenzel.tim.polleninfo.server.account.domain.PasswordHasher
import ch.stenzel.tim.polleninfo.server.account.domain.PasswordResetService
import ch.stenzel.tim.polleninfo.server.account.store.DiaryStore
import ch.stenzel.tim.polleninfo.server.account.store.SessionStore
import ch.stenzel.tim.polleninfo.server.account.store.UserStore
import ch.stenzel.tim.polleninfo.server.alarm.alarmRoutes
import ch.stenzel.tim.polleninfo.server.alarm.store.AlarmStore
import ch.stenzel.tim.polleninfo.server.alarm.store.DeviceStore
import ch.stenzel.tim.polleninfo.server.config.ServerConfig
import ch.stenzel.tim.polleninfo.server.pollen.domain.PollenThresholds
import ch.stenzel.tim.polleninfo.server.pollen.history.HistoryService
import ch.stenzel.tim.polleninfo.server.pollen.measurement.MeasurementService
import ch.stenzel.tim.polleninfo.server.pollen.measurement.TtlCache
import ch.stenzel.tim.polleninfo.server.pollen.pollenRoutes
import ch.stenzel.tim.polleninfo.server.pollen.upstream.DemoPollenService
import ch.stenzel.tim.polleninfo.server.pollen.upstream.MeteoSwissPollenService
import ch.stenzel.tim.polleninfo.server.pollen.upstream.PollenService
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationStopped
import io.ktor.server.application.log
import io.ktor.server.plugins.ratelimit.rateLimit
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import java.time.Clock

/**
 * The health and pollen routes. Collaborators are parameters with test-friendly defaults, so a test
 * can install the exact configuration it wants to assert against. `Application.module()` builds the
 * production ones and passes them all in.
 *
 * Nothing here needs a database, so a test of these routes runs without one. The pollen routes are
 * rate-limited per client address, `/health` is not; [configureSecurity] must be installed first.
 */
fun Application.configureRouting(
    thresholds: PollenThresholds = PollenThresholds(),
    measurementService: MeasurementService = meteoSwissMeasurementService(thresholds),
    historyService: HistoryService = HistoryService(meteoSwissPollenService(), thresholds),
) {
    routing {
        get("/health") {
            call.respondText("OK")
        }
        rateLimit(POLLEN_LIMIT) {
            pollenRoutes(thresholds, measurementService, historyService)
        }
    }
}

/**
 * The device and alarm routes with the device authentication they need, over stores the caller has
 * built — there are no defaults. [configureSecurity] must be installed first.
 */
fun Application.configureAlarmRouting(devices: DeviceStore, alarms: AlarmStore) {
    configureDeviceAuthentication(devices)
    routing {
        alarmRoutes(devices, alarms)
    }
}

/**
 * The account routes with the account authentication they need, over stores the caller has built —
 * there are no defaults. [passwordReset] holds the reset rules and sends the emails. [clock] stamps
 * accounts and sessions, decides when a session has expired and which Swiss day a diary answer
 * belongs to. [configureSecurity] must be installed first.
 */
fun Application.configureAccountRouting(
    users: UserStore,
    sessions: SessionStore,
    diary: DiaryStore,
    hasher: PasswordHasher,
    passwordReset: PasswordResetService,
    clock: Clock,
) {
    configureUserAuthentication(sessions, clock)
    routing {
        accountRoutes(users, sessions, diary, hasher, passwordReset, clock)
    }
}

/**
 * The upstream wiring for readings: [pollenService] (the live MeteoSwiss service unless the
 * development demo switch picked [DemoPollenService]), cached per station for
 * [MeasurementService.CACHE_TTL]. Tests install their own [MeasurementService] instead.
 */
fun Application.meteoSwissMeasurementService(
    thresholds: PollenThresholds,
    pollenService: PollenService = meteoSwissPollenService(),
): MeasurementService = MeasurementService(
    pollenService = pollenService,
    thresholds = thresholds,
    cache = TtlCache(MeasurementService.CACHE_TTL),
)

/**
 * The live MeteoSwiss service over its own HTTP client, closed when the application stops.
 * `Application.module()` builds one and hands it to both the measurements and the history.
 */
fun Application.meteoSwissPollenService(): PollenService {
    val client = HttpClient(CIO) {
        // An upstream that accepts the connection and then stalls must fail the request rather than
        // hold it open; without this a hung file service would pin request threads indefinitely.
        install(HttpTimeout) {
            requestTimeoutMillis = UPSTREAM_TIMEOUT_MILLIS
            connectTimeoutMillis = UPSTREAM_TIMEOUT_MILLIS
        }
    }
    monitor.subscribe(ApplicationStopped) { client.close() }
    return MeteoSwissPollenService(client)
}

/**
 * Where readings and history come from: [meteoSwissPollenService], or — with
 * [ServerConfig.demo], development only — the generated spring day of [DemoPollenService] with a
 * startup warning. Production cannot get here with the switch set ([ServerConfig.load] refuses).
 */
fun Application.pollenService(config: ServerConfig, clock: Clock): PollenService {
    if (!config.demo) return meteoSwissPollenService()
    check(config.environment == ServerConfig.Environment.DEVELOPMENT) { "The demo pollen data is for development only" }
    log.warn("${ServerConfig.DEMO} is set: readings and history are generated demo data, not MeteoSwiss's (development only)")
    return DemoPollenService(clock)
}

private const val UPSTREAM_TIMEOUT_MILLIS = 15_000L
