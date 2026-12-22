package ao.ridehailing.driver.feature.rideoffer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ao.ridehailing.driver.R
import ao.ridehailing.driver.core.money.AoaFormat

@Composable
fun RideOfferOverlay(
    driverId: String = "",
    viewModel: RideOfferViewModel = hiltViewModel(),
    onAccepted: (String) -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BackHandler { }
    val showing = state as? OfferUi.Showing
    if (showing == null) {
        if (state is OfferUi.Accepted) {
            androidx.compose.runtime.LaunchedEffect(state) {
                val accepted = viewModel.acceptedRideId
                if (!accepted.isNullOrBlank()) onAccepted(accepted)
            }
        }
        return
    }
    val offer = showing.offer
    Column(Modifier.padding(24.dp)) {
        Text(stringResource(R.string.ride_offer_title))
        Text(stringResource(R.string.ride_offer_seconds, showing.seconds))
        Text(stringResource(R.string.ride_offer_pickup))
        Text(offer.pickupAddress)
        Text(stringResource(R.string.ride_offer_destination))
        Text(offer.destinationAddress)
        Text(offer.distanceKm.toString())
        Text(offer.durationMin.toString())
        Text(stringResource(R.string.ride_offer_payout_label))
        Text(AoaFormat.format(offer.payoutAoa))
        Text(offer.passengerRating.toString())
        Row(Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = viewModel::decline, Modifier.weight(1f)) {
                Text(stringResource(R.string.ride_offer_decline))
            }
            Button(onClick = { viewModel.accept(driverId) }, Modifier.weight(1f)) {
                Text(stringResource(R.string.ride_offer_accept))
            }
        }
    }
}
