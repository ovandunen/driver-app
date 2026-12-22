package ao.ridehailing.driver.core.map

import android.os.Bundle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import ao.ridehailing.driver.BuildConfig
import org.maplibre.android.MapLibre
import org.maplibre.android.WellKnownTileServer
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Point

private const val STREETS =
    "https://api.maptiler.com/maps/streets-v2-dark/style.json?key="

@Composable
fun DriverMap(
    lat: Double,
    lng: Double,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val targetNow by rememberUpdatedState(LatLng(lat, lng))
    val mapView = remember {
        MapLibre.getInstance(context, BuildConfig.MAPTILER_API_KEY, WellKnownTileServer.MapTiler)
        MapView(context)
    }
    DisposableEffect(lifecycle, mapView) {
        val observer = object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) = mapView.onStart()
            override fun onResume(owner: LifecycleOwner) = mapView.onResume()
            override fun onPause(owner: LifecycleOwner) = mapView.onPause()
            override fun onStop(owner: LifecycleOwner) = mapView.onStop()
        }
        mapView.onCreate(Bundle())
        mapView.onStart()
        mapView.onResume()
        lifecycle.addObserver(observer)
        mapView.getMapAsync { map ->
            map.setStyle(Style.Builder().fromUri(STREETS + BuildConfig.MAPTILER_API_KEY)) { style ->
                style.addSource(GeoJsonSource("me"))
                style.addLayer(
                    CircleLayer("me-layer", "me").withProperties(
                        PropertyFactory.circleRadius(8f),
                        PropertyFactory.circleColor("#1A73E8"),
                        PropertyFactory.circleStrokeWidth(2f),
                        PropertyFactory.circleStrokeColor("#FFFFFF"),
                    ),
                )
                style.getSourceAs<GeoJsonSource>("me")
                    ?.setGeoJson(Point.fromLngLat(targetNow.longitude, targetNow.latitude))
                map.cameraPosition = CameraPosition.Builder().target(targetNow).zoom(14.0).build()
            }
        }
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }
    Box(modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { view ->
                view.getMapAsync { map ->
                    val style = map.style ?: return@getMapAsync
                    style.getSourceAs<GeoJsonSource>("me")
                        ?.setGeoJson(Point.fromLngLat(targetNow.longitude, targetNow.latitude))
                    map.cameraPosition = CameraPosition.Builder()
                        .target(targetNow)
                        .zoom(map.cameraPosition.zoom.coerceAtLeast(14.0))
                        .build()
                }
            },
        )
        Text(
            "© OpenStreetMap © MapTiler",
            fontSize = 10.sp,
            modifier = Modifier.align(Alignment.BottomStart).padding(6.dp),
        )
    }
}
