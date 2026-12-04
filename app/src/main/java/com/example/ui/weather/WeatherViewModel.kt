package com.example.ui.weather

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.WeatherDatabase
import com.example.data.model.CitySearchResult
import com.example.data.model.CityWeather
import com.example.data.remote.WeatherNetworkModule
import com.example.data.repository.WeatherRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WeatherUiState(
    val selectedCity: CityWeather? = null,
    val savedCities: List<CityWeather> = emptyList(),
    val isCelsius: Boolean = true,
    val isSearchActive: Boolean = false,
    val searchQuery: String = "",
    val searchResults: List<CitySearchResult> = emptyList(),
    val isSearching: Boolean = false,
    val searchError: String? = null,
    val isRefreshing: Boolean = false,
    val isOfflineFallback: Boolean = false,
    val statusError: String? = null,
)

private data class TransientUiState(
    val isSearchActive: Boolean = false,
    val searchQuery: String = "",
    val searchResults: List<CitySearchResult> = emptyList(),
    val isSearching: Boolean = false,
    val searchError: String? = null,
    val isRefreshing: Boolean = false,
    val isOfflineFallback: Boolean = false,
    val statusError: String? = null,
)

class WeatherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: WeatherRepository by lazy {
        val db = WeatherDatabase.getInstance(application)
        WeatherRepository(
            weatherDao = db.weatherDao(),
            forecastApi = WeatherNetworkModule.forecastApi,
            geocodingApi = WeatherNetworkModule.geocodingApi,
            openWeatherApi = WeatherNetworkModule.openWeatherApi,
            moshi = WeatherNetworkModule.moshi,
        )
    }

    private val transientState = MutableStateFlow(TransientUiState())
    private var searchJob: Job? = null

    val uiState: StateFlow<WeatherUiState> = combine(
        repository.selectedCity,
        repository.savedCities,
        repository.isCelsius,
        transientState,
    ) { selected, saved, isCelsius, transient ->
        WeatherUiState(
            selectedCity = selected,
            savedCities = saved,
            isCelsius = isCelsius,
            isSearchActive = transient.isSearchActive,
            searchQuery = transient.searchQuery,
            searchResults = transient.searchResults,
            isSearching = transient.isSearching,
            searchError = transient.searchError,
            isRefreshing = transient.isRefreshing,
            isOfflineFallback = transient.isOfflineFallback,
            statusError = transient.statusError,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WeatherUiState(isRefreshing = true),
    )

    val quickCities: List<CitySearchResult> = listOf(
        CitySearchResult(1172451L, "Lahore", "Pakistan", "Punjab", 31.55, 74.34),
        CitySearchResult(1174872L, "Karachi", "Pakistan", "Sindh", 24.86, 67.01),
        CitySearchResult(1176615L, "Islamabad", "Pakistan", "Islamabad", 33.72, 73.04),
        CitySearchResult(292223L, "Dubai", "United Arab Emirates", "Dubai", 25.20, 55.27),
        CitySearchResult(2643743L, "London", "United Kingdom", "England", 51.51, -0.13),
        CitySearchResult(1850147L, "Tokyo", "Japan", "Tokyo", 35.69, 139.69),
    )

    init {
        initializeWeather()
    }

    private fun initializeWeather() {
        viewModelScope.launch {
            val cached = repository.getSelectedCityOnce()
            if (cached != null) {
                refreshActiveCity(cached)
            } else if (!repository.hasCachedCities()) {
                selectCityFromSearch(quickCities.first())
            } else {
                transientState.update { it.copy(isRefreshing = false) }
            }
        }
    }

    fun onToggleSearch(active: Boolean) {
        transientState.update {
            it.copy(
                isSearchActive = active,
                searchQuery = if (active) it.searchQuery else "",
                searchResults = if (active) it.searchResults else emptyList(),
                searchError = if (active) it.searchError else null,
            )
        }
    }

    fun onSearchQueryChanged(query: String) {
        transientState.update {
            it.copy(
                searchQuery = query,
                searchError = null,
                isSearching = query.trim().length >= 2,
            )
        }
        searchJob?.cancel()
        if (query.trim().length < 2) {
            transientState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(320L)
            repository.searchCities(query)
                .onSuccess { results ->
                    transientState.update {
                        it.copy(
                            searchResults = results,
                            isSearching = false,
                            searchError = null,
                        )
                    }
                }
                .onFailure {
                    transientState.update {
                        it.copy(
                            searchResults = emptyList(),
                            isSearching = false,
                            searchError = "search_failed",
                        )
                    }
                }
        }
    }

    fun selectCityFromSearch(city: CitySearchResult) {
        viewModelScope.launch {
            transientState.update {
                it.copy(
                    isSearchActive = false,
                    searchQuery = "",
                    searchResults = emptyList(),
                    isRefreshing = true,
                    statusError = null,
                )
            }
            repository.fetchAndCacheCityWeather(city)
                .onSuccess {
                    transientState.update {
                        it.copy(
                            isRefreshing = false,
                            isOfflineFallback = false,
                            statusError = null,
                        )
                    }
                }
                .onFailure { err ->
                    transientState.update {
                        it.copy(
                            isRefreshing = false,
                            isOfflineFallback = repository.hasCachedCities(),
                            statusError = err.localizedMessage ?: "Unable to fetch weather",
                        )
                    }
                }
        }
    }

    fun selectSavedCity(city: CityWeather) {
        viewModelScope.launch {
            repository.selectSavedCity(city.cityKey)
            val ageMillis = System.currentTimeMillis() - city.lastUpdatedMillis
            if (ageMillis > 10 * 60 * 1000L) {
                refreshActiveCity(city)
            } else {
                transientState.update {
                    it.copy(isOfflineFallback = false, statusError = null)
                }
            }
        }
    }

    fun deleteSavedCity(cityKey: String) {
        viewModelScope.launch {
            repository.deleteSavedCity(cityKey)
        }
    }

    fun refreshCurrentCity() {
        val current = uiState.value.selectedCity ?: return
        viewModelScope.launch {
            refreshActiveCity(current)
        }
    }

    fun toggleTemperatureUnit() {
        val next = !uiState.value.isCelsius
        viewModelScope.launch {
            repository.setCelsius(next)
        }
    }

    private suspend fun refreshActiveCity(city: CityWeather) {
        transientState.update { it.copy(isRefreshing = true, statusError = null) }
        repository.refreshCity(city)
            .onSuccess {
                transientState.update {
                    it.copy(
                        isRefreshing = false,
                        isOfflineFallback = false,
                        statusError = null,
                    )
                }
            }
            .onFailure {
                transientState.update {
                    it.copy(
                        isRefreshing = false,
                        isOfflineFallback = true,
                        statusError = null,
                    )
                }
            }
    }
}
