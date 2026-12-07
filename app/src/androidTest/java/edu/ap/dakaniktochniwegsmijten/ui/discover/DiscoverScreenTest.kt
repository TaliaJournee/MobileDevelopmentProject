package edu.ap.dakaniktochniwegsmijten.ui.discover

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.google.firebase.Timestamp
import com.google.firebase.firestore.GeoPoint
import edu.ap.dakaniktochniwegsmijten.data.bag.CustomerBagSummary
import org.junit.Rule
import org.junit.Test

class DiscoverScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun clearingCategoryKeepsSelectedDistance() {
        val bakeryBag = CustomerBagSummary(
            id = "bread-bag",
            storeId = "bakery",
            storeName = "Test Bakery",
            title = "Broodpakket",
            price = 4.0,
            originalValue = 12.0,
            quantityLeft = 1,
            pickupStart = Timestamp(1_800_000_000L, 0),
            pickupEnd = Timestamp(1_800_003_600L, 0),
            location = GeoPoint(51.20, 4.40),
            photoBase64 = ""
        )
        val supermarketBag = bakeryBag.copy(
            id = "fruit-bag",
            storeId = "supermarket",
            storeName = "Test Market",
            title = "Fruitpakket"
        )

        composeRule.setContent {
            DiscoverScreen(
                uiState = DiscoverUiState(municipality = "Antwerpen"),
                nearbyBagsState = NearbyBagsUiState(
                    bags = listOf(
                        NearbyBag(bakeryBag, distanceMeters = 5_000.0),
                        NearbyBag(supermarketBag, distanceMeters = 7_000.0)
                    )
                ),
                storeCategories = mapOf(
                    "bakery" to "Bakkerij",
                    "supermarket" to "Supermarkt"
                ),
                hasSelectedLocation = true,
                storeFilter = null,
                onShowAllStores = {},
                onBagSelected = {}
            )
        }

        composeRule.onNodeWithText("Supermarkt").performClick()
        composeRule.onNodeWithText("Fruitpakket").assertIsDisplayed()
        composeRule.onNodeWithText("Broodpakket").assertDoesNotExist()

        composeRule.onNodeWithText("5 km").performClick()
        composeRule.onNodeWithText("Er zijn momenteel geen beschikbare pakketten.")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Alle categorieën").performClick()
        composeRule.onNodeWithText("Broodpakket").assertIsDisplayed()
        composeRule.onNodeWithText("Fruitpakket").assertDoesNotExist()

        composeRule.onNodeWithText("Supermarkt").performClick()
        composeRule.onNodeWithText("Onbeperkt").performClick()
        composeRule.onNodeWithText("Fruitpakket").assertIsDisplayed()
    }
}