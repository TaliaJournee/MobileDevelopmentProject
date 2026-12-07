package edu.ap.dakaniktochniwegsmijten.ui.discover

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import edu.ap.dakaniktochniwegsmijten.data.geocoding.GeocodingRepository
import edu.ap.dakaniktochniwegsmijten.data.local.AppDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DiscoverUiState(
    val municipality: String? = null,
    val isLookingUpMunicipality: Boolean = false,
    val municipalityUnavailable: Boolean = false
)

class DiscoverViewModel(application: Application) : AndroidViewModel(application) {

    private val geocodingRepository = GeocodingRepository(
        AppDatabase.getInstance(application).cachedAddressDao()
    )
    private var lookupJob: Job? = null

    private val _uiState = MutableStateFlow(DiscoverUiState())
    val uiState: StateFlow<DiscoverUiState> = _uiState.asStateFlow()

    fun onLocationSelected(latitude: Double?, longitude: Double?) {
        lookupJob?.cancel()

        if (latitude == null || longitude == null) {
            _uiState.value = DiscoverUiState()
            return
        }

        _uiState.value = DiscoverUiState(isLookingUpMunicipality = true)
        lookupJob = viewModelScope.launch {
            val municipality = try {
                geocodingRepository.findMunicipality(latitude, longitude)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                null
            }

            _uiState.value = DiscoverUiState(
                municipality = municipality,
                municipalityUnavailable = municipality == null
            )
        }
    }
}