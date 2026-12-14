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
import edu.ap.dakaniktochniwegsmijten.data.store.MerchantStore
import edu.ap.dakaniktochniwegsmijten.data.auth.AuthRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow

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

sealed interface ReservationUiState {
    data object Idle : ReservationUiState
    data class Submitting(val bagId: String) : ReservationUiState
    data class Success(
        val bagId: String,
        val reservationId: String,
        val pickupCode: String
    ) : ReservationUiState
    data class Failed(val bagId: String) : ReservationUiState
}

class DiscoverViewModel(application: Application) : AndroidViewModel(application) {

    private val geocodingRepository = GeocodingRepository(
        AppDatabase.getInstance(application).cachedAddressDao()
    )
    private var lookupJob: Job? = null

    private val _uiState = MutableStateFlow(DiscoverUiState())
    val uiState: StateFlow<DiscoverUiState> = _uiState.asStateFlow()
    private val bagRepository = BagRepository()
    private val authRepository = AuthRepository()
    private val _reservationUiState = MutableStateFlow<ReservationUiState>(ReservationUiState.Idle)
    val reservationUiState: StateFlow<ReservationUiState> = _reservationUiState.asStateFlow()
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
        .flatMapLatest { storeIds ->
            if (storeIds.isEmpty()) {
                flowOf(emptyMap<String, MerchantStore>())
            } else {
                flow {
                    val stores = mutableMapOf<String, MerchantStore>()
                    val pendingStoreIds = storeIds.toMutableSet()

                    while (pendingStoreIds.isNotEmpty()) {
                        for (storeId in pendingStoreIds.toList()) {
                            try {
                                val store = storeRepository.getStore(storeId)

                                if (store != null) {
                                    stores[storeId] = store
                                }

                                pendingStoreIds.remove(storeId)
                            } catch (error: CancellationException) {
                                throw error
                            } catch (_: Exception) {
                                // Retry failed store requests on the next attempt.
                            }
                        }

                        emit(stores.toMap())

                        if (pendingStoreIds.isNotEmpty()) {
                            delay(5_000)
                        }
                    }
                }
            }
        }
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

    fun reserveBag(bagId: String, quantity: Int) {
        if (_reservationUiState.value is ReservationUiState.Submitting) return

        _reservationUiState.value = ReservationUiState.Submitting(bagId)

        viewModelScope.launch {
            try {
                val customerId = checkNotNull(authRepository.observeUserId().first()) {
                    "A signed-in customer is required."
                }
                val confirmation = bagRepository.reserveBag(bagId, customerId, quantity)
                _reservationUiState.value = ReservationUiState.Success(
                    bagId = bagId,
                    reservationId = confirmation.reservationId,
                    pickupCode = confirmation.pickupCode
                )
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _reservationUiState.value = ReservationUiState.Failed(bagId)
            }
        }
    }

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