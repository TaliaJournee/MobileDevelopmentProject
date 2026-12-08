package edu.ap.dakaniktochniwegsmijten.ui.orders

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import edu.ap.dakaniktochniwegsmijten.data.auth.AuthRepository
import edu.ap.dakaniktochniwegsmijten.data.local.AppDatabase
import edu.ap.dakaniktochniwegsmijten.data.reservation.CachedReservation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import edu.ap.dakaniktochniwegsmijten.data.reservation.ReservationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class OrdersUiState(
    val orders: List<CachedReservation> = emptyList(),
    val isLoading: Boolean = false,
    val loadFailed: Boolean = false,
    val syncFailed: Boolean = false
)

class OrdersViewModel(application: Application) : AndroidViewModel(application) {
    private val authRepository = AuthRepository()
    private val reservationRepository = ReservationRepository()
    private val reservationDao = AppDatabase.getInstance(application).cachedReservationDao()

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<OrdersUiState> = authRepository.observeUserId()
        .flatMapLatest { customerId ->
            if (customerId == null) {
                flowOf(OrdersUiState())
            } else {
                val localState = reservationDao.observeForCustomer(customerId)
                    .map { orders -> OrdersUiState(orders = orders) }
                    .onStart { emit(OrdersUiState(isLoading = true)) }
                    .catch { emit(OrdersUiState(loadFailed = true)) }
                combine(localState, observeSyncFailures(customerId)) { state, syncFailed ->
                    state.copy(syncFailed = syncFailed)
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(replayExpirationMillis = 0),
            initialValue = OrdersUiState(isLoading = true)
        )
    private fun observeSyncFailures(customerId: String): Flow<Boolean> =
        reservationRepository.observeCustomerReservations(customerId)
            .map { reservations ->
                var syncFailed = false

                for (reservation in reservations) {
                    try {
                        reservationRepository.syncReservation(reservation, reservationDao)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        syncFailed = true
                    }
                }

                syncFailed
            }
            .onStart { emit(false) }
            .catch { emit(true) }
}