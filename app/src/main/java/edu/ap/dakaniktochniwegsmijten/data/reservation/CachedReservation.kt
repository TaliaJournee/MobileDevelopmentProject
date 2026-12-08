package edu.ap.dakaniktochniwegsmijten.data.reservation

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_reservations")
data class CachedReservation(
    @PrimaryKey val id: String,
    val customerId: String,
    val bagTitle: String,
    val storeName: String,
    val pickupCode: String,
    val pickupStartMillis: Long,
    val pickupEndMillis: Long,
    val status: String
)