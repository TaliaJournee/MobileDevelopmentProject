package edu.ap.dakaniktochniwegsmijten.data.store

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_stores")
data class FavoriteStore(
    @PrimaryKey val storeId: String,
    val name: String,
    val address: String,
    val addedAt: Long
)