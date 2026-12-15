package edu.ap.dakaniktochniwegsmijten.ui.bag

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import com.google.firebase.Timestamp
import com.google.firebase.firestore.GeoPoint
import edu.ap.dakaniktochniwegsmijten.data.bag.Bag
import edu.ap.dakaniktochniwegsmijten.data.store.MerchantStore
import java.util.Calendar
import androidx.lifecycle.viewModelScope
import edu.ap.dakaniktochniwegsmijten.data.bag.BagRepository
import edu.ap.dakaniktochniwegsmijten.data.store.StoreRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val pickupTimePattern = Regex("(?:[01]?[0-9]|2[0-3]):[0-5][0-9]")

private val pricePattern = Regex("[0-9]+([.,][0-9]{1,2})?")
private val unfinishedPricePattern = Regex("[0-9]+[.,]")

private fun parsePrice(input: String): Double? {
    if (!pricePattern.matches(input)) return null

    return input.replace(',', '.')
        .toDoubleOrNull()
        ?.takeIf { it.isFinite() && it > 0.0 }
}

private fun pickupTimestamp(input: String, today: Calendar): Timestamp? {
    if (!pickupTimePattern.matches(input)) return null

    val (hour, minute) = input.split(":").map { it.toInt() }

    val pickup = (today.clone() as Calendar).apply {
        isLenient = false
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    return try {
        Timestamp(pickup.time)
    } catch (exception: IllegalArgumentException) {
        null
    }
}

enum class BagPublishStatus {
    Idle,
    Publishing,
    InvalidForm,
    StoreMissing,
    Failed,
    Published
}

data class CreateBagUiState(
    val title: String = "",
    val description: String = "",
    val selectedPhotoUri: String? = null,
    val priceInput: String = "",
    val originalValueInput: String = "",
    val quantityInput: String = "",
    val pickupStartInput: String = "",
    val pickupEndInput: String = "",
    val publishStatus: BagPublishStatus = BagPublishStatus.Idle
) {
    val price: Double?
        get() = parsePrice(priceInput)

    val originalValue: Double?
        get() = parsePrice(originalValueInput)

    val hasInvalidPrice: Boolean
        get() = priceInput.isNotEmpty() &&
                !unfinishedPricePattern.matches(priceInput) &&
                price == null

    val hasInvalidOriginalValue: Boolean
        get() = originalValueInput.isNotEmpty() &&
                !unfinishedPricePattern.matches(originalValueInput) &&
                originalValue == null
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
                pickupEndInput.padStart(5, '0') <=
                pickupStartInput.padStart(5, '0')

    fun toBagOrNull(
        storeId: String,
        store: MerchantStore,
        today: Calendar = Calendar.getInstance()
    ): Bag? {
        val bagTitle = title.trim()
        val bagDescription = description.trim()
        if (bagTitle.isEmpty() || bagDescription.isEmpty()) return null

        val sellingPrice = price ?: return null
        val initialValue = originalValue ?: return null
        val totalQuantity = quantity ?: return null

        val now = Timestamp(today.time)

        val start = pickupTimestamp(pickupStartInput, today) ?: return null
        val end = pickupTimestamp(pickupEndInput, today) ?: return null

        if (end <= start || end <= now) return null

        return Bag(
            storeId = storeId,
            storeName = store.name,
            title = bagTitle,
            description = bagDescription,
            price = sellingPrice,
            originalValue = initialValue,
            quantityTotal = totalQuantity,
            pickupStart = start,
            pickupEnd = end,
            location = GeoPoint(store.latitude, store.longitude)
        )
    }
}

class CreateBagViewModel(
    private val storeRepository: StoreRepository = StoreRepository(),
    private val bagRepository: BagRepository = BagRepository()
) : ViewModel() {
    private val _uiState = MutableStateFlow(CreateBagUiState())
    val uiState: StateFlow<CreateBagUiState> = _uiState.asStateFlow()

    fun publishBag(
        ownerId: String,
        encodePhoto: suspend (String) -> String
    ) {
        val form = _uiState.value
        if (form.publishStatus == BagPublishStatus.Publishing ||
            form.publishStatus == BagPublishStatus.Published
        ) {
            return
        }

        _uiState.update { it.copy(publishStatus = BagPublishStatus.Publishing) }

        viewModelScope.launch {
            val result = try {
                val store = storeRepository.getStore(ownerId)
                if (store == null) {
                    BagPublishStatus.StoreMissing
                } else {
                    val bag = form.toBagOrNull(ownerId, store)
                    if (bag == null) {
                        BagPublishStatus.InvalidForm
                    } else {
                        val photoBase64 = form.selectedPhotoUri?.let { uri ->
                            encodePhoto(uri)
                        }.orEmpty()

                        bagRepository.createBag(bag.copy(photoBase64 = photoBase64))
                        BagPublishStatus.Published
                    }
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                BagPublishStatus.Failed
            }

            _uiState.update { it.copy(publishStatus = result) }
        }
    }

    fun selectPhoto(uri: String) {
        _uiState.update { it.copy(selectedPhotoUri = uri) }
    }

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