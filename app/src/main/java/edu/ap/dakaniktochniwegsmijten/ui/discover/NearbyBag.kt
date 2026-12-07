package edu.ap.dakaniktochniwegsmijten.ui.discover

import com.google.firebase.Timestamp
import edu.ap.dakaniktochniwegsmijten.data.bag.CustomerBagSummary
import org.osmdroid.util.GeoPoint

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