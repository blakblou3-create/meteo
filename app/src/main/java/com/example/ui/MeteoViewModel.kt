package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.MeteoDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.local.UserPreferences
import com.example.data.location.LocationHelper
import com.example.data.repository.MeteoRepository
import com.example.domain.SavedSpot
import com.example.domain.SearchLocationResult
import com.example.domain.TempUnit
import com.example.domain.ThemePreference
import com.example.domain.WeatherSnapshot
import com.example.domain.WeatherUiState
import com.example.domain.WindUnit
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class MapInspectionState(
    val latitude: Double,
    val longitude: Double,
    val isLoading: Boolean = false,
    val snapshot: WeatherSnapshot? = null,
    val errorMessage: String? = null,
)

data class MeteoUiState(
    val weatherState: WeatherUiState = WeatherUiState.Loading,
    val preferences: UserPreferences = UserPreferences(),
    val savedSpots: List<SavedSpot> = emptyList(),
    val selectedHourIndex: Int = 0,
    val isRefreshing: Boolean = false,
    val isLocating: Boolean = false,
    val searchQuery: String = "",
    val isSearching: Boolean = false,
    val searchResults: List<SearchLocationResult> = emptyList(),
    val searchError: String? = null,
    val mapInspection: MapInspectionState? = null,
)

@OptIn(FlowPreview::class)
class MeteoViewModel(application: Application) : AndroidViewModel(application) {

    private val database = MeteoDatabase.getInstance(application)
    private val repository = MeteoRepository(database.savedSpotDao())
    private val prefsRepo = PreferencesRepository(application)
    private val locationHelper = LocationHelper(application)

    private val _uiState = MutableStateFlow(MeteoUiState())
    val uiState: StateFlow<MeteoUiState> = _uiState.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>()
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val searchQueryFlow = MutableStateFlow("")

    init {
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                _uiState.update { it.copy(preferences = prefs) }
            }
        }
        viewModelScope.launch {
            repository.savedSpotsFlow.collect { spots ->
                _uiState.update { it.copy(savedSpots = spots) }
            }
        }
        viewModelScope.launch {
            searchQueryFlow
                .debounce(350)
                .distinctUntilChanged()
                .collect { query ->
                    performSearch(query)
                }
        }
        initializeAndLoad()
    }

    private fun initializeAndLoad() {
        viewModelScope.launch {
            val defaultId = repository.ensureDefaultSpots()
            val savedPrefs = prefsRepo.preferencesFlow.first()
            val resolvedSpot = repository.getSpotById(savedPrefs.activeSpotId)
            val targetId = resolvedSpot?.id ?: defaultId
            if (targetId != savedPrefs.activeSpotId) {
                prefsRepo.setActiveSpotId(targetId)
            }
            loadWeatherForSpot(targetId)
        }
    }

    fun selectSpot(spotId: Long) {
        viewModelScope.launch {
            prefsRepo.setActiveSpotId(spotId)
            _uiState.update { it.copy(selectedHourIndex = 0, mapInspection = null) }
            loadWeatherForSpot(spotId)
        }
    }

    fun refreshCurrentSpot() {
        val spotId = _uiState.value.preferences.activeSpotId
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            val result = repository.fetchWeather(spotId, forceNetwork = true)
            result.fold(
                onSuccess = { snapshot ->
                    _uiState.update {
                        it.copy(
                            weatherState = WeatherUiState.Success(snapshot),
                            isRefreshing = false,
                        )
                    }
                    if (snapshot.isFromOfflineCache) {
                        _snackbarEvents.emit("Mode hors ligne : données en cache affichées.")
                    }
                },
                onFailure = {
                    _uiState.update { it.copy(isRefreshing = false) }
                    _snackbarEvents.emit("Impossible d'actualiser les données météo.")
                },
            )
        }
    }

    private suspend fun loadWeatherForSpot(spotId: Long) {
        val cached = repository.getCachedSnapshot(spotId)
        if (cached != null) {
            _uiState.update { it.copy(weatherState = WeatherUiState.Success(cached)) }
        } else {
            _uiState.update { it.copy(weatherState = WeatherUiState.Loading) }
        }

        val result = repository.fetchWeather(spotId, forceNetwork = true)
        result.fold(
            onSuccess = { snapshot ->
                _uiState.update {
                    it.copy(
                        weatherState = WeatherUiState.Success(snapshot),
                        isRefreshing = false,
                    )
                }
            },
            onFailure = { err ->
                _uiState.update {
                    it.copy(
                        weatherState = WeatherUiState.Error(
                            message = err.localizedMessage ?: "Erreur réseau",
                            cachedSnapshot = cached,
                        ),
                        isRefreshing = false,
                    )
                }
            },
        )
    }

    fun inspectMapCoordinates(latitude: Double, longitude: Double) {
        viewModelScope.launch {
            val label = String.format(Locale.FRENCH, "Point %.2f°, %.2f°", latitude, longitude)
            _uiState.update {
                it.copy(
                    mapInspection = MapInspectionState(
                        latitude = latitude,
                        longitude = longitude,
                        isLoading = true,
                    ),
                )
            }
            val result = repository.fetchWeatherAtCoordinates(latitude, longitude, label)
            result.fold(
                onSuccess = { snapshot ->
                    _uiState.update {
                        it.copy(
                            mapInspection = MapInspectionState(
                                latitude = latitude,
                                longitude = longitude,
                                isLoading = false,
                                snapshot = snapshot,
                            ),
                        )
                    }
                },
                onFailure = {
                    _uiState.update {
                        it.copy(
                            mapInspection = MapInspectionState(
                                latitude = latitude,
                                longitude = longitude,
                                isLoading = false,
                                errorMessage = "Impossible de charger la météo pour ce point.",
                            ),
                        )
                    }
                },
            )
        }
    }

    fun clearMapInspection() {
        _uiState.update { it.copy(mapInspection = null) }
    }

    fun saveInspectedMapSpot(onComplete: () -> Unit = {}) {
        val inspection = _uiState.value.mapInspection ?: return
        val label = inspection.snapshot?.spot?.name
            ?: String.format(Locale.FRENCH, "Spot %.2f°, %.2f°", inspection.latitude, inspection.longitude)
        viewModelScope.launch {
            val id = repository.addCoordinatesAsSpot(label, inspection.latitude, inspection.longitude)
            prefsRepo.setActiveSpotId(id)
            _uiState.update { it.copy(mapInspection = null, selectedHourIndex = 0) }
            loadWeatherForSpot(id)
            _snackbarEvents.emit("Spot enregistré : $label")
            onComplete()
        }
    }

    fun selectHourIndex(index: Int) {
        _uiState.update { it.copy(selectedHourIndex = index) }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update {
            it.copy(
                searchQuery = query,
                searchError = null,
                isSearching = query.trim().length >= 2,
            )
        }
        searchQueryFlow.value = query
    }

    private suspend fun performSearch(query: String) {
        if (query.trim().length < 2) {
            _uiState.update {
                it.copy(isSearching = false, searchResults = emptyList(), searchError = null)
            }
            return
        }
        val result = repository.searchLocations(query)
        result.fold(
            onSuccess = { list ->
                _uiState.update {
                    it.copy(isSearching = false, searchResults = list, searchError = null)
                }
            },
            onFailure = {
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        searchResults = emptyList(),
                        searchError = "Recherche impossible hors connexion.",
                    )
                }
            },
        )
    }

    fun addAndSelectSearchResult(result: SearchLocationResult, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val newId = repository.addSpot(result)
            prefsRepo.setActiveSpotId(newId)
            _uiState.update {
                it.copy(searchQuery = "", searchResults = emptyList(), selectedHourIndex = 0)
            }
            searchQueryFlow.value = ""
            loadWeatherForSpot(newId)
            onComplete()
        }
    }

    fun deleteSpot(spotId: Long) {
        viewModelScope.launch {
            if (_uiState.value.savedSpots.size <= 1) {
                _snackbarEvents.emit("Conservez au moins un spot actif.")
                return@launch
            }
            val wasActive = _uiState.value.preferences.activeSpotId == spotId
            val fallbackId = repository.deleteSpot(spotId)
            if (wasActive && fallbackId != null) {
                prefsRepo.setActiveSpotId(fallbackId)
                loadWeatherForSpot(fallbackId)
            }
        }
    }

    fun hasLocationPermission(): Boolean = locationHelper.hasLocationPermission()

    fun fetchCurrentGpsLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLocating = true) }
            val resolved = locationHelper.getCurrentLocation()
            if (resolved == null) {
                _uiState.update { it.copy(isLocating = false) }
                _snackbarEvents.emit("Position GPS indisponible pour le moment.")
                return@launch
            }
            val spotId = repository.upsertCurrentLocationSpot(resolved)
            prefsRepo.setActiveSpotId(spotId)
            _uiState.update { it.copy(isLocating = false, selectedHourIndex = 0) }
            loadWeatherForSpot(spotId)
            _snackbarEvents.emit("Position mise à jour : ${resolved.name}")
        }
    }

    fun onLocationPermissionDenied() {
        viewModelScope.launch {
            _snackbarEvents.emit("Permission de localisation refusée. Recherchez un spot manuellement.")
        }
    }

    fun setWindUnit(unit: WindUnit) {
        viewModelScope.launch { prefsRepo.setWindUnit(unit) }
    }

    fun setTempUnit(unit: TempUnit) {
        viewModelScope.launch { prefsRepo.setTempUnit(unit) }
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch { prefsRepo.setThemePreference(theme) }
    }
}
