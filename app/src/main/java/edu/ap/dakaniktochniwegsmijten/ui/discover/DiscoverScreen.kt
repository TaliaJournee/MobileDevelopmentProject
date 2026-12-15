package edu.ap.dakaniktochniwegsmijten.ui.discover

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import edu.ap.dakaniktochniwegsmijten.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.text.style.TextDecoration
import android.text.format.DateFormat
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator

@Composable
fun DiscoverScreen(
    uiState: DiscoverUiState,
    nearbyBagsState: NearbyBagsUiState,
    storeCategories: Map<String, String>,
    hasSelectedLocation: Boolean,
    storeFilter: String?,
    onShowAllStores: () -> Unit,
    onBagSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val municipality = uiState.municipality
    var maxDistanceKm by rememberSaveable { mutableStateOf<Int?>(null) }
    val maxDistanceMeters = maxDistanceKm?.times(1_000.0)
    var selectedCategory by rememberSaveable { mutableStateOf<String?>(null) }
    val categoryOptions = (storeCategories.values + listOfNotNull(selectedCategory))
        .distinct()
        .sorted()

    val visibleBags = nearbyBagsState.bags.filter { nearbyBag ->
        val matchesStore = storeFilter == null || nearbyBag.bag.storeId == storeFilter
        val matchesDistance = maxDistanceMeters == null ||
                nearbyBag.distanceMeters <= maxDistanceMeters
        val matchesCategory = selectedCategory == null ||
                storeCategories[nearbyBag.bag.storeId] == selectedCategory
        matchesStore && matchesDistance && matchesCategory
    }
    val timeFormat = DateFormat.getTimeFormat(LocalContext.current)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = if (municipality != null) {
                stringResource(R.string.discover_nearby_municipality, municipality)
            } else {
                stringResource(R.string.nav_discover)
            },
            style = MaterialTheme.typography.headlineSmall
        )

        if (municipality == null) {
            val messageRes = when {
                uiState.isLookingUpMunicipality -> R.string.discover_loading_municipality
                uiState.municipalityUnavailable -> R.string.discover_municipality_unavailable
                else -> R.string.discover_choose_location
            }

            Text(
                text = stringResource(messageRes),
                modifier = Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        }

        if (hasSelectedLocation) {
            Text(
                text = stringResource(R.string.discover_max_distance),
                modifier = Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.labelLarge
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(null, 1, 5, 10).forEach { distanceKm ->
                    FilterChip(
                        selected = maxDistanceKm == distanceKm,
                        onClick = { maxDistanceKm = distanceKm },
                        label = {
                            Text(
                                text = if (distanceKm == null) {
                                    stringResource(R.string.discover_distance_unlimited)
                                } else {
                                    stringResource(R.string.discover_distance_km, distanceKm)
                                }
                            )
                        }
                    )
                }
            }
            if (categoryOptions.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.store_category_label),
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.labelLarge
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text(stringResource(R.string.discover_all_categories)) }
                    )

                    categoryOptions.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category) }
                        )
                    }
                }
            }
            if (storeFilter != null) {
                TextButton(onClick = onShowAllStores) {
                    Text(stringResource(R.string.discover_show_all_stores))
                }
            }
            val statusRes = when {
                nearbyBagsState.isLoading -> R.string.discover_bags_loading
                nearbyBagsState.loadFailed -> R.string.discover_bags_load_failed
                visibleBags.isEmpty() -> R.string.discover_bags_empty
                else -> null
            }

            if (statusRes != null) {
                if (nearbyBagsState.isLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    )
                }
                Text(
                    text = stringResource(statusRes),
                    modifier = Modifier.padding(top = 16.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = visibleBags,
                        key = { it.bag.id }
                    ) { nearbyBag ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onBagSelected(nearbyBag.bag.id) }
                        ) {
                            BagThumbnail(photoBase64 = nearbyBag.bag.photoBase64)
                            Text(
                                text = nearbyBag.bag.title,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = nearbyBag.bag.storeName,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = stringResource(R.string.discover_bag_price, nearbyBag.bag.price),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(
                                    R.string.discover_bag_original_value,
                                    nearbyBag.bag.originalValue
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                textDecoration = TextDecoration.LineThrough
                            )
                            Text(
                                text = stringResource(
                                    R.string.discover_bag_pickup_window,
                                    timeFormat.format(nearbyBag.bag.pickupStart.toDate()),
                                    timeFormat.format(nearbyBag.bag.pickupEnd.toDate())
                                ),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = stringResource(
                                    R.string.discover_bag_distance,
                                    nearbyBag.distanceMeters / 1_000.0
                                ),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = stringResource(
                                    R.string.discover_bag_quantity_left,
                                    nearbyBag.bag.quantityLeft
                                ),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }
}