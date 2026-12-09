package edu.ap.dakaniktochniwegsmijten.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import edu.ap.dakaniktochniwegsmijten.data.geocoding.CachedAddress
import edu.ap.dakaniktochniwegsmijten.data.geocoding.CachedAddressDao
import androidx.room.AutoMigration
import edu.ap.dakaniktochniwegsmijten.data.reservation.CachedReservation
import edu.ap.dakaniktochniwegsmijten.data.reservation.CachedReservationDao
import edu.ap.dakaniktochniwegsmijten.data.store.FavoriteStore
import edu.ap.dakaniktochniwegsmijten.data.store.FavoriteStoreDao

@Database(
    entities = [CachedAddress::class, CachedReservation::class, FavoriteStore::class],
    version = 3,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3)
    ]
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cachedAddressDao(): CachedAddressDao
    abstract fun cachedReservationDao(): CachedReservationDao
    abstract fun favoriteStoreDao(): FavoriteStoreDao

    companion object {
        private var instance: AppDatabase? = null

        @Synchronized
        fun getInstance(context: Context): AppDatabase {
            return instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "app.db"
            ).build().also { instance = it }
        }
    }
}