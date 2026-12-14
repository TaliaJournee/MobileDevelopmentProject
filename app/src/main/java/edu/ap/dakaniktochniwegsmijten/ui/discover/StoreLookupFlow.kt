package edu.ap.dakaniktochniwegsmijten.ui.discover

import edu.ap.dakaniktochniwegsmijten.data.store.MerchantStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

internal fun observeStoreLookups(
    storeIds: Set<String>,
    getStore: suspend (String) -> MerchantStore?
): Flow<Map<String, MerchantStore>> = flow {
    val stores = mutableMapOf<String, MerchantStore>()
    val pendingStoreIds = storeIds.toMutableSet()

    if (pendingStoreIds.isEmpty()) {
        emit(emptyMap())
        return@flow
    }

    while (pendingStoreIds.isNotEmpty()) {
        for (storeId in pendingStoreIds.toList()) {
            try {
                val store = getStore(storeId)

                if (store != null) {
                    stores[storeId] = store
                }

                pendingStoreIds.remove(storeId)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // Retry failed store requests on the next attempt.
            }
        }

        emit(stores.toMap())

        if (pendingStoreIds.isNotEmpty()) {
            delay(5_000)
        }
    }
}