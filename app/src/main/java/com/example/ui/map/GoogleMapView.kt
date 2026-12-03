package com.example.ui.map

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.example.model.DriverVehicleType
import com.example.model.LatLngPoint
import com.example.model.RouteTrack
import com.example.model.TrafficAgent
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.JointType
import com.google.android.gms.maps.model.RoundCap
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState

@Composable
fun GoogleMapView(
    center: LatLngPoint,
    zoom: Float,
    routeTrack: RouteTrack?,
    showRealTrafficLayer: Boolean,
    showMixedTrafficSim: Boolean,
    hasLocationPermission: Boolean,
    trafficAgents: List<TrafficAgent>,
    fromPoint: LatLngPoint?,
    toPoint: LatLngPoint?,
    isDriving: Boolean,
    followDriver: Boolean,
    driverPoint: LatLngPoint?,
    driverBearingDeg: Float,
    driverVehicleType: DriverVehicleType,
    onMapTap: (LatLngPoint) -> Unit,
    onAgentTap: (TrafficAgent) -> Unit,
    modifier: Modifier = Modifier
) {
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(center.toGoogleLatLng(), zoom)
    }

    LaunchedEffect(center, zoom, isDriving, followDriver, driverBearingDeg) {
        if (isDriving && followDriver && driverPoint != null) {
            cameraPositionState.animate(
                CameraUpdateFactory.newCameraPosition(
                    CameraPosition.Builder()
                        .target(driverPoint.toGoogleLatLng())
                        .zoom(zoom.coerceAtLeast(16.8f))
                        .bearing(driverBearingDeg)
                        .tilt(45f)
                        .build()
                ),
                durationMs = 280
            )
        } else if (!isDriving) {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(center.toGoogleLatLng(), zoom),
                durationMs = 450
            )
        }
    }

    val routeLatLngs = remember(routeTrack) {
        routeTrack?.points?.map { it.toGoogleLatLng() }.orEmpty()
    }

    GoogleMap(
        modifier = modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        properties = MapProperties(
            isTrafficEnabled = showRealTrafficLayer,
            isMyLocationEnabled = hasLocationPermission
        ),
        uiSettings = MapUiSettings(
            zoomControlsEnabled = false,
            myLocationButtonEnabled = false,
            compassEnabled = true
        ),
        onMapClick = { latLng ->
            onMapTap(LatLngPoint(latLng.latitude, latLng.longitude))
        }
    ) {
        if (routeLatLngs.size >= 2) {
            Polyline(
                points = routeLatLngs,
                color = Color(0xFF0F172A),
                width = 18f,
                startCap = RoundCap(),
                endCap = RoundCap(),
                jointType = JointType.ROUND
            )
            Polyline(
                points = routeLatLngs,
                color = Color(0xFF0284C7),
                width = 11f,
                startCap = RoundCap(),
                endCap = RoundCap(),
                jointType = JointType.ROUND
            )
        }

        fromPoint?.let { fp ->
            Marker(
                state = MarkerState(position = fp.toGoogleLatLng()),
                title = "From (Start)",
                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)
            )
        }

        toPoint?.let { tp ->
            Marker(
                state = MarkerState(position = tp.toGoogleLatLng()),
                title = "To (Destination)",
                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)
            )
        }

        if (showMixedTrafficSim) {
            trafficAgents.forEach { agent ->
                val descriptor = remember(agent.type, agent.colorVariant) {
                    TrafficGraphics.getGoogleMarkerDescriptor(agent.type, agent.colorVariant)
                }
                Marker(
                    state = MarkerState(position = LatLngPoint(agent.lat, agent.lng).toGoogleLatLng()),
                    icon = descriptor,
                    anchor = Offset(0.5f, 0.5f),
                    rotation = agent.bearingDeg,
                    flat = true,
                    title = "${agent.type.displayName} (${agent.currentSpeedKmh.toInt()} km/h)",
                    onClick = {
                        onAgentTap(agent)
                        true
                    }
                )
            }
        }

        if (isDriving && driverPoint != null) {
            val driverIcon = remember(driverVehicleType) {
                TrafficGraphics.getDriverBitmapDescriptor(driverVehicleType)
            }
            Marker(
                state = MarkerState(position = driverPoint.toGoogleLatLng()),
                icon = driverIcon,
                anchor = Offset(0.5f, 0.5f),
                rotation = driverBearingDeg,
                flat = true,
                title = "You (${driverVehicleType.label})"
            )
        }
    }
}
