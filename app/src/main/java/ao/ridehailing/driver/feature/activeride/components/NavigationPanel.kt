package ao.ridehailing.driver.feature.activeride.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ao.ridehailing.driver.R
import ao.ridehailing.driver.core.map.DriverMap

@Composable
fun NavigationPanel(eta: String, lat: Double, lng: Double) {
    Column {
        Text(stringResource(R.string.nav_eta, eta))
        DriverMap(lat, lng, Modifier.fillMaxWidth().height(240.dp))
    }
}
