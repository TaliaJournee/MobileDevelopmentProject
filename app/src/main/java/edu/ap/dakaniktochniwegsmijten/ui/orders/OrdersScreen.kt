package edu.ap.dakaniktochniwegsmijten.ui.orders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import edu.ap.dakaniktochniwegsmijten.R
import androidx.compose.material3.LinearProgressIndicator

@Composable
fun OrdersScreen(uiState: OrdersUiState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.nav_orders),
                style = MaterialTheme.typography.headlineSmall
            )
        }

        if (uiState.syncFailed) {
            item {
                Text(stringResource(R.string.orders_sync_failed))
            }
        }

        when {
            uiState.isLoading -> item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(stringResource(R.string.orders_loading))
                }
            }
            uiState.loadFailed -> item {
                Text(stringResource(R.string.orders_load_failed))
            }
            uiState.orders.isEmpty() -> item {
                Text(stringResource(R.string.orders_empty))
            }
            else -> items(uiState.orders, key = { it.id }) { order ->
                val statusLabel = when (order.status) {
                    "reserved" -> R.string.orders_status_reserved
                    "collected" -> R.string.orders_status_collected
                    "cancelled" -> R.string.orders_status_cancelled
                    else -> R.string.orders_status_unknown
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(order.bagTitle, style = MaterialTheme.typography.titleMedium)
                        Text(order.storeName)
                        Text(stringResource(statusLabel))
                        Text(stringResource(R.string.bag_details_pickup_code, order.pickupCode))
                    }
                }
            }
        }
    }
}