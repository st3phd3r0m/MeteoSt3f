package com.example.meteost3f.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.meteost3f.data.LastLocation
import com.example.meteost3f.data.LastLocationStore
import com.example.meteost3f.data.WeatherRepository
import com.example.meteost3f.data.fetchCurrentLocation
import com.example.meteost3f.data.model.toLocation
import com.example.meteost3f.widget.showForecastInWidgets
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val DEFAULT_CITY = "Paris"

class WeatherViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = WeatherRepository(application)
    private val locationStore = LastLocationStore(application)

    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private var lastAction: () -> Unit = { searchCity(DEFAULT_CITY) }

    init {
        val saved = locationStore.load()
        if (saved != null) {
            lastAction = { loadSavedLocation(saved) }
            loadSavedLocation(saved)
        } else {
            searchCity(DEFAULT_CITY)
        }
    }

    private fun loadSavedLocation(saved: LastLocation) {
        viewModelScope.launch {
            _uiState.value = WeatherUiState.Loading
            loadForecast(saved.latitude, saved.longitude, saved.label)
        }
    }

    fun showLocation(location: LastLocation) {
        lastAction = { loadSavedLocation(location) }
        loadSavedLocation(location)
    }

    fun retry() = lastAction()

    fun useCurrentLocation() {
        lastAction = { useCurrentLocation() }
        viewModelScope.launch {
            _uiState.value = WeatherUiState.Loading
            val location = fetchCurrentLocation(getApplication())
            if (location == null) {
                _uiState.value = WeatherUiState.Error(
                    "Position indisponible. Vérifiez que la localisation est activée."
                )
                return@launch
            }
            val label = runCatching { repository.reverseGeocode(location.latitude, location.longitude) }
                .getOrNull() ?: "Ma position"
            loadForecast(location.latitude, location.longitude, label)
        }
    }

    private fun searchCity(query: String) {
        lastAction = { searchCity(query) }
        viewModelScope.launch {
            _uiState.value = WeatherUiState.Loading
            val city = runCatching { repository.findCity(query) }.getOrNull()?.firstOrNull()
            if (city == null) {
                _uiState.value = WeatherUiState.Error("Ville introuvable : $query")
                return@launch
            }
            val location = city.toLocation()
            loadForecast(location.latitude, location.longitude, location.label)
        }
    }

    private suspend fun loadForecast(latitude: Double, longitude: Double, label: String) {
        runCatching { repository.loadForecast(latitude, longitude) }
            .onSuccess { forecast ->
                val state = forecast.toUiState(label)
                _uiState.value = state
                locationStore.save(LastLocation(label, latitude, longitude))
                runCatching { showForecastInWidgets(getApplication(), forecast, state) }
            }
            .onFailure { _uiState.value = WeatherUiState.Error(it.message ?: "Erreur réseau") }
    }
}
