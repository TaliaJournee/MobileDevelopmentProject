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
import edu.ap.dakaniktochniwegsmijten.data.bag.BagRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import org.osmdroid.util.GeoPoint
import edu.ap.dakaniktochniwegsmijten.data.store.StoreRepository
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapLatest
import edu.ap.dakaniktochniwegsmijten.data.store.MerchantStore

data class DiscoverUiState(
    val municipality: String? = null,
    val isLookingUpMunicipality: Boolean = false,
    val municipalityUnavailable: Boolean = false
)

data class NearbyBagsUiState(
    val bags: List<NearbyBag> = emptyList(),
    val isLoading: Boolean = false,
    val loadFailed: Boolean = false
)

class DiscoverViewModel(application: Application) : AndroidViewModel(application) {

    private val geocodingRepository = GeocodingRepository(
        AppDatabase.getInstance(application).cachedAddressDao()
    )
    private var lookupJob: Job? = null

    private val _uiState = MutableStateFlow(DiscoverUiState())
    val uiState: StateFlow<DiscoverUiState> = _uiState.asStateFlow()
    private val bagRepository = BagRepository()
    private val storeRepository = StoreRepository()
    private val selectedPin = MutableStateFlow<Pair<Double, Double>?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val nearbyBagsUiState: StateFlow<NearbyBagsUiState> = selectedPin
        .flatMapLatest { pin ->
            if (pin == null) {
                flowOf(NearbyBagsUiState())
            } else {
                val customerLocation = GeoPoint(pin.first, pin.second)

                bagRepository.observeActiveBagsWithStock()
                    .flatMapLatest { bags ->
                        observeNearbyBagsUntilExpiry(bags, customerLocation)
                    }
                    .map { nearbyBags -> NearbyBagsUiState(bags = nearbyBags) }
                    .onStart { emit(NearbyBagsUiState(isLoading = true)) }
                    .catch { emit(NearbyBagsUiState(loadFailed = true)) }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(replayExpirationMillis = 0),
            initialValue = NearbyBagsUiState()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val storesById: StateFlow<Map<String, MerchantStore>> = nearbyBagsUiState
        .map { state -> state.bags.map { it.bag.storeId }.toSet() }
        .distinctUntilChanged()
        .mapLatest { storeIds ->
            buildMap<String, MerchantStore> {
                for (storeId in storeIds) {
                    val store = storeRepository.getStore(storeId)
                    if (store != null) {
                        put(storeId, store)
                    }
                }
            }
        }
        .catch { emit(emptyMap()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(replayExpirationMillis = 0),
            initialValue = emptyMap()
        )

    val storeCategories: StateFlow<Map<String, String>> = storesById
        .map { stores -> stores.mapValues { it.value.category } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(replayExpirationMillis = 0),
            initialValue = emptyMap()
        )

    fun onLocationSelected(latitude: Double?, longitude: Double?) {
        selectedPin.value = if (latitude != null && longitude != null) {
            latitude to longitude
        } else {
            null
        }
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