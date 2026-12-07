package edu.ap.dakaniktochniwegsmijten.ui.map

import edu.ap.dakaniktochniwegsmijten.data.bag.CustomerBagSummary

data class StoreMapMarker(
    val storeId: String,
    val storeName: String,
    val latitude: Double,
    val longitude: Double
)

fun storeMarkersFor(availableBags: List<CustomerBagSummary>): List<StoreMapMarker> {
    return availableBags
        .distinctBy { it.storeId }
        .map { bag ->
            StoreMapMarker(
                storeId = bag.storeId,
                storeName = bag.storeName,
                latitude = bag.location.latitude,
                longitude = bag.location.longitude
            )
        }
}