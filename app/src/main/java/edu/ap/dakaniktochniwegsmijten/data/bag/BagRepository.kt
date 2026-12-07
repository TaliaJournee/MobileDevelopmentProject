package edu.ap.dakaniktochniwegsmijten.data.bag

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class MerchantBagSummary(
    val id: String,
    val title: String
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
}