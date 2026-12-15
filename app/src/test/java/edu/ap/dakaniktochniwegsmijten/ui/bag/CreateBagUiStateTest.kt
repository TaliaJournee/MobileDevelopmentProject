
package edu.ap.dakaniktochniwegsmijten.ui.bag

import edu.ap.dakaniktochniwegsmijten.data.store.MerchantStore
import edu.ap.dakaniktochniwegsmijten.data.geocoding.StoreAddress
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

class CreateBagUiStateTest {

    private val store = MerchantStore(
        name = "Test Bakery",
        category = "Bakery",
        latitude = 51.16,
        longitude = 4.49,
        address = StoreAddress(
            streetAndNumber = "Teststraat 10",
            postalCode = "2530",
            city = "Boechout"
        )
    )

    private val validForm = CreateBagUiState(
        title = "Surprise Bag",
        description = "Fresh bakery products",
        priceInput = "4,50",
        originalValueInput = "12,00",
        quantityInput = "3",
        pickupStartInput = "15:00",
        pickupEndInput = "17:00"
    )

    private fun fixedToday(): Calendar =
        Calendar.getInstance(
            TimeZone.getTimeZone("Europe/Brussels")
        ).apply {
            clear()
            set(2026, Calendar.DECEMBER, 15, 14, 0, 0)
        }

    @Test
    fun futurePickupWindowIsAccepted() {
        assertNotNull(
            validForm.toBagOrNull(
                "test-store",
                store,
                fixedToday()
            )
        )
    }

    @Test
    fun ongoingPickupWindowIsAccepted() {
        val form = validForm.copy(
            pickupStartInput = "13:00",
            pickupEndInput = "15:00"
        )

        assertNotNull(
            form.toBagOrNull("test-store", store, fixedToday())
        )
    }

    @Test
    fun expiredPickupWindowIsRejected() {
        val form = validForm.copy(
            pickupStartInput = "10:00",
            pickupEndInput = "12:00"
        )

        assertNull(
            form.toBagOrNull("test-store", store, fixedToday())
        )
    }

    @Test
    fun pickupEndingNowIsRejected() {
        val form = validForm.copy(
            pickupStartInput = "13:00",
            pickupEndInput = "14:00"
        )

        assertNull(
            form.toBagOrNull("test-store", store, fixedToday())
        )
    }

    @Test
    fun equalPickupTimesAreRejected() {
        val form = validForm.copy(
            pickupStartInput = "15:00",
            pickupEndInput = "15:00"
        )

        assertNull(
            form.toBagOrNull("test-store", store, fixedToday())
        )
    }

    @Test
    fun reversedPickupWindowIsRejected() {
        val form = validForm.copy(
            pickupStartInput = "17:00",
            pickupEndInput = "15:00"
        )

        assertNull(
            form.toBagOrNull("test-store", store, fixedToday())
        )
    }

    @Test
    fun invalidPickupTimeIsRejected() {
        val form = validForm.copy(
            pickupEndInput = "25:00"
        )

        assertNull(
            form.toBagOrNull("test-store", store, fixedToday())
        )
    }

    @Test
    fun singleDigitPickupHourIsAccepted() {
        val form = validForm.copy(
            pickupStartInput = "9:00",
            pickupEndInput = "17:00"
        )

        assertNotNull(
            form.toBagOrNull("test-store", store, fixedToday())
        )
    }

    @Test
    fun mixedHourFormatsHaveCorrectOrder() {
        val form = validForm.copy(
            pickupStartInput = "9:00",
            pickupEndInput = "10:00"
        )

        assertFalse(form.hasInvalidPickupOrder)
    }

    @Test
    fun reversedMixedHourFormatsAreRejected() {
        val form = validForm.copy(
            pickupStartInput = "10:00",
            pickupEndInput = "9:00"
        )

        assertTrue(form.hasInvalidPickupOrder)
    }

    @Test
    fun differentFormatsOfSameTimeAreRejected() {
        val form = validForm.copy(
            pickupStartInput = "9:00",
            pickupEndInput = "09:00"
        )

        assertTrue(form.hasInvalidPickupOrder)
    }
}
