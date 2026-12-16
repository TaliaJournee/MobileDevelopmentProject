package edu.ap.dakaniktochniwegsmijten.data.reservation

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class CustomerReservation(
    val id: String,
    val bagId: String,
    val customerId: String,
    val pickupCode: String,
    val status: String
)

data class MerchantReservation(
    val id: String,
    val bagId: String,
    val quantity: Int,
    val status: String
)

class ReservationRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    fun observeCustomerReservations(customerId: String): Flow<List<CustomerReservation>> {
        require(customerId.isNotBlank()) { "Customer ID must not be blank." }

        return firestore.collection("reservations")
            .whereEqualTo("customerId", customerId)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.map { document ->
                    CustomerReservation(
                        id = document.id,
                        bagId = checkNotNull(document.getString("bagId")),
                        customerId = customerId,
                        pickupCode = checkNotNull(document.getString("pickupCode")),
                        status = checkNotNull(document.getString("status"))
                    )
                }
            }
    }

    fun observeMerchantReservations(
        storeId: String,
        bagId: String
    ): Flow<List<MerchantReservation>> {
        require(storeId.isNotBlank()) {
            "Store ID must not be blank."
        }
        require(bagId.isNotBlank()) {
            "Bag ID must not be blank."
        }

        return firestore.collection("reservations")
            .whereEqualTo("storeId", storeId)
            .snapshots()
            .map { snapshot ->
                snapshot.documents
                    .filter { document ->
                        document.getString("bagId") == bagId
                    }
                    .map { document ->
                        MerchantReservation(
                            id = document.id,
                            bagId = bagId,
                            quantity = checkNotNull(
                                document.getLong("quantity")
                            ).toInt(),
                            status = checkNotNull(
                                document.getString("status")
                            )
                        )
                    }
            }
    }

    suspend fun collectReservation(
        reservationId: String,
        storeId: String,
        bagId: String,
        pickupCode: String
    ) {
        require(reservationId.isNotBlank()) {
            "Reservation ID must not be blank."
        }
        require(storeId.isNotBlank()) {
            "Store ID must not be blank."
        }
        require(bagId.isNotBlank()) {
            "Bag ID must not be blank."
        }

        val normalizedCode = pickupCode.trim().uppercase()

        require(normalizedCode.length == 6) {
            "Pickup code must contain six characters."
        }

        val reservationRef = firestore
            .collection("reservations")
            .document(reservationId)

        firestore.runTransaction { transaction ->
            val reservation = transaction.get(reservationRef)

            check(reservation.exists()) {
                "Reservation was not found."
            }

            check(reservation.getString("storeId") == storeId) {
                "Reservation belongs to another store."
            }

            check(reservation.getString("bagId") == bagId) {
                "Reservation belongs to another bag."
            }

            check(reservation.getString("status") == "reserved") {
                "Reservation is no longer active."
            }

            check(reservation.getString("pickupCode") == normalizedCode) {
                "Incorrect pickup code."
            }

            transaction.update(
                reservationRef,
                "status",
                "collected"
            )

            Unit
        }.await()
    }

    suspend fun loadReservationDetails(
        reservation: CustomerReservation
    ): CachedReservation {
        val bag = firestore.collection("bags")
            .document(reservation.bagId)
            .get()
            .await()

        check(bag.exists()) { "Bag ${reservation.bagId} was not found." }

        return CachedReservation(
            id = reservation.id,
            customerId = reservation.customerId,
            bagTitle = checkNotNull(bag.getString("title")),
            storeName = checkNotNull(bag.getString("storeName")),
            pickupCode = reservation.pickupCode,
            pickupStartMillis = checkNotNull(bag.getTimestamp("pickupStart"))
                .toDate().time,
            pickupEndMillis = checkNotNull(bag.getTimestamp("pickupEnd"))
                .toDate().time,
            status = reservation.status
        )
    }

    suspend fun syncReservation(
        reservation: CustomerReservation,
        dao: CachedReservationDao
    ) {
        val updatedRows = dao.updateReservationState(
            reservationId = reservation.id,
            customerId = reservation.customerId,
            pickupCode = reservation.pickupCode,
            status = reservation.status
        )

        if (updatedRows == 0) {
            val details = loadReservationDetails(reservation)
            dao.upsertAll(listOf(details))
        }
    }
}