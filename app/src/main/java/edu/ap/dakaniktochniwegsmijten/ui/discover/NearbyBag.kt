package edu.ap.dakaniktochniwegsmijten.ui.discover

import com.google.firebase.Timestamp
import edu.ap.dakaniktochniwegsmijten.data.bag.CustomerBagSummary
import org.osmdroid.util.GeoPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

data class NearbyBag(
    val bag: CustomerBagSummary,
    val distanceMeters: Double
)

fun findNearbyBags(
    bags: List<CustomerBagSummary>,
    customerLocation: GeoPoint,
    now: Timestamp
): List<NearbyBag> {
    return bags
        .filter { bag -> bag.pickupEnd > now }
        .map { bag ->
            val storeLocation = GeoPoint(
                bag.location.latitude,
                bag.location.longitude
            )

            NearbyBag(
                bag = bag,
                distanceMeters = customerLocation.distanceToAsDouble(storeLocation)
            )
        }
        .sortedWith(compareBy<NearbyBag> { it.distanceMeters }.thenBy { it.bag.id })
}

fun observeNearbyBagsUntilExpiry(
    bags: List<CustomerBagSummary>,
    customerLocation: GeoPoint
): Flow<List<NearbyBag>> = flow {
    while (true) {
        val nearbyBags = findNearbyBags(bags, customerLocation, Timestamp.now())
        emit(nearbyBags)

        val nextPickupEnd = nearbyBags.minOfOrNull { it.bag.pickupEnd }
            ?: break

        val remainingMillis = nextPickupEnd.toDate().time - System.currentTimeMillis()
        delay(remainingMillis.coerceAtLeast(1L))
    }
}