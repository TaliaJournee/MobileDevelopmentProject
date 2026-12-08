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