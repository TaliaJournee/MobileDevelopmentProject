package edu.ap.dakaniktochniwegsmijten.ui.bag

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

private val pickupTimePattern = Regex("(?:[01][0-9]|2[0-3]):[0-5][0-9]")

data class CreateBagUiState(
    val title: String = "",
    val description: String = "",
    val priceInput: String = "",
    val originalValueInput: String = "",
    val quantityInput: String = "",
    val pickupStartInput: String = "",
    val pickupEndInput: String = ""
) {
    val quantity: Int?
        get() = quantityInput.toIntOrNull()?.takeIf { it > 0 }

    val hasInvalidQuantity: Boolean
        get() = quantityInput.isNotEmpty() && quantity == null

    val hasInvalidPickupStart: Boolean
        get() = pickupStartInput.length >= 5 &&
                !pickupTimePattern.matches(pickupStartInput)

    val hasInvalidPickupEnd: Boolean
        get() = pickupEndInput.length >= 5 &&
                !pickupTimePattern.matches(pickupEndInput)

    val hasInvalidPickupOrder: Boolean
        get() = pickupTimePattern.matches(pickupStartInput) &&
                pickupTimePattern.matches(pickupEndInput) &&
                pickupEndInput <= pickupStartInput
}

class CreateBagViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CreateBagUiState())
    val uiState: StateFlow<CreateBagUiState> = _uiState.asStateFlow()

    fun updateTitle(title: String) {
        _uiState.update { it.copy(title = title) }
    }

    fun updateDescription(description: String) {
        _uiState.update { it.copy(description = description) }
    }

    fun updatePrice(value: String) {
        _uiState.update { it.copy(priceInput = value) }
    }

    fun updateOriginalValue(value: String) {
        _uiState.update { it.copy(originalValueInput = value) }
    }

    fun updateQuantity(value: String) {
        _uiState.update { it.copy(quantityInput = value) }
    }

    fun updatePickupStart(value: String) {
        _uiState.update { it.copy(pickupStartInput = value) }
    }

    fun updatePickupEnd(value: String) {
        _uiState.update { it.copy(pickupEndInput = value) }
    }
}