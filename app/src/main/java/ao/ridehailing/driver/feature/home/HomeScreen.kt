package ao.ridehailing.driver.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ao.ridehailing.driver.BuildConfig
import ao.ridehailing.driver.R
import ao.ridehailing.driver.core.location.LocationFix
import ao.ridehailing.driver.core.map.DriverMap
import ao.ridehailing.driver.core.mqtt.MqttConnectionManager
import ao.ridehailing.driver.feature.home.components.HeatmapOverlay
import ao.ridehailing.driver.feature.rideoffer.RideOfferOverlay
import ao.ridehailing.driver.feature.rideoffer.RideOfferViewModel

@Composable
fun HomeScreen(
    driverId: String,
    zones: List<ao.ridehailing.driver.feature.home.components.DemandZone> = emptyList(),
    onZone: (String) -> Unit = {},
    onOpen: (String) -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
    offers: RideOfferViewModel = hiltViewModel(),
    mqtt: MqttConnectionManager = hiltMqtt(),
    location: LocationFix = hiltLocation(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val online = state is HomeState.Online || state is HomeState.GoingOnline
    val fix = location.current()
    LaunchedEffect(mqtt) {
        mqtt.messages.collect { message ->
            if (message.topic.endsWith("/ride-offers")) offers.onMessage(message.body)
        }
    }
    LaunchedEffect(online) {
        while (online) {
            offers.tick()
            kotlinx.coroutines.delay(1_000)
        }
    }
    Column(Modifier.fillMaxSize()) {
        if (BuildConfig.DEV_BYPASS_LOGIN) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFFC107))
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "DEV MODE — LOGIN BYPASSED (driver ${BuildConfig.DEV_DRIVER_ID})",
                    color = Color.Black,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                "${BuildConfig.DEV_DRIVER_NAME} · 4.8 · LD-0000-XX · Dev Car",
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
        }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            DriverMap(fix?.lat ?: -8.8390, fix?.lng ?: 13.2894, Modifier.fillMaxSize())
        }
        Column(Modifier.padding(24.dp)) {
            Text(if (online) stringResource(R.string.home_online_status) else stringResource(R.string.home_offline_title))
            Switch(
                checked = online,
                onCheckedChange = { checked ->
                    if (checked) viewModel.goOnline(driverId) else viewModel.goOffline(driverId)
                },
            )
            if (state is HomeState.Error) Text((state as HomeState.Error).message)
            if (online) HeatmapOverlay(zones, onZone)
            RideOfferOverlay(driverId, offers) { rideId -> onOpen("activeRide/$rideId") }
            Button(onClick = { onOpen("onboarding") }) { Text(stringResource(R.string.onboarding_documents)) }
            Button(onClick = { onOpen("earnings") }) { Text(stringResource(R.string.earnings_title)) }
            Button(onClick = { onOpen("wallet") }) { Text(stringResource(R.string.wallet_title)) }
            Button(onClick = { onOpen("referral") }) { Text(stringResource(R.string.referral_title)) }
        }
    }
}

@Composable
private fun hiltMqtt(): MqttConnectionManager {
    val context = androidx.compose.ui.platform.LocalContext.current
    val app = context.applicationContext as ao.ridehailing.driver.RideHailingApp
    return dagger.hilt.android.EntryPointAccessors.fromApplication(
        app,
        DriverHomeEntryPoint::class.java,
    ).mqtt()
}

@Composable
private fun hiltLocation(): LocationFix {
    val context = androidx.compose.ui.platform.LocalContext.current
    val app = context.applicationContext as ao.ridehailing.driver.RideHailingApp
    return dagger.hilt.android.EntryPointAccessors.fromApplication(
        app,
        DriverHomeEntryPoint::class.java,
    ).location()
}

@dagger.hilt.EntryPoint
@dagger.hilt.InstallIn(dagger.hilt.components.SingletonComponent::class)
interface DriverHomeEntryPoint {
    fun mqtt(): MqttConnectionManager
    fun location(): LocationFix
}
