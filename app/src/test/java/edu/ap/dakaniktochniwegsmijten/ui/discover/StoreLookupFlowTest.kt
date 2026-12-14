package edu.ap.dakaniktochniwegsmijten.ui.discover

import edu.ap.dakaniktochniwegsmijten.data.geocoding.StoreAddress
import edu.ap.dakaniktochniwegsmijten.data.store.MerchantStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StoreLookupFlowTest {

    private val storeA = createStore("Bakery A")
    private val storeB = createStore("Bakery B")

    @Test
    fun emptyStoreIdsEmitEmptyMap() = runTest {
        val emissions = observeStoreLookups(emptySet()) {
            error("No store lookup should occur")
        }.toList()

        assertEquals(
            listOf(emptyMap<String, MerchantStore>()),
            emissions
        )
    }

    @Test
    fun successfulLookupsEmitAllStores() = runTest {
        val stores = mapOf(
            "a" to storeA,
            "b" to storeB
        )

        val emissions = observeStoreLookups(stores.keys) {
            stores[it]
        }.toList()

        assertEquals(listOf(stores), emissions)
        assertEquals(0L, currentTime)
    }

    @Test
    fun failedLookupRetriesAfterFiveSeconds() = runTest {
        var attempts = 0

        val emissions = observeStoreLookups(setOf("a")) {
            attempts++

            if (attempts == 1) {
                throw IllegalStateException("Temporary failure")
            }

            storeA
        }.toList()

        assertEquals(2, attempts)
        assertEquals(5_000L, currentTime)
        assertEquals(
            listOf(
                emptyMap(),
                mapOf("a" to storeA)
            ),
            emissions
        )
    }

    @Test
    fun successfulStoresRemainAvailableDuringRetry() = runTest {
        var attemptsA = 0
        var attemptsB = 0

        val emissions = observeStoreLookups(
            setOf("a", "b")
        ) { storeId ->
            when (storeId) {
                "a" -> {
                    attemptsA++
                    storeA
                }

                "b" -> {
                    attemptsB++

                    if (attemptsB == 1) {
                        throw IllegalStateException("Temporary failure")
                    }

                    storeB
                }

                else -> error("Unexpected store ID")
            }
        }.toList()

        assertEquals(1, attemptsA)
        assertEquals(2, attemptsB)
        assertEquals(5_000L, currentTime)

        assertEquals(
            listOf(
                mapOf("a" to storeA),
                mapOf("a" to storeA, "b" to storeB)
            ),
            emissions
        )
    }

    @Test
    fun missingStoreDoesNotTriggerRetry() = runTest {
        var attempts = 0

        val emissions = observeStoreLookups(setOf("missing")) {
            attempts++
            null
        }.toList()

        assertEquals(1, attempts)
        assertEquals(0L, currentTime)
        assertEquals(
            listOf(emptyMap<String, MerchantStore>()),
            emissions
        )
    }

    @Test
    fun cancellationIsNotRetried() = runTest {
        var attempts = 0
        var cancelled = false

        try {
            observeStoreLookups(setOf("a")) {
                attempts++
                throw CancellationException("Lookup cancelled")
            }.toList()
        } catch (_: CancellationException) {
            cancelled = true
        }

        assertTrue(cancelled)
        assertEquals(1, attempts)
        assertEquals(0L, currentTime)
    }

    private fun createStore(name: String): MerchantStore {
        return MerchantStore(
            name = name,
            category = "Bakery",
            latitude = 51.2194,
            longitude = 4.4025,
            address = StoreAddress(
                streetAndNumber = "Teststraat 1",
                postalCode = "2000",
                city = "Antwerpen"
            )
        )
    }
}