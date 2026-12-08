package edu.ap.dakaniktochniwegsmijten.data.reservation

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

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
}