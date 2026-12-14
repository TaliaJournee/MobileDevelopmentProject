package edu.ap.dakaniktochniwegsmijten.data.bag

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
import com.google.firebase.Timestamp
import com.google.firebase.firestore.GeoPoint
import com.google.firebase.firestore.FieldValue
import java.security.SecureRandom

data class MerchantBagSummary(
    val id: String,
    val title: String,
    val reservationCount: Int = 0
)

data class CustomerBagSummary(
    val id: String,
    val storeId: String,
    val storeName: String,
    val title: String,
    val price: Double,
    val originalValue: Double,
    val quantityLeft: Int,
    val pickupStart: Timestamp,
    val pickupEnd: Timestamp,
    val location: GeoPoint,
    val photoBase64: String,
    val description: String = ""
)

data class ReservationConfirmation(
    val reservationId: String,
    val pickupCode: String
)

class BagRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    suspend fun createBag(bag: Bag) {
        val bagRef = firestore.collection("bags").document()

        firestore.runTransaction { transaction ->
            transaction.set(bagRef, bag)
            Unit
        }.await()
    }

    suspend fun reserveBag(
        bagId: String,
        customerId: String,
        quantity: Int
    ): ReservationConfirmation {
        require(bagId.isNotBlank()) { "Bag ID must not be blank." }
        require(customerId.isNotBlank()) { "Customer ID must not be blank." }
        require(quantity > 0) { "Quantity must be positive." }

        val bagRef = firestore.collection("bags").document(bagId)
        val reservationRef = firestore.collection("reservations").document()
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        val pickupCode = buildString {
            repeat(6) { append(alphabet[random.nextInt(alphabet.length)]) }
        }

        return firestore.runTransaction { transaction ->
            val bag = transaction.get(bagRef)
            val quantityLeft = bag.getLong("quantityLeft") ?: 0L
            val pickupEnd = bag.getTimestamp("pickupEnd")

            check(bag.getBoolean("active") == true && pickupEnd != null && pickupEnd > Timestamp.now()) {
                "Bag is no longer available."
            }
            check(quantityLeft >= quantity) { "Insufficient stock." }
            val storeId = checkNotNull(bag.getString("storeId")) { "Bag is missing its store ID." }

            transaction.set(
                reservationRef,
                mapOf(
                    "bagId" to bagId,
                    "storeId" to storeId,
                    "customerId" to customerId,
                    "quantity" to quantity,
                    "pickupCode" to pickupCode,
                    "status" to "reserved",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            transaction.update(
                bagRef,
                mapOf(
                    "quantityLeft" to quantityLeft - quantity,
                    "lastReservationId" to reservationRef.id
                )
            )
            ReservationConfirmation(
                reservationId = reservationRef.id,
                pickupCode = pickupCode
            )
        }.await()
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

    fun observeActiveBagsWithStock(): Flow<List<CustomerBagSummary>> {
        return firestore.collection("bags")
            .whereEqualTo("active", true)
            .whereGreaterThan("quantityLeft", 0)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.map { document ->
                    CustomerBagSummary(
                        id = document.id,
                        storeId = checkNotNull(document.getString("storeId")),
                        storeName = checkNotNull(document.getString("storeName")),
                        title = checkNotNull(document.getString("title")),
                        price = checkNotNull(document.getDouble("price")),
                        originalValue = checkNotNull(document.getDouble("originalValue")),
                        quantityLeft = checkNotNull(document.getLong("quantityLeft")).toInt(),
                        pickupStart = checkNotNull(document.getTimestamp("pickupStart")),
                        pickupEnd = checkNotNull(document.getTimestamp("pickupEnd")),
                        location = checkNotNull(document.getGeoPoint("location")),
                        photoBase64 = document.getString("photoBase64").orEmpty(),
                        description = document.getString("description").orEmpty()
                    )
                }
            }
    }
}