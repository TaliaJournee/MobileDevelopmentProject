package edu.ap.dakaniktochniwegsmijten.data.bag

import com.google.firebase.Timestamp
import com.google.firebase.firestore.GeoPoint

data class Bag(
    val storeId: String,
    val storeName: String,
    val title: String,
    val description: String,
    val price: Double,
    val originalValue: Double,
    val quantityTotal: Int,
    val pickupStart: Timestamp,
    val pickupEnd: Timestamp,
    val location: GeoPoint,
    val quantityLeft: Int = quantityTotal,
    val active: Boolean = true,
    val photoBase64: String = ""
)