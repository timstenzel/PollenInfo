package ch.stenzel.tim.polleninfo.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ch.stenzel.tim.polleninfo.core.appinfo.AppInfo
import ch.stenzel.tim.polleninfo.core.crashreporting.CrashReporter
import ch.stenzel.tim.polleninfo.core.language.AppLanguage
import ch.stenzel.tim.polleninfo.core.language.LanguageRepository
import ch.stenzel.tim.polleninfo.core.preferences.CrashReportingPreferences
import ch.stenzel.tim.polleninfo.core.preferences.SelectedStationRepository
import ch.stenzel.tim.polleninfo.core.result.Result
import ch.stenzel.tim.polleninfo.core.session.domain.repository.SessionRepository
import ch.stenzel.tim.polleninfo.core.station.domain.model.Station
import ch.stenzel.tim.polleninfo.core.station.domain.repository.StationRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The Settings tab. Holds no text: the Impressum and the data source are fixed wording that the
 * screen takes from string resources, so only the default station and what the platform reports
 * pass through here.
 *
 * The station is **observed**, so the row shows a new default as soon as the change-station screen
 * has stored it. Its name comes from the station list, fetched once; until that arrives, or if it
 * fails, the name stored with the selection stands in — never an error for the whole screen.
 *
 * The language is the platform's setting, read through [LanguageRepository]. It can also change
 * outside the app (Android's per-app language screen), so [onResume] reads it again.
 *
 * The account is **observed** too, from the login stored on the phone — no request: logging in or
 * out anywhere in the app shows here at once. Logging out asks for confirmation first; deleting the
 * account is a screen of its own (`DeleteAccountViewModel`).
 *
 * The crash-report switch is **observed** from [CrashReportingPreferences] and only ever written
 * there: `CrashReportingSync` hands every stored value to the platform, so this never calls
 * [CrashReporter.setEnabled] — it asks the reporter only whether the platform reports at all. A
 * choice that cannot be stored puts the switch back and sends [SettingsEvent.CrashReportsSaveFailed].
 */
class SettingsViewModel(
    selectedStationRepository: SelectedStationRepository,
    private val stationRepository: StationRepository,
    private val languageRepository: LanguageRepository,
    appInfo: AppInfo,
    private val sessionRepository: SessionRepository,
    private val crashReportingPreferences: CrashReportingPreferences,
    crashReporter: CrashReporter,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(
            language = languageRepository.current,
            version = appInfo.version,
            crashReportsAvailable = crashReporter.isAvailable,
        ),
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
    val events: Flow<SettingsEvent> = _events.receiveAsFlow()

    /** `null` until the list has arrived, and for good if it failed. */
    private val stations = MutableStateFlow<List<Station>?>(null)

    init {
        viewModelScope.launch {
            val result = stationRepository.getStations()
            if (result is Result.Success) stations.value = result.data
        }
        viewModelScope.launch {
            combine(selectedStationRepository.selectedStation, stations) { selected, stations ->
                selected?.let { stored -> stations?.firstOrNull { it.abbr == stored.abbr }?.name ?: stored.name }
            }.collect { name -> _uiState.update { it.copy(stationName = name) } }
        }
        viewModelScope.launch {
            sessionRepository.session.collect { session ->
                _uiState.update {
                    it.copy(
                        accountEmail = session?.email,
                        accountChecked = true,
                        // Logged out elsewhere: there is nothing left to confirm.
                        showLogoutDialog = it.showLogoutDialog && session != null,
                    )
                }
            }
        }
        viewModelScope.launch {
            crashReportingPreferences.enabled.collect { enabled ->
                _uiState.update { it.copy(crashReportsEnabled = enabled) }
            }
        }
    }

    /**
     * Shows the new position at once and stores it; the sync then applies it to the platform. If it
     * cannot be stored, the switch goes back to where it was — the stored choice, which is still in
     * force — and the screen says so once.
     */
    fun onCrashReportsToggled(enabled: Boolean) {
        val previous = _uiState.value.crashReportsEnabled
        _uiState.update { it.copy(crashReportsEnabled = enabled) }
        viewModelScope.launch {
            if (crashReportingPreferences.setEnabled(enabled) is Result.Failure) {
                _uiState.update { it.copy(crashReportsEnabled = previous) }
                _events.send(SettingsEvent.CrashReportsSaveFailed)
            }
        }
    }

    fun onLogoutClicked() {
        if (_uiState.value.accountEmail == null) return
        _uiState.update { it.copy(showLogoutDialog = true) }
    }

    fun onLogoutDismissed() {
        _uiState.update { it.copy(showLogoutDialog = false) }
    }

    /**
     * Closes the dialog and logs out. The session flow then shows the signed-out rows; logging out
     * only fails if the phone cannot clear its own storage, and the account row then simply stays.
     */
    fun onLogoutConfirmed() {
        _uiState.update { it.copy(showLogoutDialog = false) }
        viewModelScope.launch { sessionRepository.logout() }
    }

    fun onLanguageRowClicked() {
        _uiState.update { it.copy(showLanguageDialog = true) }
    }

    fun onLanguageDialogDismissed() {
        _uiState.update { it.copy(showLanguageDialog = false) }
    }

    /** Closes the dialog and, unless [language] is already the current one, chooses it. */
    fun onLanguageSelected(language: AppLanguage) {
        val changed = language != _uiState.value.language
        _uiState.update { it.copy(showLanguageDialog = false) }
        if (!changed) return
        languageRepository.set(language)
        _uiState.update { it.copy(language = language) }
    }

    /** Reads the language again whenever the screen resumes — it may have been changed in system settings. */
    fun onResume() {
        _uiState.update { it.copy(language = languageRepository.current) }
    }
}

