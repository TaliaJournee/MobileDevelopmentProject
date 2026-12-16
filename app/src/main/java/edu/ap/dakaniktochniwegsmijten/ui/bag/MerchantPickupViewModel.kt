package edu.ap.dakaniktochniwegsmijten.ui.bag

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.ap.dakaniktochniwegsmijten.data.reservation.MerchantReservation
import edu.ap.dakaniktochniwegsmijten.data.reservation.ReservationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MerchantPickupError {
    LOAD_FAILED,
    INVALID_CODE,
    INCORRECT_CODE,
    RESERVATION_UNAVAILABLE,
    COLLECTION_FAILED
}

data class MerchantPickupUiState(
    val reservations: List<MerchantReservation> = emptyList(),
    val isLoading: Boolean = true,
    val selectedReservationId: String? = null,
    val pickupCode: String = "",
    val isSubmitting: Boolean = false,
    val collectionSucceeded: Boolean = false,
    val error: MerchantPickupError? = null
)

class MerchantPickupViewModel(
    private val storeId: String,
    private val bagId: String,
    private val repository: ReservationRepository = ReservationRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(MerchantPickupUiState())
    val uiState: StateFlow<MerchantPickupUiState> = _uiState.asStateFlow()

    private var observationJob: Job? = null

    init {
        observeReservations()
    }

    private fun observeReservations() {
        observationJob?.cancel()

        _uiState.update {
            it.copy(
                isLoading = true,
                error = null
            )
        }

        observationJob = viewModelScope.launch {
            try {
                repository.observeMerchantReservations(storeId, bagId)
                    .collect { reservations ->
                        _uiState.update {
                            it.copy(
                                reservations = reservations,
                                isLoading = false,
                                error = if (
                                    it.error == MerchantPickupError.LOAD_FAILED
                                ) null else it.error
                            )
                        }
                    }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = MerchantPickupError.LOAD_FAILED
                    )
                }
            }
        }
    }

    fun retryLoading() {
        if (_uiState.value.isSubmitting) return

        observeReservations()
    }

    fun selectReservation(reservationId: String) {
        val state = _uiState.value

        if (state.isSubmitting) return

        val reservation = state.reservations.find {
            it.id == reservationId && it.status == "reserved"
        }

        if (reservation == null) {
            _uiState.update {
                it.copy(
                    error = MerchantPickupError.RESERVATION_UNAVAILABLE
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                selectedReservationId = reservationId,
                pickupCode = "",
                collectionSucceeded = false,
                error = null
            )
        }
    }

    fun dismissSelection() {
        if (_uiState.value.isSubmitting) return

        _uiState.update {
            it.copy(
                selectedReservationId = null,
                pickupCode = "",
                error = null
            )
        }
    }

    fun updatePickupCode(value: String) {
        if (_uiState.value.isSubmitting) return

        _uiState.update {
            it.copy(
                pickupCode = value.uppercase(),
                error = null
            )
        }
    }

    fun confirmPickup() {
        val state = _uiState.value

        if (state.isSubmitting) return

        val reservationId = state.selectedReservationId ?: return
        val normalizedCode = state.pickupCode.trim().uppercase()

        if (normalizedCode.length != 6) {
            _uiState.update {
                it.copy(error = MerchantPickupError.INVALID_CODE)
            }
            return
        }

        _uiState.update {
            it.copy(
                isSubmitting = true,
                collectionSucceeded = false,
                error = null
            )
        }

        viewModelScope.launch {
            try {
                repository.collectReservation(
                    reservationId = reservationId,
                    storeId = storeId,
                    bagId = bagId,
                    pickupCode = normalizedCode
                )

                _uiState.update {
                    it.copy(
                        selectedReservationId = null,
                        pickupCode = "",
                        isSubmitting = false,
                        collectionSucceeded = true,
                        error = null
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                val error = when (exception.message) {
                    "Incorrect pickup code." ->
                        MerchantPickupError.INCORRECT_CODE

                    "Reservation was not found.",
                    "Reservation belongs to another store.",
                    "Reservation belongs to another bag.",
                    "Reservation is no longer active." ->
                        MerchantPickupError.RESERVATION_UNAVAILABLE

                    else ->
                        MerchantPickupError.COLLECTION_FAILED
                }

                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        error = error
                    )
                }
            }
        }
    }

    fun dismissSuccess() {
        _uiState.update {
            it.copy(collectionSucceeded = false)
        }
    }
}