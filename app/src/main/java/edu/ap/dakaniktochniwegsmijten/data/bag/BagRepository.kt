package edu.ap.dakaniktochniwegsmijten.data.bag

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
import com.google.firebase.Timestamp
import com.google.firebase.firestore.GeoPoint

data class MerchantBagSummary(
    val id: String,
    val title: String,
    val reservationCount: Int = 0
)

data class CustomerBagSummary(
    val id: String,
    val storeName: String,
    val title: String,
    val price: Double,
    val originalValue: Double,
    val quantityLeft: Int,
    val pickupStart: Timestamp,
    val pickupEnd: Timestamp,
    val location: GeoPoint,
    val photoBase64: String
)

class BagRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    suspend fun createBag(bag: Bag) {
        firestore.collection("bags")
            .add(bag)
            .await()
    }

    fun observeStoreBags(storeId: String): Flow<List<MerchantBagSummary>> {
        require(storeId.isNotBlank()) { "Store ID must not be blank." }

        return firestore.collection("bags")
            .whereEqualTo("storeId", storeId)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.map { document ->
                    MerchantBagSummary(
                        id = document.id,
                        title = checkNotNull(document.getString("title")) {
                            "Bag ${document.id} is missing its title."
                        }
                    )
                }
            }
    }

    fun observeReservationCounts(storeId: String): Flow<Map<String, Int>> {
        require(storeId.isNotBlank()) { "Store ID must not be blank." }

        return firestore.collection("reservations")
            .whereEqualTo("storeId", storeId)
            .snapshots()
            .map { snapshot ->
                snapshot.documents
                    .filter { document ->
                        val status = document.getString("status")
                        status == "reserved" || status == "collected"
                    }
                    .groupingBy { document ->
                        checkNotNull(document.getString("bagId")) {
                            "Reservation ${document.id} is missing its bag ID."
                        }
                    }
                    .eachCount()
            }
    }

    fun observeMerchantBags(storeId: String): Flow<List<MerchantBagSummary>> {
        return combine(
            observeStoreBags(storeId),
            observeReservationCounts(storeId)
        ) { bags, counts ->
            bags.map { bag ->
                bag.copy(reservationCount = counts[bag.id] ?: 0)
            }
        }
    }
}