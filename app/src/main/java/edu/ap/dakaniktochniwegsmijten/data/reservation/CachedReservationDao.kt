package edu.ap.dakaniktochniwegsmijten.data.reservation

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import androidx.room.Upsert

@Dao
interface CachedReservationDao {
    @Query(
        """
        SELECT * FROM cached_reservations
        WHERE customerId = :customerId
        ORDER BY pickupStartMillis ASC, id ASC
        """
    )
    fun observeForCustomer(customerId: String): Flow<List<CachedReservation>>

    @Upsert
    suspend fun upsertAll(reservations: List<CachedReservation>)
}