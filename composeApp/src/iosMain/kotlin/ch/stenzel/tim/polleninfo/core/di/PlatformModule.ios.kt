package ch.stenzel.tim.polleninfo.core.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import ch.stenzel.tim.polleninfo.core.appinfo.AppInfo
import ch.stenzel.tim.polleninfo.core.appinfo.IosAppInfo
import ch.stenzel.tim.polleninfo.core.console.writeToConsole
import ch.stenzel.tim.polleninfo.core.crashreporting.CrashReporter
import ch.stenzel.tim.polleninfo.core.crashreporting.IosCrashReporter
import ch.stenzel.tim.polleninfo.core.credentials.CredentialStore
import ch.stenzel.tim.polleninfo.core.credentials.IosCredentialStore
import ch.stenzel.tim.polleninfo.core.language.DeviceLanguage
import ch.stenzel.tim.polleninfo.core.language.IosDeviceLanguage
import ch.stenzel.tim.polleninfo.core.language.IosLanguageRepository
import ch.stenzel.tim.polleninfo.core.language.LanguageRepository
import ch.stenzel.tim.polleninfo.core.location.CoarseLocationProvider
import ch.stenzel.tim.polleninfo.core.location.IosCoarseLocationProvider
import ch.stenzel.tim.polleninfo.core.push.PushTokenProvider
import ch.stenzel.tim.polleninfo.core.push.IosPushTokenProvider
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okio.Path.Companion.toPath
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask

actual val platformModule: Module = module {
    single<DataStore<Preferences>> { createDataStore(applicationSupportDirectory(), DATA_STORE_NAME) }
    single<DataStore<Preferences>>(DEVICE_DATA_STORE) { createDataStore(secretsDirectory(), DEVICE_DATA_STORE_NAME) }
    single<DataStore<Preferences>>(SESSION_DATA_STORE) { createDataStore(secretsDirectory(), SESSION_DATA_STORE_NAME) }
    single<CoarseLocationProvider> { IosCoarseLocationProvider() }
    // The bridges come from the Swift app through MainViewController (its own module).
    single<PushTokenProvider> { IosPushTokenProvider(get()) }
    single<AppInfo> { IosAppInfo() }
    single { IosLanguageRepository() }
    single<LanguageRepository> { get<IosLanguageRepository>() }
    single<DeviceLanguage> { IosDeviceLanguage() }
    single<CredentialStore> { IosCredentialStore(get()) }
    single<CrashReporter> { IosCrashReporter(get()) }
}

/**
 * `Dispatchers.Default`, not `Dispatchers.IO`: the latter is `internal` in kotlinx-coroutines on
 * Kotlin/Native, so it cannot be used here. Each platform actual picks its own dispatcher for
 * exactly this reason — the choice is not portable.
 */
private fun createDataStore(directory: NSURL, name: String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
        produceFile = {
            val path = requireNotNull(directory.path) { "Storage directory has no path" }
            "$path/$name.preferences_pb".toPath()
        },
    )

/**
 * The app's Application Support directory — the iOS equivalent of Android's private files
 * directory: not visible to the user (unlike Documents) and backed up. It does not exist on a fresh
 * install, hence `create = true`.
 *
 * Checked on the Simulator: the preferences file lands here, Documents stays empty.
 */
@OptIn(ExperimentalForeignApi::class)
private fun applicationSupportDirectory(): NSURL {
    val directory: NSURL? = NSFileManager.defaultManager.URLForDirectory(
        directory = NSApplicationSupportDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    return requireNotNull(directory) { "Application Support directory is unavailable" }
}

/**
 * `Application Support/secrets/`, the device and login stores' directory, kept out of iCloud backup
 * and device transfer like Android's backup rules keep their files out. Marked whenever a process
 * first opens one of these stores (every launch, since the session is read at start), not once
 * ever. The flag is set on the **directory**, because DataStore writes a temporary file and renames
 * it, which would drop a flag set on the file.
 *
 * A failure to create or mark the directory is logged, not thrown: the app still works, the
 * credentials would just travel into a backup. The log names no file content.
 *
 * Checked on the Simulator: the session file lands here and the directory carries the
 * `com.apple.metadata:com_apple_backup_excludeItem` attribute (`com.apple.MobileBackup`).
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun secretsDirectory(): NSURL {
    val directory = requireNotNull(applicationSupportDirectory().URLByAppendingPathComponent(SECRETS_DIRECTORY)) {
        "Secrets directory has no URL"
    }
    memScoped {
        val error = alloc<ObjCObjectVar<NSError?>>()
        val created = NSFileManager.defaultManager.createDirectoryAtURL(
            url = directory,
            withIntermediateDirectories = true,
            attributes = null,
            error = error.ptr,
        )
        val excluded = created && directory.setResourceValue(
            value = NSNumber(bool = true),
            forKey = NSURLIsExcludedFromBackupKey,
            error = error.ptr,
        )
        if (!excluded) {
            writeToConsole(
                "PollenInfo: could not exclude the secrets directory from backup: ${error.value?.localizedDescription}",
            )
        }
    }
    return directory
}

private const val DATA_STORE_NAME = "polleninfo_preferences"

private const val SECRETS_DIRECTORY = "secrets"
