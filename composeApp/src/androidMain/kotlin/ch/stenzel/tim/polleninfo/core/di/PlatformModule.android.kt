package ch.stenzel.tim.polleninfo.core.di

import android.app.Application
import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import ch.stenzel.tim.polleninfo.core.appinfo.AndroidAppInfo
import ch.stenzel.tim.polleninfo.core.appinfo.AppInfo
import ch.stenzel.tim.polleninfo.core.crashreporting.CrashReporter
import ch.stenzel.tim.polleninfo.core.crashreporting.FirebaseCrashReporter
import ch.stenzel.tim.polleninfo.core.credentials.AndroidCredentialStore
import ch.stenzel.tim.polleninfo.core.credentials.CredentialStore
import ch.stenzel.tim.polleninfo.core.language.AndroidDeviceLanguage
import ch.stenzel.tim.polleninfo.core.language.AndroidLanguageRepository
import ch.stenzel.tim.polleninfo.core.language.DeviceLanguage
import ch.stenzel.tim.polleninfo.core.language.LanguageRepository
import ch.stenzel.tim.polleninfo.core.location.AndroidCoarseLocationProvider
import ch.stenzel.tim.polleninfo.core.location.CoarseLocationProvider
import ch.stenzel.tim.polleninfo.core.push.FirebasePushTokenProvider
import ch.stenzel.tim.polleninfo.core.push.PushTokenProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single<DataStore<Preferences>> { createDataStore(get(), DATA_STORE_NAME) }
    single<DataStore<Preferences>>(DEVICE_DATA_STORE) { createDataStore(get(), DEVICE_DATA_STORE_NAME) }
    single<DataStore<Preferences>>(SESSION_DATA_STORE) { createDataStore(get(), SESSION_DATA_STORE_NAME) }
    single<CoarseLocationProvider> { AndroidCoarseLocationProvider(get()) }
    single<PushTokenProvider> { FirebasePushTokenProvider() }
    single<AppInfo> { AndroidAppInfo(get()) }
    single<LanguageRepository> { AndroidLanguageRepository() }
    single<DeviceLanguage> { AndroidDeviceLanguage() }
    // A debug build never reports, whatever the switch says. `:composeApp` cannot see `:androidApp`'s
    // BuildConfig, so the build type is read from the installed app's debuggable flag.
    single<CrashReporter> {
        val debuggable = get<Context>().applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        FirebaseCrashReporter(collectionAllowed = !debuggable)
    }
    // At start, so it follows the activity from the first one on (see AndroidCredentialStore).
    single<CredentialStore>(createdAtStart = true) { AndroidCredentialStore(get<Context>() as Application) }
}

/**
 * The application `Context` comes from Koin — `MainActivity` installs it with `androidContext()`.
 * `preferencesDataStoreFile` puts the file in the app's private `datastore/` directory, as
 * `datastore/<name>.preferences_pb` — the path `androidApp`'s backup rules name.
 */
private fun createDataStore(context: Context, name: String): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        produceFile = { context.preferencesDataStoreFile(name) },
    )

private const val DATA_STORE_NAME = "polleninfo_preferences"
