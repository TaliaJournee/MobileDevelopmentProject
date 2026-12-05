package edu.ap.dakaniktochniwegsmijten.ui.bag

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import edu.ap.dakaniktochniwegsmijten.R
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType

@Composable
fun CreateBagScreen(
    viewModel: CreateBagViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.create_bag_heading),
            style = MaterialTheme.typography.headlineSmall
        )

        OutlinedTextField(
            value = uiState.title,
            onValueChange = viewModel::updateTitle,
            label = { Text(stringResource(R.string.create_bag_title_label)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = uiState.description,
            onValueChange = viewModel::updateDescription,
            label = { Text(stringResource(R.string.create_bag_description_label)) },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3
        )

        OutlinedTextField(
            value = uiState.priceInput,
            onValueChange = viewModel::updatePrice,
            isError = uiState.hasInvalidPrice,
            supportingText = if (uiState.hasInvalidPrice) {
                { Text(stringResource(R.string.create_bag_invalid_price)) }
            } else {
                null
            },
            label = { Text(stringResource(R.string.create_bag_price_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = uiState.originalValueInput,
            onValueChange = viewModel::updateOriginalValue,
            isError = uiState.hasInvalidOriginalValue,
            supportingText = if (uiState.hasInvalidOriginalValue) {
                { Text(stringResource(R.string.create_bag_invalid_price)) }
            } else {
                null
            },
            label = { Text(stringResource(R.string.create_bag_original_value_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = uiState.quantityInput,
            onValueChange = viewModel::updateQuantity,
            isError = uiState.hasInvalidQuantity,
            supportingText = if (uiState.hasInvalidQuantity) {
                { Text(stringResource(R.string.create_bag_invalid_quantity)) }
            } else {
                null
            },
            label = { Text(stringResource(R.string.create_bag_quantity_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = stringResource(R.string.create_bag_pickup_heading),
            style = MaterialTheme.typography.titleMedium
        )

        OutlinedTextField(
            value = uiState.pickupStartInput,
            onValueChange = viewModel::updatePickupStart,
            isError = uiState.hasInvalidPickupStart,
            supportingText = if (uiState.hasInvalidPickupStart) {
                { Text(stringResource(R.string.create_bag_invalid_time)) }
            } else {
                null
            },
            label = { Text(stringResource(R.string.create_bag_pickup_start_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        val pickupEndError = when {
            uiState.hasInvalidPickupEnd -> R.string.create_bag_invalid_time
            uiState.hasInvalidPickupOrder -> R.string.create_bag_invalid_pickup_order
            else -> null
        }

        OutlinedTextField(
            value = uiState.pickupEndInput,
            onValueChange = viewModel::updatePickupEnd,
            isError = pickupEndError != null,
            supportingText = if (pickupEndError != null) {
                { Text(stringResource(pickupEndError)) }
            } else {
                null
            },
            label = { Text(stringResource(R.string.create_bag_pickup_end_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}