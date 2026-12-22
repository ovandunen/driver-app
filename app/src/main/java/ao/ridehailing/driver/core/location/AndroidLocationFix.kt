package ao.ridehailing.driver.core.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidLocationFix @Inject constructor(
    @ApplicationContext context: Context,
) : LocationFix, LocationListener {
    private val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    @Volatile private var last: GeoFix? = null

    init {
        listen()
    }

    override fun current(): GeoFix? = last ?: lastKnown()

    override fun onLocationChanged(location: Location) {
        last = GeoFix(location.latitude, location.longitude)
    }

    @Deprecated("Deprecated in Java")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

    override fun onProviderEnabled(provider: String) = Unit

    override fun onProviderDisabled(provider: String) = Unit

    @SuppressLint("MissingPermission")
    private fun listen() {
        runCatching {
            manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2_000L, 5f, this)
        }
        runCatching {
            manager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 2_000L, 5f, this)
        }
        lastKnown()
    }

    @SuppressLint("MissingPermission")
    private fun lastKnown(): GeoFix? {
        val gps = runCatching { manager.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull()
        val network = runCatching { manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
        val chosen = gps ?: network ?: return last
        val fix = GeoFix(chosen.latitude, chosen.longitude)
        last = fix
        return fix
    }
}
