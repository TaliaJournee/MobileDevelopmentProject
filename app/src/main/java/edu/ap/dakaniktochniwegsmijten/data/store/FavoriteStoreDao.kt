package edu.ap.dakaniktochniwegsmijten.data.store

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteStoreDao {

    @Query("SELECT * FROM favorite_stores ORDER BY addedAt DESC, storeId ASC")
    fun observeFavorites(): Flow<List<FavoriteStore>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun add(favorite: FavoriteStore)

    @Query("DELETE FROM favorite_stores WHERE storeId = :storeId")
    suspend fun remove(storeId: String)
}