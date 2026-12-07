package fr.prlive.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.prlive.shared.data.isSourceLimitReached
import fr.prlive.shared.data.sortParks
import fr.prlive.shared.data.withLines
import fr.prlive.shared.geo.GeoPoint
import fr.prlive.shared.geo.distanceTo
import fr.prlive.shared.geo.location
import fr.prlive.shared.model.City
import fr.prlive.shared.model.ParkLines
import fr.prlive.shared.model.ParkRelay
import fr.prlive.shared.model.ParkSnapshot
import fr.prlive.shared.util.resultNonCancellation
import fr.prlive.ui.platform.PlatformServices
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ParkItem(
    val park: ParkRelay,
    val isFavorite: Boolean,
    val distanceMeters: Double?,
)

data class ParkListState(
    val city: City? = null,
    val favorites: List<ParkItem> = emptyList(),
    val others: List<ParkItem> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isUserRefreshing: Boolean = false,
    val lastUpdateMs: Long? = null,
    val refreshFailed: Boolean = false,
    /** The last refresh failed because the data source's request limit is reached. */
    val sourceLimitReached: Boolean = false,
    val hasLocation: Boolean = false,
    val showLocationPrompt: Boolean = false,
)

enum class UserMessage { LocationDenied, LocationUnavailable }

class ParkListViewModel(private val services: PlatformServices) : ViewModel() {

    private val local = services.localStore
    private val repository = services.repository

    private var city: City? = local.city.value
    private var snapshot: ParkSnapshot? = city?.let(repository::cached)
    private var userLocation: GeoPoint? = null
    private var autoRefreshJob: Job? = null

    private val _state = MutableStateFlow(ParkListState())
    val state: StateFlow<ParkListState> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<UserMessage>(extraBufferCapacity = 1)
    val messages: SharedFlow<UserMessage> = _messages.asSharedFlow()

    init {
        _state.update {
            it.copy(
                city = city,
                isLoading = snapshot == null,
                showLocationPrompt = !services.location.hasPermission() && !local.locationPromptDismissed,
            )
        }
        if (services.location.hasPermission()) {
            userLocation = local.lastLocation
            viewModelScope.launch { locate(showErrors = false) }
        }
        publish()
        viewModelScope.launch {
            repository.parkLines.filterNotNull().collect(::mergeLines)
        }
        viewModelScope.launch {
            local.city.drop(1).collect(::onCityChanged)
        }
    }

    /** Shows the stored data of the new city, then refreshes it if the list is visible. */
    private fun onCityChanged(newCity: City?) {
        if (newCity == city) return
        city = newCity
        snapshot = newCity?.let(repository::cached)
        _state.update {
            it.copy(
                city = newCity,
                isLoading = snapshot == null,
                refreshFailed = false,
                sourceLimitReached = false,
                isRefreshing = false,
                isUserRefreshing = false,
            )
        }
        publish()
        if (autoRefreshJob != null) onStart()
    }

    /** Adds lines that finished downloading after the last refresh of the current city. */
    private fun mergeLines(lines: ParkLines) {
        if (lines.cityId != city?.id) return
        val current = snapshot ?: return
        val merged = current.copy(parks = current.parks.map { it.withLines(lines) })
        if (merged != current) {
            snapshot = merged
            publish()
        }
    }

    /** Starts refreshing every minute while the screen is visible. */
    fun onStart() {
        autoRefreshJob?.cancel()
        autoRefreshJob = viewModelScope.launch {
            while (isActive) {
                refreshNow()
                delay(AUTO_REFRESH_MS)
            }
        }
    }

    fun onStop() {
        autoRefreshJob?.cancel()
        autoRefreshJob = null
    }

    /** Refresh requested by the user (pull-to-refresh or button). */
    fun refresh() {
        _state.update { it.copy(isUserRefreshing = true) }
        viewModelScope.launch { refreshNow() }
    }

    private suspend fun refreshNow() {
        val city = city ?: return
        if (_state.value.isRefreshing) return
        _state.update { it.copy(isRefreshing = true) }
        val result = resultNonCancellation { repository.refresh(city) }
        if (city != this.city) return
        val fresh = result.getOrNull()
        val changed = fresh != null && fresh.parks != snapshot?.parks
        if (fresh != null) snapshot = fresh
        _state.update {
            it.copy(
                isRefreshing = false,
                isUserRefreshing = false,
                isLoading = false,
                refreshFailed = fresh == null,
                sourceLimitReached = result.exceptionOrNull()?.isSourceLimitReached() == true,
            )
        }
        publish()
        if (changed) services.onDataChanged()
    }

    fun toggleFavorite(id: String) {
        local.toggleFavorite(id)
        publish()
        services.onDataChanged()
    }

    fun requestLocation() {
        viewModelScope.launch {
            local.locationPromptDismissed = true
            _state.update { it.copy(showLocationPrompt = false) }
            if (services.location.requestPermission()) {
                locate(showErrors = true)
            } else {
                _messages.tryEmit(UserMessage.LocationDenied)
            }
        }
    }

    fun dismissLocationPrompt() {
        local.locationPromptDismissed = true
        _state.update { it.copy(showLocationPrompt = false) }
    }

    private suspend fun locate(showErrors: Boolean) {
        val position = services.location.currentLocation()
        if (position == null) {
            if (showErrors) _messages.tryEmit(UserMessage.LocationUnavailable)
            return
        }
        userLocation = position
        local.lastLocation = position
        publish()
        services.onDataChanged()
    }

    private fun publish() {
        val parks = snapshot?.parks.orEmpty()
        val favorites = local.favorites.value
        val from = userLocation
        val items = sortParks(parks, favorites, from).map { park ->
            ParkItem(park, park.id in favorites, from?.let { park.location.distanceTo(it) })
        }
        _state.update { state ->
            state.copy(
                favorites = items.filter { it.isFavorite },
                others = items.filterNot { it.isFavorite },
                lastUpdateMs = snapshot?.fetchedAtEpochMs,
                hasLocation = from != null,
                isLoading = state.isLoading && snapshot == null,
            )
        }
    }

    private companion object {
        const val AUTO_REFRESH_MS = 60_000L
    }
}
