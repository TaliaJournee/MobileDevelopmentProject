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

@Composable
fun DiscoverScreen(
    uiState: DiscoverUiState,
    modifier: Modifier = Modifier
) {
    val municipality = uiState.municipality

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
    }
}