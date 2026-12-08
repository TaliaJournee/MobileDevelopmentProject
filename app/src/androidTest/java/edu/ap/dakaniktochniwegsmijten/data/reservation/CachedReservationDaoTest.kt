package edu.ap.dakaniktochniwegsmijten.data.reservation

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import edu.ap.dakaniktochniwegsmijten.data.local.AppDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CachedReservationDaoTest {

    @Test
    fun updatingOneReservationPreservesOtherOrdersAndFiltersByCustomer() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()

        try {
            val dao = database.cachedReservationDao()
            val firstOrder = CachedReservation(
                id = "reservation-1",
                customerId = "customer-a",
                bagTitle = "Broodpakket",
                storeName = "Testbakkerij",
                pickupCode = "ABC234",
                pickupStartMillis = 1_000L,
                pickupEndMillis = 2_000L,
                status = "reserved"
            )
            val secondOrder = firstOrder.copy(id = "reservation-2", pickupCode = "DEF567")
            val otherCustomerOrder = firstOrder.copy(
                id = "reservation-3",
                customerId = "customer-b",
                pickupCode = "GHJ789"
            )
            dao.upsertAll(listOf(secondOrder, otherCustomerOrder, firstOrder))

            val collectedOrder = firstOrder.copy(status = "collected")
            dao.upsertAll(listOf(collectedOrder))

            assertEquals(
                listOf(collectedOrder, secondOrder),
                dao.observeForCustomer("customer-a").first()
            )
            assertEquals(
                listOf(otherCustomerOrder),
                dao.observeForCustomer("customer-b").first()
            )
        } finally {
            database.close()
        }
    }

    @Test
    fun stateUpdatesMatchOnlyCachedReservationsOfTheCustomer() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()

        try {
            val dao = database.cachedReservationDao()
            val order = CachedReservation(
                id = "reservation-1",
                customerId = "customer-a",
                bagTitle = "Broodpakket",
                storeName = "Testbakkerij",
                pickupCode = "ABC234",
                pickupStartMillis = 1_000L,
                pickupEndMillis = 2_000L,
                status = "reserved"
            )
            val collected = order.copy(status = "collected")

            suspend fun applyCollectedState(customerId: String): Int =
                dao.updateReservationState(
                    reservationId = order.id,
                    customerId = customerId,
                    pickupCode = collected.pickupCode,
                    status = collected.status
                )

            assertEquals(0, applyCollectedState(order.customerId))

            dao.upsertAll(listOf(order))
            assertEquals(0, applyCollectedState("customer-b"))
            assertEquals(listOf(order), dao.observeForCustomer(order.customerId).first())

            assertEquals(1, applyCollectedState(order.customerId))
            assertEquals(1, applyCollectedState(order.customerId))
            assertEquals(listOf(collected), dao.observeForCustomer(order.customerId).first())
        } finally {
            database.close()
        }
    }
}