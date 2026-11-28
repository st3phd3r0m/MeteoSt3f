package com.example.meteost3f.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.meteost3f.data.FavoritesStore
import com.example.meteost3f.data.LastLocation
import com.example.meteost3f.data.WeatherRepository
import com.example.meteost3f.data.fetchCurrentLocation
import com.example.meteost3f.data.isSamePlace
import com.example.meteost3f.data.model.GeocodingResult
import com.example.meteost3f.data.model.toLocation
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val MIN_QUERY_LENGTH = 2
private const val DEBOUNCE_MILLIS = 300L

@OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class FavoritesViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = WeatherRepository(application)
    private val store = FavoritesStore(application)

    private val _favorites = MutableStateFlow(store.load())
    val favorites: StateFlow<List<LastLocation>> = _favorites.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _isLocating = MutableStateFlow(false)
    val isLocating: StateFlow<Boolean> = _isLocating.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val suggestions: StateFlow<List<GeocodingResult>> = _query
        .map { it.trim() }
        .distinctUntilChanged()
        .debounce(DEBOUNCE_MILLIS)
        .mapLatest { query ->
            if (query.length < MIN_QUERY_LENGTH) emptyList()
            else runCatching { repository.findCity(query) }.getOrDefault(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onQueryChange(query: String) {
        _query.value = query
        _message.value = null
    }

    fun onSuggestionSelected(result: GeocodingResult) {
        add(result.toLocation())
        _query.value = ""
    }

    fun addCurrentLocation() {
        viewModelScope.launch {
            _isLocating.value = true
            _message.value = null
            val location = fetchCurrentLocation(getApplication())
            if (location == null) {
                _message.value = "Position indisponible. Vérifiez que la localisation est activée."
            } else {
                val label = runCatching { repository.reverseGeocode(location.latitude, location.longitude) }
                    .getOrNull() ?: "Ma position"
                add(LastLocation(label, location.latitude, location.longitude))
            }
            _isLocating.value = false
        }
    }

    fun remove(location: LastLocation) = update(_favorites.value - location)

    private fun add(location: LastLocation) {
        if (_favorites.value.any { it.isSamePlace(location) }) {
            _message.value = "${location.label} est déjà dans vos favoris."
            return
        }
        update(_favorites.value + location)
    }

    private fun update(favorites: List<LastLocation>) {
        _favorites.value = favorites
        store.save(favorites)
    }
}
