package edu.ap.dakaniktochniwegsmijten.data.local

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import edu.ap.dakaniktochniwegsmijten.data.geocoding.CachedAddress
import edu.ap.dakaniktochniwegsmijten.data.geocoding.StoreAddress
import edu.ap.dakaniktochniwegsmijten.data.reservation.CachedReservation
import edu.ap.dakaniktochniwegsmijten.data.store.FavoriteStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppDatabaseMigrationTest {

    private val instrumentation =
        InstrumentationRegistry.getInstrumentation()

    private val context = instrumentation.targetContext
    private val databaseName = "migration-test.db"

    @get:Rule
    val helper = MigrationTestHelper(
        instrumentation,
        AppDatabase::class.java
    )

    @Test
    fun migrationFrom2To3PreservesExistingData() = runBlocking {
        val address = CachedAddress(
            key = "18:512000:44000",
            displayName = "Teststraat 1, Antwerpen",
            address = StoreAddress(
                streetAndNumber = "Teststraat 1",
                postalCode = "2000",
                city = "Antwerpen"
            ),
            fetchedAt = 1_000L
        )

        val reservation = CachedReservation(
            id = "reservation-1",
            customerId = "customer-1",
            bagTitle = "Broodpakket",
            storeName = "Testbakkerij",
            pickupCode = "ABC234",
            pickupStartMillis = 2_000L,
            pickupEndMillis = 3_000L,
            status = "reserved"
        )

        context.deleteDatabase(databaseName)

        try {
            helper.createDatabase(databaseName, 2).apply {
                execSQL(
                    """
                    INSERT INTO cached_addresses
                    (`key`, displayName, fetchedAt,
                     streetAndNumber, postalCode, city)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """.trimIndent(),
                    arrayOf<Any>(
                        address.key,
                        address.displayName,
                        address.fetchedAt,
                        address.address.streetAndNumber,
                        address.address.postalCode,
                        address.address.city
                    )
                )

                execSQL(
                    """
                    INSERT INTO cached_reservations
                    (id, customerId, bagTitle, storeName,
                     pickupCode, pickupStartMillis,
                     pickupEndMillis, status)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """.trimIndent(),
                    arrayOf<Any>(
                        reservation.id,
                        reservation.customerId,
                        reservation.bagTitle,
                        reservation.storeName,
                        reservation.pickupCode,
                        reservation.pickupStartMillis,
                        reservation.pickupEndMillis,
                        reservation.status
                    )
                )

                close()
            }

            val database = Room.databaseBuilder(
                context,
                AppDatabase::class.java,
                databaseName
            ).build()

            try {
                assertEquals(
                    address,
                    database.cachedAddressDao()
                        .findByKey(address.key)
                )

                assertEquals(
                    listOf(reservation),
                    database.cachedReservationDao()
                        .observeForCustomer(reservation.customerId)
                        .first()
                )

                val favoriteDao = database.favoriteStoreDao()

                assertTrue(
                    favoriteDao.observeFavorites().first().isEmpty()
                )

                val favorite = FavoriteStore(
                    storeId = "store-1",
                    name = "Testbakkerij",
                    address = "Teststraat 1, 2000 Antwerpen",
                    addedAt = 4_000L
                )

                favoriteDao.add(favorite)

                assertEquals(
                    listOf(favorite),
                    favoriteDao.observeFavorites().first()
                )
            } finally {
                database.close()
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }
}