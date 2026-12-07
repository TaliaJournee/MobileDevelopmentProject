package edu.ap.dakaniktochniwegsmijten.ui.bag

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import edu.ap.dakaniktochniwegsmijten.data.bag.MerchantBagSummary
import org.junit.Rule
import org.junit.Test

class MerchantBagsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun visibleBagShowsUpdatedReservationCount() {
        val bag = MerchantBagSummary(
            id = "bag-1",
            title = "Avondpakket",
            reservationCount = 0
        )
        val uiState = mutableStateOf(MerchantBagsUiState.Loaded(listOf(bag)))

        composeRule.setContent {
            MerchantBagsScreen(
                uiState = uiState.value,
                onCreateBagClick = {}
            )
        }

        composeRule.onNodeWithText("0 reservaties").assertIsDisplayed()

        composeRule.runOnIdle {
            uiState.value = MerchantBagsUiState.Loaded(
                listOf(bag.copy(reservationCount = 1))
            )
        }

        composeRule.onNodeWithText("1 reservatie").assertIsDisplayed()
        composeRule.onNodeWithText("0 reservaties").assertDoesNotExist()
    }
}