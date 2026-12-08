package edu.ap.dakaniktochniwegsmijten.data.reservation

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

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
}