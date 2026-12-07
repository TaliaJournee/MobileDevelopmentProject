package edu.ap.dakaniktochniwegsmijten.ui.discover

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.firebase.Timestamp
import com.google.firebase.firestore.GeoPoint as FirestoreGeoPoint
import edu.ap.dakaniktochniwegsmijten.data.bag.CustomerBagSummary
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.osmdroid.util.GeoPoint

@RunWith(AndroidJUnit4::class)
class NearbyBagTest {

    @Test
    fun excludesBagsAtPickupEndAndOrdersRemainingBagsByDistance() {
        val now = Timestamp(1_800_000_000L, 0)
        val customerPin = GeoPoint(51.16, 4.49)

        val nearBag = CustomerBagSummary(
            id = "z-near",
            storeId = "near-store",
            storeName = "Near store",
            title = "Near bag",
            price = 4.0,
            originalValue = 12.0,
            quantityLeft = 1,
            pickupStart = Timestamp(now.seconds + 600, 0),
            pickupEnd = Timestamp(now.seconds + 3600, 0),
            location = FirestoreGeoPoint(51.161, 4.49),
            photoBase64 = ""
        )
        val farBag = nearBag.copy(
            id = "a-far",
            storeId = "far-store",
            location = FirestoreGeoPoint(51.20, 4.49)
        )
        val endingNow = nearBag.copy(
            id = "ending-now",
            pickupStart = Timestamp(now.seconds - 3600, 0),
            pickupEnd = now
        )

        val result = findNearbyBags(
            bags = listOf(farBag, endingNow, nearBag),
            customerLocation = customerPin,
            now = now
        )

        assertEquals(listOf("z-near", "a-far"), result.map { it.bag.id })
    }
}