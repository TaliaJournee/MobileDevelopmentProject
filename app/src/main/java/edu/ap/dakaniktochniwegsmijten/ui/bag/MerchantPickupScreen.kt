package edu.ap.dakaniktochniwegsmijten.ui.bag

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import edu.ap.dakaniktochniwegsmijten.R
import edu.ap.dakaniktochniwegsmijten.data.reservation.MerchantReservation

@Composable
fun MerchantPickupScreen(
    viewModel: MerchantPickupViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    MerchantPickupContent(
        uiState = uiState,
        onBack = onBack,
        onRetry = viewModel::retryLoading,
        onSelectReservation = viewModel::selectReservation,
        onDismissSelection = viewModel::dismissSelection,
        onPickupCodeChange = viewModel::updatePickupCode,
        onConfirmPickup = viewModel::confirmPickup,
        onDismissSuccess = viewModel::dismissSuccess
    )
}

@Composable
internal fun MerchantPickupContent(
    uiState: MerchantPickupUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSelectReservation: (String) -> Unit,
    onDismissSelection: () -> Unit,
    onPickupCodeChange: (String) -> Unit,
    onConfirmPickup: () -> Unit,
    onDismissSuccess: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(
            onClick = onBack,
            enabled = !uiState.isSubmitting
        ) {
            Text(stringResource(R.string.merchant_pickup_back))
        }

        Text(
            text = stringResource(R.string.merchant_pickup_title),
            style = MaterialTheme.typography.headlineSmall
        )

        if (uiState.error == MerchantPickupError.LOAD_FAILED) {
            Text(
                text = stringResource(
                    R.string.merchant_pickup_error_load
                ),
                color = MaterialTheme.colorScheme.error
            )

            Button(onClick = onRetry) {
                Text(
                    stringResource(R.string.merchant_pickup_retry)
                )
            }
        }

        if (
            uiState.error != null &&
            uiState.error != MerchantPickupError.LOAD_FAILED &&
            uiState.selectedReservationId == null
        ) {
            Text(
                text = stringResource(
                    pickupErrorResource(uiState.error)
                ),
                color = MaterialTheme.colorScheme.error
            )
        }

        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            uiState.reservations.isEmpty() -> {
                if (uiState.error != MerchantPickupError.LOAD_FAILED) {
                    Text(
                        text = stringResource(
                            R.string.merchant_pickup_empty
                        )
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(
                        items = uiState.reservations,
                        key = { _, reservation -> reservation.id }
                    ) { index, reservation ->
                        MerchantReservationCard(
                            reservation = reservation,
                            reservationNumber = index + 1,
                            enabled = !uiState.isSubmitting,
                            onSelect = {
                                onSelectReservation(reservation.id)
                            }
                        )
                    }
                }
            }
        }
    }

    if (uiState.selectedReservationId != null) {
        MerchantPickupDialog(
            uiState = uiState,
            onCodeChange = onPickupCodeChange,
            onConfirm = onConfirmPickup,
            onDismiss = onDismissSelection
        )
    }

    if (uiState.collectionSucceeded) {
        AlertDialog(
            onDismissRequest = onDismissSuccess,
            title = {
                Text(
                    stringResource(
                        R.string.merchant_pickup_collected
                    )
                )
            },
            text = {
                Text(
                    stringResource(
                        R.string.merchant_pickup_success
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = onDismissSuccess) {
                    Text(
                        stringResource(
                            R.string.merchant_pickup_dismiss
                        )
                    )
                }
            }
        )
    }
}

@Composable
private fun MerchantReservationCard(
    reservation: MerchantReservation,
    reservationNumber: Int,
    enabled: Boolean,
    onSelect: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(
                    R.string.merchant_pickup_reservation_number,
                    reservationNumber
                ),
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = stringResource(
                    R.string.merchant_pickup_quantity,
                    reservation.quantity
                )
            )

            Text(
                text = stringResource(
                    reservationStatusResource(reservation.status)
                ),
                color = when (reservation.status) {
                    "collected" -> MaterialTheme.colorScheme.primary
                    "cancelled" -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                style = MaterialTheme.typography.labelLarge
            )

            if (reservation.status == "reserved") {
                Button(
                    onClick = onSelect,
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        stringResource(
                            R.string.merchant_pickup_action
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun MerchantPickupDialog(
    uiState: MerchantPickupUiState,
    onCodeChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            if (!uiState.isSubmitting) {
                onDismiss()
            }
        },
        title = {
            Text(
                stringResource(
                    R.string.merchant_pickup_dialog_title
                )
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    stringResource(
                        R.string.merchant_pickup_dialog_description
                    )
                )

                OutlinedTextField(
                    value = uiState.pickupCode,
                    onValueChange = onCodeChange,
                    label = {
                        Text(
                            stringResource(
                                R.string.merchant_pickup_code_label
                            )
                        )
                    },
                    singleLine = true,
                    enabled = !uiState.isSubmitting,
                    isError = uiState.error ==
                            MerchantPickupError.INVALID_CODE ||
                            uiState.error ==
                            MerchantPickupError.INCORRECT_CODE,
                    keyboardOptions = KeyboardOptions(
                        capitalization =
                            KeyboardCapitalization.Characters
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                uiState.error?.let { error ->
                    Text(
                        text = stringResource(
                            pickupErrorResource(error)
                        ),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !uiState.isSubmitting
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (uiState.isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }

                    Text(
                        stringResource(
                            R.string.merchant_pickup_confirm
                        )
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !uiState.isSubmitting
            ) {
                Text(
                    stringResource(
                        R.string.merchant_pickup_cancel
                    )
                )
            }
        }
    )
}

@StringRes
private fun reservationStatusResource(status: String): Int =
    when (status) {
        "reserved" -> R.string.merchant_pickup_reserved
        "collected" -> R.string.merchant_pickup_collected
        "cancelled" -> R.string.merchant_pickup_cancelled
        else -> R.string.merchant_pickup_unknown_status
    }

@StringRes
private fun pickupErrorResource(error: MerchantPickupError): Int =
    when (error) {
        MerchantPickupError.LOAD_FAILED ->
            R.string.merchant_pickup_error_load

        MerchantPickupError.INVALID_CODE ->
            R.string.merchant_pickup_error_invalid_code

        MerchantPickupError.INCORRECT_CODE ->
            R.string.merchant_pickup_error_incorrect_code

        MerchantPickupError.RESERVATION_UNAVAILABLE ->
            R.string.merchant_pickup_error_unavailable

        MerchantPickupError.COLLECTION_FAILED ->
            R.string.merchant_pickup_error_collection
    }