package edu.ap.dakaniktochniwegsmijten.ui.bag

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import edu.ap.dakaniktochniwegsmijten.R
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton

@Composable
fun MerchantBagsScreen(
    uiState: MerchantBagsUiState,
    onCreateBagClick: () -> Unit,
    modifier: Modifier = Modifier,
    onReservationsClick: (String) -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.merchant_bags_title),
            style = MaterialTheme.typography.headlineMedium
        )

        Button(
            onClick = onCreateBagClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.create_bag_heading))
        }

        when (uiState) {
            MerchantBagsUiState.Loading -> CircularProgressIndicator()

            MerchantBagsUiState.Error -> Text(
                text = stringResource(R.string.merchant_bags_load_error),
                color = MaterialTheme.colorScheme.error
            )

            is MerchantBagsUiState.Loaded -> {
                if (uiState.bags.isEmpty()) {
                    Text(stringResource(R.string.merchant_bags_empty))
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth()) {
                        items(uiState.bags, key = { bag -> bag.id }) { bag ->
                            ListItem(
                                headlineContent = { Text(bag.title) },
                                supportingContent = {
                                    Text(
                                        pluralStringResource(
                                            R.plurals.merchant_bags_reservation_count,
                                            bag.reservationCount,
                                            bag.reservationCount
                                        )
                                    )
                                },
                                trailingContent = {
                                    TextButton(
                                        onClick = {
                                            onReservationsClick(bag.id)
                                        }
                                    ) {
                                        Text(
                                            stringResource(
                                                R.string.merchant_pickup_open
                                            )
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}