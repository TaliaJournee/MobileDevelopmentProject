package edu.ap.dakaniktochniwegsmijten.ui.bag

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import edu.ap.dakaniktochniwegsmijten.data.reservation.MerchantReservation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MerchantPickupScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val reservation = MerchantReservation(
        id = "reservation-1",
        bagId = "bag-1",
        quantity = 2,
        status = "reserved"
    )

    @Test
    fun emptyReservationsShowsEmptyMessage() {
        composeRule.setContent {
            MerchantPickupContent(
                uiState = MerchantPickupUiState(
                    isLoading = false
                ),
                onBack = {},
                onRetry = {},
                onSelectReservation = {},
                onDismissSelection = {},
                onPickupCodeChange = {},
                onConfirmPickup = {},
                onDismissSuccess = {}
            )
        }

        composeRule.onNodeWithText(
            "Er zijn nog geen reservaties voor dit pakket."
        ).assertIsDisplayed()
    }

    @Test
    fun reservedOrderShowsQuantityAndPickupAction() {
        var selectedId: String? = null

        composeRule.setContent {
            MerchantPickupContent(
                uiState = MerchantPickupUiState(
                    reservations = listOf(reservation),
                    isLoading = false
                ),
                onBack = {},
                onRetry = {},
                onSelectReservation = {
                    selectedId = it
                },
                onDismissSelection = {},
                onPickupCodeChange = {},
                onConfirmPickup = {},
                onDismissSuccess = {}
            )
        }

        composeRule.onNodeWithText(
            "Aantal pakketten: 2"
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            "Gereserveerd"
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            "Markeer als opgehaald"
        ).performClick()

        composeRule.runOnIdle {
            assertEquals(reservation.id, selectedId)
        }
    }

    @Test
    fun collectedAndCancelledOrdersHaveNoPickupAction() {
        composeRule.setContent {
            MerchantPickupContent(
                uiState = MerchantPickupUiState(
                    reservations = listOf(
                        reservation.copy(
                            status = "collected"
                        ),
                        reservation.copy(
                            id = "reservation-2",
                            status = "cancelled"
                        )
                    ),
                    isLoading = false
                ),
                onBack = {},
                onRetry = {},
                onSelectReservation = {},
                onDismissSelection = {},
                onPickupCodeChange = {},
                onConfirmPickup = {},
                onDismissSuccess = {}
            )
        }

        composeRule.onNodeWithText(
            "Opgehaald"
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            "Geannuleerd"
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            "Markeer als opgehaald"
        ).assertDoesNotExist()
    }

    @Test
    fun pickupDialogAcceptsCodeAndConfirmation() {
        val uiState = mutableStateOf(
            MerchantPickupUiState(
                reservations = listOf(reservation),
                isLoading = false,
                selectedReservationId = reservation.id
            )
        )

        var confirmed = false

        composeRule.setContent {
            MerchantPickupContent(
                uiState = uiState.value,
                onBack = {},
                onRetry = {},
                onSelectReservation = {},
                onDismissSelection = {},
                onPickupCodeChange = {
                    uiState.value = uiState.value.copy(
                        pickupCode = it
                    )
                },
                onConfirmPickup = {
                    confirmed = true
                },
                onDismissSuccess = {}
            )
        }

        composeRule.onNodeWithText(
            "Ophaling bevestigen"
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            "Ophaalcode"
        ).performTextInput("ABC234")

        composeRule.onNodeWithText(
            "Bevestig ophalen"
        ).performClick()

        composeRule.runOnIdle {
            assertEquals(
                "ABC234",
                uiState.value.pickupCode
            )
            assertTrue(confirmed)
        }
    }

    @Test
    fun incorrectCodeShowsErrorAndPreservesInput() {
        composeRule.setContent {
            MerchantPickupContent(
                uiState = MerchantPickupUiState(
                    reservations = listOf(reservation),
                    isLoading = false,
                    selectedReservationId = reservation.id,
                    pickupCode = "WRONG1",
                    error = MerchantPickupError.INCORRECT_CODE
                ),
                onBack = {},
                onRetry = {},
                onSelectReservation = {},
                onDismissSelection = {},
                onPickupCodeChange = {},
                onConfirmPickup = {},
                onDismissSuccess = {}
            )
        }

        composeRule.onNodeWithText(
            "De ingevoerde ophaalcode is niet correct."
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            "WRONG1"
        ).assertIsDisplayed()
    }

    @Test
    fun submittingDisablesConfirmationAndCancellation() {
        composeRule.setContent {
            MerchantPickupContent(
                uiState = MerchantPickupUiState(
                    reservations = listOf(reservation),
                    isLoading = false,
                    selectedReservationId = reservation.id,
                    pickupCode = "ABC234",
                    isSubmitting = true
                ),
                onBack = {},
                onRetry = {},
                onSelectReservation = {},
                onDismissSelection = {},
                onPickupCodeChange = {},
                onConfirmPickup = {},
                onDismissSuccess = {}
            )
        }

        composeRule.onNodeWithText(
            "Bevestig ophalen"
        ).assertIsNotEnabled()

        composeRule.onNodeWithText(
            "Annuleren"
        ).assertIsNotEnabled()
    }

    @Test
    fun updatedReservationStatusRemovesPickupAction() {
        val uiState = mutableStateOf(
            MerchantPickupUiState(
                reservations = listOf(reservation),
                isLoading = false
            )
        )

        composeRule.setContent {
            MerchantPickupContent(
                uiState = uiState.value,
                onBack = {},
                onRetry = {},
                onSelectReservation = {},
                onDismissSelection = {},
                onPickupCodeChange = {},
                onConfirmPickup = {},
                onDismissSuccess = {}
            )
        }

        composeRule.onNodeWithText(
            "Markeer als opgehaald"
        ).assertIsDisplayed()

        composeRule.runOnIdle {
            uiState.value = uiState.value.copy(
                reservations = listOf(
                    reservation.copy(
                        status = "collected"
                    )
                )
            )
        }

        composeRule.onNodeWithText(
            "Opgehaald"
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            "Markeer als opgehaald"
        ).assertDoesNotExist()
    }

    @Test
    fun successfulCollectionShowsConfirmation() {
        var dismissed = false

        composeRule.setContent {
            MerchantPickupContent(
                uiState = MerchantPickupUiState(
                    reservations = listOf(
                        reservation.copy(
                            status = "collected"
                        )
                    ),
                    isLoading = false,
                    collectionSucceeded = true
                ),
                onBack = {},
                onRetry = {},
                onSelectReservation = {},
                onDismissSelection = {},
                onPickupCodeChange = {},
                onConfirmPickup = {},
                onDismissSuccess = {
                    dismissed = true
                }
            )
        }

        composeRule.onNodeWithText(
            "De reservatie is succesvol als opgehaald gemarkeerd."
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            "Sluiten"
        ).performClick()

        composeRule.runOnIdle {
            assertTrue(dismissed)
        }
    }
}