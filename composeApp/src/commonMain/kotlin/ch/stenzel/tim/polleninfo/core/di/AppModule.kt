package ch.stenzel.tim.polleninfo.core.di

import ch.stenzel.tim.polleninfo.core.crashreporting.CrashReportingSync
import ch.stenzel.tim.polleninfo.core.diary.data.local.DataStoreFeelingPromptPreferences
import ch.stenzel.tim.polleninfo.core.diary.data.remote.DiaryApiService
import ch.stenzel.tim.polleninfo.core.diary.data.repository.DiaryRepositoryImpl
import ch.stenzel.tim.polleninfo.core.diary.domain.repository.DiaryRepository
import ch.stenzel.tim.polleninfo.core.diary.domain.repository.FeelingPromptPreferences
import ch.stenzel.tim.polleninfo.core.history.data.remote.StationHistoryApiService
import ch.stenzel.tim.polleninfo.core.history.data.repository.StationHistoryRepositoryImpl
import ch.stenzel.tim.polleninfo.core.history.domain.repository.StationHistoryRepository
import ch.stenzel.tim.polleninfo.core.measurement.data.remote.StationMeasurementApiService
import ch.stenzel.tim.polleninfo.core.measurement.data.repository.StationMeasurementRepositoryImpl
import ch.stenzel.tim.polleninfo.core.measurement.domain.repository.StationMeasurementRepository
import ch.stenzel.tim.polleninfo.core.measurement.domain.usecase.GetStationMeasurementUseCase
import ch.stenzel.tim.polleninfo.core.network.API_BASE_URL
import ch.stenzel.tim.polleninfo.core.network.createHttpClient
import ch.stenzel.tim.polleninfo.core.preferences.CrashReportingPreferences
import ch.stenzel.tim.polleninfo.core.preferences.DataStoreCrashReportingPreferences
import ch.stenzel.tim.polleninfo.core.preferences.DataStoreDeviceRegistrationRepository
import ch.stenzel.tim.polleninfo.core.preferences.DataStoreNotificationPermissionPreferences
import ch.stenzel.tim.polleninfo.core.preferences.DataStoreSelectedStationRepository
import ch.stenzel.tim.polleninfo.core.preferences.DeviceRegistrationRepository
import ch.stenzel.tim.polleninfo.core.preferences.NotificationPermissionPreferences
import ch.stenzel.tim.polleninfo.core.preferences.SelectedStationRepository
import ch.stenzel.tim.polleninfo.core.push.PushTokenUpdater
import ch.stenzel.tim.polleninfo.core.language.AppDisplayLanguage
import ch.stenzel.tim.polleninfo.core.language.DisplayLanguage
import ch.stenzel.tim.polleninfo.core.session.data.local.DataStoreSessionStorage
import ch.stenzel.tim.polleninfo.core.session.data.local.SessionStorage
import ch.stenzel.tim.polleninfo.core.session.data.remote.AccountApiService
import ch.stenzel.tim.polleninfo.core.session.data.repository.SessionRepositoryImpl
import ch.stenzel.tim.polleninfo.core.session.domain.repository.SessionRepository
import ch.stenzel.tim.polleninfo.core.species.data.remote.SpeciesApiService
import ch.stenzel.tim.polleninfo.core.species.data.repository.SpeciesRepositoryImpl
import ch.stenzel.tim.polleninfo.core.species.domain.repository.SpeciesRepository
import ch.stenzel.tim.polleninfo.core.startup.StartupViewModel
import ch.stenzel.tim.polleninfo.core.station.data.remote.StationApiService
import ch.stenzel.tim.polleninfo.core.station.data.repository.StationRepositoryImpl
import ch.stenzel.tim.polleninfo.core.station.domain.repository.StationRepository
import ch.stenzel.tim.polleninfo.core.stationpicker.domain.usecase.FindNearestStationUseCase
import ch.stenzel.tim.polleninfo.feature.account.presentation.AccountViewModel
import ch.stenzel.tim.polleninfo.feature.alarms.data.remote.AlarmApiService
import ch.stenzel.tim.polleninfo.feature.alarms.data.repository.AlarmRepositoryImpl
import ch.stenzel.tim.polleninfo.feature.alarms.domain.repository.AlarmRepository
import ch.stenzel.tim.polleninfo.feature.alarms.presentation.AlarmEditorViewModel
import ch.stenzel.tim.polleninfo.feature.alarms.presentation.AlarmsViewModel
import ch.stenzel.tim.polleninfo.feature.allstations.domain.usecase.GetAllStationReadingsUseCase
import ch.stenzel.tim.polleninfo.feature.allstations.presentation.AllStationsViewModel
import ch.stenzel.tim.polleninfo.feature.diary.presentation.DiaryViewModel
import ch.stenzel.tim.polleninfo.feature.example.data.remote.ExampleApiService
import ch.stenzel.tim.polleninfo.feature.example.data.repository.ExampleRepositoryImpl
import ch.stenzel.tim.polleninfo.feature.example.domain.repository.ExampleRepository
import ch.stenzel.tim.polleninfo.feature.example.domain.usecase.GetPollenSnapshotUseCase
import ch.stenzel.tim.polleninfo.feature.example.presentation.ExampleViewModel
import ch.stenzel.tim.polleninfo.feature.home.presentation.HomeViewModel
import ch.stenzel.tim.polleninfo.feature.onboarding.presentation.OnboardingViewModel
import ch.stenzel.tim.polleninfo.feature.passwordreset.presentation.ResetPasswordViewModel
import ch.stenzel.tim.polleninfo.feature.settings.presentation.ChangeStationViewModel
import ch.stenzel.tim.polleninfo.feature.settings.presentation.DeleteAccountViewModel
import ch.stenzel.tim.polleninfo.feature.settings.presentation.SettingsViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val networkModule = module {
    single { createHttpClient() }
}

val dataModule = module {
    single { ExampleApiService(get()) }
    single<ExampleRepository> { ExampleRepositoryImpl(get()) }

    // The backend address (from the entry point, see appModules) is handed to the service here
    // rather than read inside it, so tests can construct one against any host.
    single { StationApiService(get(), get(API_BASE_URL)) }
    single<StationRepository> { StationRepositoryImpl(get()) }

    single { SpeciesApiService(get(), get(API_BASE_URL)) }
    single<SpeciesRepository> { SpeciesRepositoryImpl(get()) }

    single { StationMeasurementApiService(get(), get(API_BASE_URL)) }
    single<StationMeasurementRepository> { StationMeasurementRepositoryImpl(get()) }

    single { StationHistoryApiService(get(), get(API_BASE_URL)) }
    single<StationHistoryRepository> { StationHistoryRepositoryImpl(get()) }

    // The DataStore itself comes from platformModule; only the thin repository over it is common.
    single<SelectedStationRepository> { DataStoreSelectedStationRepository(get()) }
    single<NotificationPermissionPreferences> { DataStoreNotificationPermissionPreferences(get()) }
    // Not a secret: the default DataStore, kept in backups. CrashReporter comes from platformModule.
    single<CrashReportingPreferences> { DataStoreCrashReportingPreferences(get()) }
    single { CrashReportingSync(get(), get()) }
    single<DeviceRegistrationRepository> { DataStoreDeviceRegistrationRepository(get(DEVICE_DATA_STORE)) }
    // The login, in a DataStore file of its own that backups leave out.
    single<SessionStorage> { DataStoreSessionStorage(get(SESSION_DATA_STORE)) }
    single { AccountApiService(get(), get(API_BASE_URL)) }
    single<DisplayLanguage> { AppDisplayLanguage(get(), get()) }
    single<SessionRepository> { SessionRepositoryImpl(get(), get(), get()) }
    // The answers live in the account; only the prompt's dismissal stays on the device.
    single { DiaryApiService(get(), get(API_BASE_URL)) }
    single<DiaryRepository> { DiaryRepositoryImpl(get(), get()) }
    single<FeelingPromptPreferences> { DataStoreFeelingPromptPreferences(get()) }

    // PushTokenProvider comes from platformModule.
    single { AlarmApiService(get(), get(API_BASE_URL)) }
    single { AlarmRepositoryImpl(get(), get(), get()) }
    single<AlarmRepository> { get<AlarmRepositoryImpl>() }
    // The same instance, so a token update and a registration share its lock.
    single<PushTokenUpdater> { get<AlarmRepositoryImpl>() }
}

val domainModule = module {
    factory { GetPollenSnapshotUseCase(get()) }
    factory { FindNearestStationUseCase() }
    factory { GetStationMeasurementUseCase(get()) }
    factory { GetAllStationReadingsUseCase(get()) }
}

val presentationModule = module {
    viewModel { StartupViewModel(get()) }
    viewModel { ExampleViewModel(get()) }
    // CoarseLocationProvider comes from platformModule; the ViewModel only knows the interface.
    viewModel { OnboardingViewModel(get(), get(), get(), get()) }
    viewModel { HomeViewModel(get(), get(), get(), get(), get()) }
    viewModel { AllStationsViewModel(get(), get()) }
    viewModel { DiaryViewModel(get(), get(), get(), get(), get(), get()) }
    viewModel { params -> AccountViewModel(params.get(), get(), get()) }
    viewModel { params -> ResetPasswordViewModel(params.getOrNull(), get(), get()) }
    viewModel { AlarmsViewModel(get(), get(), get(), get()) }
    viewModel { params -> AlarmEditorViewModel(params.getOrNull(), get(), get(), get(), get()) }
    // AppInfo and CrashReporter come from platformModule.
    viewModel { SettingsViewModel(get(), get(), get(), get(), get(), get(), get()) }
    viewModel { ChangeStationViewModel(get(), get(), get(), get()) }
    viewModel { DeleteAccountViewModel(get()) }
}

/**
 * Every module the app runs with. [apiBaseUrl] is our backend's address without a trailing slash,
 * passed in by the platform entry point — `PollenInfoApplication` from the build type's
 * `BuildConfig`, `MainViewController` on iOS — and provided under [API_BASE_URL].
 */
fun appModules(apiBaseUrl: String): List<Module> = listOf(
    module { single(API_BASE_URL) { apiBaseUrl } },
    platformModule,
    networkModule,
    dataModule,
    domainModule,
    presentationModule,
)
