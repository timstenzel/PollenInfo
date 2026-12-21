package ch.stenzel.tim.polleninfo.feature.diary.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ch.stenzel.tim.polleninfo.core.diary.domain.model.DiaryEntry
import ch.stenzel.tim.polleninfo.core.diary.domain.model.swissToday
import ch.stenzel.tim.polleninfo.core.diary.domain.repository.DiaryRepository
import ch.stenzel.tim.polleninfo.core.history.domain.model.HistoryRange
import ch.stenzel.tim.polleninfo.core.history.domain.repository.StationHistoryRepository
import ch.stenzel.tim.polleninfo.core.preferences.SelectedStationRepository
import ch.stenzel.tim.polleninfo.core.result.AppError
import ch.stenzel.tim.polleninfo.core.result.Result
import ch.stenzel.tim.polleninfo.core.result.toAppError
import ch.stenzel.tim.polleninfo.core.session.domain.model.SignedOutException
import ch.stenzel.tim.polleninfo.core.session.domain.model.toSessionAppError
import ch.stenzel.tim.polleninfo.core.session.domain.repository.SessionRepository
import ch.stenzel.tim.polleninfo.core.species.domain.model.Species
import ch.stenzel.tim.polleninfo.core.species.domain.repository.SpeciesRepository
import ch.stenzel.tim.polleninfo.core.station.domain.model.Station
import ch.stenzel.tim.polleninfo.core.station.domain.repository.StationRepository
import kotlin.time.Clock
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/**
 * The Diary tab: the user's answers and the daily pollen levels at a station over a period ending
 * today. Today has no pollen levels yet (its daily mean exists once the day is over), so its pollen
 * is a gap, but today's answer is drawn.
 *
 * Opens on the stored home station (the first listed station if it is no longer listed) over
 * [HistoryRange.MONTH], with every pollen type checked. The home station is **read**, once, and
 * never written: choosing another station here must not change what Home shows.
 *
 * The chosen station, range and checked types are fields of this ViewModel, not only of `Content`:
 * a failed load is [DiaryUiState.Error], and its Retry resumes all three. Nothing is persisted — the
 * choices live as long as the ViewModel, which survives tab switches but not an app restart.
 *
 * Choosing another station or range keeps the current graph on screen, with `isLoading`, until the
 * new history arrives. Toggling a pollen type only changes `checked`; it never reloads.
 *
 * The station list and the pollen types are fetched on the first load and kept; a Retry fetches
 * only what has not arrived yet.
 *
 * The answers come from the account: every history load — first open, Retry, another station or
 * range — asks for the history and for the answers of the same days at once, the window computed as
 * the backend computes the history's ([historyWindow]). Either failing is [DiaryUiState.Error], so
 * a missing feeling line is never mistaken for "no answers"; a `401` returns to the gate. "Today" is
 * [swissToday] of [clock].
 *
 * Between loads, an answer recorded elsewhere (Home's question) arrives through
 * [DiaryRepository.recorded] and joins the shown chart at once, with no request and no `isLoading`,
 * when its date is inside the shown history and not among the entries yet. While a load runs
 * (`Loading`, or `Content` with `isLoading`) the state is left as it is and the answer is kept for
 * that load's result, since its answers request may have returned before the answer was given; a
 * later load asks the answers up to today and brings it itself, so `Error` and `SignedOut` ignore
 * it. An answer for a day after the window (the screen stayed open over midnight) is ignored until
 * the next load.
 *
 * The diary needs an account. While nobody is logged in the state is [DiaryUiState.SignedOut] and
 * nothing is fetched; a session appearing — the user logged in or registered from the gate — starts
 * the load above, and a session ending returns to the gate.
 */
class DiaryViewModel(
    private val selectedStationRepository: SelectedStationRepository,
    private val stationRepository: StationRepository,
    private val speciesRepository: SpeciesRepository,
    private val stationHistoryRepository: StationHistoryRepository,
    private val diaryRepository: DiaryRepository,
    private val sessionRepository: SessionRepository,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    private val _uiState = MutableStateFlow<DiaryUiState>(DiaryUiState.Loading)
    val uiState: StateFlow<DiaryUiState> = _uiState.asStateFlow()

    /** The chosen station; `null` until the stored home station has been read. */
    private var stationAbbr: String? = null

    /** The selected period. */
    private var range = HistoryRange.MONTH

    /** The checked pollen type ids; `null` until the types have arrived, then all of them. */
    private var checked: Set<String>? = null

    private var stations: List<Station>? = null
    private var species: List<Species>? = null

    /** Every load starts by cancelling this, so an older answer can never replace a newer one. */
    private var loadJob: Job? = null

    /** Answers recorded while [loadJob] runs, added to its result; cleared when a load starts. */
    private val recordedDuringLoad = mutableListOf<DiaryEntry>()

    /** Whether an account is logged in; nothing loads until it is. */
    private var signedIn = false

    init {
        viewModelScope.launch {
            diaryRepository.recorded.collect(::onRecorded)
        }
        viewModelScope.launch {
            sessionRepository.session.map { it != null }.distinctUntilChanged().collect { signedIn ->
                this@DiaryViewModel.signedIn = signedIn
                if (signedIn) {
                    load()
                } else {
                    loadJob?.cancel()
                    _uiState.value = DiaryUiState.SignedOut
                }
            }
        }
    }

    /** Leaves [DiaryUiState.Error] by loading the chosen station and range again. */
    fun retry() {
        if (signedIn) load()
    }

    /** Loads [range]'s history; the selected range again does nothing. */
    fun onRangeSelected(range: HistoryRange) {
        if (range == this.range) return
        this.range = range
        if (signedIn) load()
    }

    /** Loads the history of the station [abbr]; the station already chosen does nothing. */
    fun onStationSelected(abbr: String) {
        if (abbr == stationAbbr) return
        stationAbbr = abbr
        if (signedIn) load()
    }

    /** Checks or unchecks one pollen type. Only changes what is drawn; nothing is requested. */
    fun onSpeciesToggled(id: String) {
        val current = checked ?: return
        val toggled = if (id in current) current - id else current + id
        checked = toggled
        val content = _uiState.value as? DiaryUiState.Content ?: return
        _uiState.value = content.copy(checked = toggled)
    }

    /**
     * An answer recorded elsewhere: added to the chart on screen if it belongs there and is not drawn
     * yet, kept for the running load's result, or ignored.
     */
    private fun onRecorded(entry: DiaryEntry) {
        val content = _uiState.value as? DiaryUiState.Content
        if (content != null && !content.isLoading) {
            _uiState.value = withEntries(content, content.entries + entry)
        } else if (loadJob?.isActive == true) {
            recordedDuringLoad += entry
        }
    }

    /**
     * [entries] and the answers recorded during the load on the days [content]'s history covers,
     * today included, one per day (the loaded one first), by date.
     */
    private fun withEntries(content: DiaryUiState.Content, entries: List<DiaryEntry>): DiaryUiState.Content {
        val window = content.history.from..content.history.until
        val merged = (entries + recordedDuringLoad).distinctBy { it.date }
        recordedDuringLoad.clear()
        return content.copy(entries = merged.filter { it.date in window }.sortedBy { it.date })
    }

    private fun load() {
        loadJob?.cancel()
        recordedDuringLoad.clear()
        val range = range
        val previous = _uiState.value as? DiaryUiState.Content
        _uiState.value = previous?.copy(stationAbbr = stationAbbr ?: previous.stationAbbr, range = range, isLoading = true)
            ?: DiaryUiState.Loading
        loadJob = viewModelScope.launch {
            val home = if (stationAbbr == null) {
                // Unreachable past the startup gate, as on Home; an error rather than a spinner.
                selectedStationRepository.selectedStation.first()
                    ?: return@launch fail(AppError.NoStationSelected)
            } else {
                null
            }

            val stationsRequest = if (stations == null) async { stationRepository.getStations() } else null
            val speciesRequest = if (species == null) async { speciesRepository.getSpecies() } else null
            stationsRequest?.await()?.let { result ->
                when (result) {
                    is Result.Success -> stations = result.data
                    is Result.Failure -> return@launch fail(result.exception.toAppError())
                }
            }
            speciesRequest?.await()?.let { result ->
                when (result) {
                    is Result.Success -> species = result.data
                    is Result.Failure -> return@launch fail(result.exception.toAppError())
                }
            }
            val stations = stations.orEmpty()
            val species = species.orEmpty()
            val checked = checked ?: species.map { it.id }.toSet().also { checked = it }

            val abbr = stationAbbr
                ?: (stations.firstOrNull { it.abbr == home?.abbr } ?: stations.firstOrNull())?.abbr
                    ?.also { stationAbbr = it }
                ?: return@launch fail(AppError.NoStations)

            val window = historyWindow(range, swissToday(clock))
            val historyRequest = async { stationHistoryRepository.history(abbr, range) }
            val entriesRequest = async { diaryRepository.entries(window.start, window.endInclusive) }
            val history = when (val result = historyRequest.await()) {
                is Result.Success -> result.data
                is Result.Failure -> return@launch fail(result.exception.toAppError())
            }
            val entries = when (val result = entriesRequest.await()) {
                is Result.Success -> result.data
                is Result.Failure -> return@launch if (result.exception is SignedOutException) {
                    signedOut()
                } else {
                    fail(result.exception.toSessionAppError())
                }
            }
            _uiState.value = withEntries(
                DiaryUiState.Content(
                    stations = stations,
                    stationAbbr = abbr,
                    range = range,
                    historyRange = range,
                    history = history,
                    species = species,
                    checked = checked,
                ),
                entries,
            )
        }
    }

    /**
     * The backend refused the session. The repository has forgotten it, and the session flow takes
     * the screen back to the gate; if a newer login replaced it meanwhile, that one is loaded.
     */
    private suspend fun signedOut() {
        if (sessionRepository.session.first() == null) {
            _uiState.value = DiaryUiState.SignedOut
        } else {
            load()
        }
    }

    private fun fail(error: AppError) {
        _uiState.value = DiaryUiState.Error(error)
    }
}

/**
 * The days a [range] history covers when [today] is the Swiss date: [HistoryRange.days] days ending
 * today — the backend's own window, so the answers asked for are those of the days the history
 * brings.
 */
internal fun historyWindow(range: HistoryRange, today: LocalDate): ClosedRange<LocalDate> =
    today.minus(DatePeriod(days = range.days - 1))..today
