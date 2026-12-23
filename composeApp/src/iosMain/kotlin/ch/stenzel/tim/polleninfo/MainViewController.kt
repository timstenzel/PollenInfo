package ch.stenzel.tim.polleninfo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.window.ComposeUIViewController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ch.stenzel.tim.polleninfo.core.crashreporting.CrashReportingSync
import ch.stenzel.tim.polleninfo.core.crashreporting.IosCrashBridge
import ch.stenzel.tim.polleninfo.core.crashreporting.installKotlinCrashReporting
import ch.stenzel.tim.polleninfo.core.credentials.IosCredentialBridge
import ch.stenzel.tim.polleninfo.core.di.appModules
import ch.stenzel.tim.polleninfo.core.language.AppLanguage
import ch.stenzel.tim.polleninfo.core.language.IosLanguageRepository
import ch.stenzel.tim.polleninfo.core.push.IosPushBridge
import ch.stenzel.tim.polleninfo.core.push.PushTokenUpdater
import ch.stenzel.tim.polleninfo.core.push.forwardPushAddressChanges
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.core.context.startKoin
import org.koin.dsl.module

/**
 * The iOS entry point, hosted by the SwiftUI app in `iosApp/`. [apiBaseUrl] (no trailing slash)
 * comes from the app's `Info.plist`, which takes it from the build configuration (`iosApp/Config/`):
 * the local backend in Debug, production in Release. [pushBridge] is the Swift app's Firebase
 * Messaging: the push address for the alarms, and its changes, which go to the backend from here on
 * for the app's lifetime. [crashBridge] is the Swift app's Crashlytics switch: unhandled Kotlin
 * exceptions are reported as crashes from here on, and the user's choice in Settings is applied now
 * and after every change, as `PollenInfoApplication` does on Android. [credentialBridge] is the Swift app's
 * request to iOS to save a login. Checked on the Simulator and the iPhone (`iosApp/CHECKLIST.md`).
 */
fun MainViewController(
    apiBaseUrl: String,
    pushBridge: IosPushBridge,
    crashBridge: IosCrashBridge,
    credentialBridge: IosCredentialBridge,
) = ComposeUIViewController(
    configure = {
        installKotlinCrashReporting()
        val koin = startKoin {
            modules(
                appModules(apiBaseUrl) + module {
                    single<IosPushBridge> { pushBridge }
                    single<IosCrashBridge> { crashBridge }
                    single<IosCredentialBridge> { credentialBridge }
                },
            )
        }.koin
        val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val crashReportingSync = koin.get<CrashReportingSync>()
        appScope.launch { crashReportingSync.run() }
        forwardPushAddressChanges(
            bridge = pushBridge,
            updater = koin.get<PushTokenUpdater>(),
            scope = appScope,
        )
    },
) { LanguageRoot { App() } }

/**
 * Recomposes [content] whole when the app language changes, so every screen is in the new language
 * at once (Android re-creates the activity instead). A **static** local: a new value makes every
 * composable below it recompose, skipping none, while remembered state and navigation stay — and
 * each string resource then reads the new language.
 */
@Composable
private fun LanguageRoot(content: @Composable () -> Unit) {
    val repository = koinInject<IosLanguageRepository>()
    val language by repository.language.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalAppLanguage provides language, content = content)
}

private val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.SYSTEM }
