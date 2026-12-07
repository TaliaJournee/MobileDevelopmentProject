package edu.ap.dakaniktochniwegsmijten.ui.bag

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.ap.dakaniktochniwegsmijten.data.bag.BagRepository
import edu.ap.dakaniktochniwegsmijten.data.bag.MerchantBagSummary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface MerchantBagsUiState {
    data object Loading : MerchantBagsUiState
    data class Loaded(val bags: List<MerchantBagSummary>) : MerchantBagsUiState
    data object Error : MerchantBagsUiState
}

class MerchantBagsViewModel(
    storeId: String,
    repository: BagRepository = BagRepository()
) : ViewModel() {

    val uiState: StateFlow<MerchantBagsUiState> = repository
        .observeMerchantBags(storeId)
        .map<List<MerchantBagSummary>, MerchantBagsUiState> { bags ->
            MerchantBagsUiState.Loaded(bags)
        }
        .catch {
            emit(MerchantBagsUiState.Error)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(
                stopTimeoutMillis = 5_000,
                replayExpirationMillis = 0
            ),
            initialValue = MerchantBagsUiState.Loading
        )
}