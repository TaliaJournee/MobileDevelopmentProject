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
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.height
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage

@Composable
fun CreateBagScreen(
    ownerId: String,
    viewModel: CreateBagViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    val isPublishing = uiState.publishStatus == BagPublishStatus.Publishing
    val isPublished = uiState.publishStatus == BagPublishStatus.Published
    val canEdit = !isPublishing && !isPublished
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.selectPhoto(uri.toString())
        }
    }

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
            readOnly = !canEdit,
            label = { Text(stringResource(R.string.create_bag_title_label)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = uiState.description,
            onValueChange = viewModel::updateDescription,
            readOnly = !canEdit,
            label = { Text(stringResource(R.string.create_bag_description_label)) },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3
        )

        OutlinedButton(
            onClick = {
                photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            enabled = canEdit,
            modifier = Modifier.fillMaxWidth()
        ) {
            val label = if (uiState.selectedPhotoUri == null) {
                R.string.create_bag_choose_photo
            } else {
                R.string.create_bag_change_photo
            }
            Text(stringResource(label))
        }

        uiState.selectedPhotoUri?.let { uri ->
            AsyncImage(
                model = uri,
                contentDescription = stringResource(R.string.create_bag_photo_preview),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            )
        }

        OutlinedTextField(
            value = uiState.priceInput,
            onValueChange = viewModel::updatePrice,
            readOnly = !canEdit,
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
            readOnly = !canEdit,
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
            readOnly = !canEdit,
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
            readOnly = !canEdit,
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
            readOnly = !canEdit,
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

        Button(
            onClick = { viewModel.publishBag(ownerId) },
            enabled = canEdit,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                stringResource(
                    if (isPublishing) R.string.create_bag_publishing
                    else R.string.create_bag_publish
                )
            )
        }

        if (isPublishing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        val messageRes = when (uiState.publishStatus) {
            BagPublishStatus.InvalidForm -> R.string.create_bag_invalid_form
            BagPublishStatus.StoreMissing -> R.string.create_bag_store_missing
            BagPublishStatus.Failed -> R.string.create_bag_publish_failed
            BagPublishStatus.Published -> R.string.create_bag_published
            BagPublishStatus.Idle, BagPublishStatus.Publishing -> null
        }

        if (messageRes != null) {
            Text(
                text = stringResource(messageRes),
                color = if (isPublished) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.error
            )
        }
    }
}