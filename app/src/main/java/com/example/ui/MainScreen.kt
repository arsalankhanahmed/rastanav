package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.PinDrop
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.SampleRoutes
import com.example.model.ActiveSearchField
import com.example.model.DrivingTimeOfDay
import com.example.model.GearMode
import com.example.model.ManualGear
import com.example.model.MapEngineMode
import com.example.model.MapPickMode
import com.example.model.TrafficEntityType
import com.example.model.TransmissionType
import com.example.ui.components.AccidentAlertOverlay
import com.example.ui.components.DrivingTopLeftBanner
import com.example.ui.components.DrivingTopRightControls
import com.example.ui.components.EntityMiniPreview
import com.example.ui.components.LandscapeDrivingCockpitBar
import com.example.ui.components.RearCameraOverlay
import com.example.ui.components.TrafficLegendSheet
import com.example.ui.components.formatKmDist
import com.example.ui.map.FirstPersonCarView
import com.example.ui.map.GoogleMapView
import com.example.ui.map.OsmStreetMapView
import com.example.ui.theme.NavNavy
import com.example.ui.theme.NavSlateLight
import com.example.ui.theme.NavTeal
import com.example.ui.theme.TrafficAmber
import com.example.ui.theme.TrafficGreen
import com.example.ui.theme.TrafficRed
import com.example.viewmodel.NavUiState
import com.example.viewmodel.NavViewModel

@Composable
fun MainScreen(
    viewModel: NavViewModel,
    onRequestLocationPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = state.isDriving || state.activeSearchField != ActiveSearchField.NONE || state.mapPickMode != MapPickMode.NONE) {
        when {
            state.activeSearchField != ActiveSearchField.NONE -> viewModel.closeSearch()
            state.mapPickMode != MapPickMode.NONE -> viewModel.startMapPick(MapPickMode.NONE)
            state.isDriving -> viewModel.stopDriving()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Primary Viewport: Inside-Car 3D Windshield View OR Interactive Map
        if (state.isDriving && state.isInsideCarView) {
            FirstPersonCarView(
                routeTrack = state.routeTrack,
                driverDistanceMeters = state.driverDistanceMeters,
                driverLaneOffsetMeters = state.driverLaneOffsetMeters,
                driverSpeedKmh = state.driverSpeedKmh,
                steeringInput = state.frontWheelAngle,
                isBrakePressed = state.isBrakePressed || state.autoBrakeActive,
                driverVehicleType = state.driverVehicleType,
                driveSide = state.driveSide,
                turnSignal = state.turnSignal,
                blinkPhaseOn = state.blinkPhaseOn,
                blindSpotStatus = state.blindSpotStatus,
                adasEnabled = state.adasEnabled,
                adasAlertLevel = state.adasAlertLevel,
                autopilotEnabled = state.autopilotEnabled,
                timeOfDay = state.timeOfDay,
                headlightsOn = state.headlightsOn,
                roadBuildings = state.roadBuildings,
                junctions = state.junctions,
                simClockSeconds = state.simClockSeconds,
                trafficAgents = if (state.showMixedTrafficSim) state.trafficAgents else emptyList(),
                isAccidented = state.accidentReport != null,
                impactFlashAlpha = state.impactFlashAlpha
            )
        } else {
            InteractiveMapContent(
                state = state,
                viewModel = viewModel,
                isMinimap = false
            )
        }

        // 2. Driving Mode Overlays OR Landscape Route Planner Sidebar
        if (state.isDriving && state.routeTrack != null) {
            val isReverseGear = if (state.transmissionType == TransmissionType.MANUAL) {
                state.manualGear == ManualGear.REVERSE
            } else {
                state.gearMode == GearMode.REVERSE
            }
            val showBackCamera = isReverseGear || state.rearCameraManualOn

            // Top-Left Turn-by-Turn, Speed Limit, Traffic Signal, Autopilot & ADAS Hazard Banner
            DrivingTopLeftBanner(
                currentStep = state.currentStep,
                distanceToNextStepMeters = state.distanceToNextStepMeters,
                nearbyHazard = state.nearbyHazard,
                adasAlertLevel = state.adasAlertLevel,
                adasAlertMessage = state.adasAlertMessage,
                autopilotEnabled = state.autopilotEnabled,
                autopilotAction = state.autopilotAction,
                currentSpeedLimitKmh = state.currentSpeedLimitKmh,
                upcomingSignalColor = state.upcomingSignalColor,
                upcomingSignalDistanceMeters = state.upcomingSignalDistanceMeters,
                isAccidented = state.accidentReport != null,
                hasArrived = state.hasArrived,
                modifier = Modifier.align(Alignment.TopStart)
            )

            // Prominent Center Crash / Accident Alert Card with Resume Recovery
            AnimatedVisibility(
                visible = state.accidentReport != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 16.dp)
            ) {
                state.accidentReport?.let { report ->
                    AccidentAlertOverlay(
                        report = report,
                        accidentCount = state.accidentCount,
                        onResumeDrive = viewModel::resumeAfterAccident
                    )
                }
            }

            // Back Camera Feed (Auto-opens in Reverse Gear OR via CAM toggle)
            AnimatedVisibility(
                visible = showBackCamera,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 56.dp)
            ) {
                RearCameraOverlay(
                    routeTrack = state.routeTrack,
                    driverDistanceMeters = state.driverDistanceMeters,
                    driverLaneOffsetMeters = state.driverLaneOffsetMeters,
                    steeringInput = state.frontWheelAngle,
                    isReverseGear = isReverseGear,
                    trafficAgents = if (state.showMixedTrafficSim) state.trafficAgents else emptyList(),
                    rearHazard = state.rearHazard,
                    onCloseManualCam = viewModel::toggleRearCamera
                )
            }

            // Top-Right Controls + Picture-in-Picture Live Map Minimap
            Column(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DrivingTopRightControls(
                    isInsideCarView = state.isInsideCarView,
                    autopilotEnabled = state.autopilotEnabled,
                    adasEnabled = state.adasEnabled,
                    voiceEnabled = state.voiceConfig.enabled,
                    timeOfDay = state.timeOfDay,
                    followCamera = state.followDriverCamera,
                    hasLocationPermission = state.hasLocationPermission,
                    useLiveGps = state.useLiveGpsInDrive,
                    hasArrived = state.hasArrived,
                    onOpenConfig = { viewModel.setTrafficSheetVisible(true) },
                    onToggleVoice = {
                        viewModel.updateVoiceConfig { it.copy(enabled = !it.enabled) }
                    },
                    onCycleTimeOfDay = {
                        val entries = DrivingTimeOfDay.entries
                        val next = entries[(state.timeOfDay.ordinal + 1) % entries.size]
                        viewModel.setTimeOfDay(next)
                    },
                    onToggleViewMode = viewModel::toggleInsideCarView,
                    onToggleAdas = viewModel::toggleAdas,
                    onToggleAutopilot = viewModel::toggleAutopilot,
                    onToggleLiveGps = viewModel::toggleLiveGpsMode,
                    onRecenter = viewModel::recenterCamera,
                    onStopDriving = viewModel::stopDriving
                )

                if (state.isInsideCarView) {
                    Box(
                        modifier = Modifier
                            .padding(end = 14.dp)
                            .width(172.dp)
                            .height(100.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(2.dp, NavSlateLight, RoundedCornerShape(14.dp))
                            .clickable(onClick = viewModel::toggleInsideCarView)
                            .testTag("driving_minimap")
                    ) {
                        InteractiveMapContent(
                            state = state,
                            viewModel = viewModel,
                            isMinimap = true
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(6.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(NavNavy.copy(alpha = 0.85f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "LIVE MAP",
                                style = MaterialTheme.typography.labelSmall,
                                color = NavTeal,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Bottom Steering Wheel, Speed/RPM/Gear Cluster, Shifter, Turn Signals/Horn/Lights/Cruise/Cam, Brake & Race Pedals
            LandscapeDrivingCockpitBar(
                routeTrack = state.routeTrack!!,
                driverDistanceMeters = state.driverDistanceMeters,
                driverSpeedKmh = state.driverSpeedKmh,
                engineRpm = state.engineRpm,
                isCreeping = state.isCreeping,
                driveSide = state.driveSide,
                swapCockpitSides = state.swapCockpitSides,
                transmissionType = state.transmissionType,
                gearMode = state.gearMode,
                manualGear = state.manualGear,
                steeringWheelLock = state.steeringWheelLock,
                turnSignal = state.turnSignal,
                blinkPhaseOn = state.blinkPhaseOn,
                cruiseControlEnabled = state.cruiseControlEnabled,
                cruiseTargetSpeedKmh = state.cruiseTargetSpeedKmh,
                autopilotEnabled = state.autopilotEnabled,
                rearCameraOn = showBackCamera,
                headlightsOn = state.headlightsOn,
                isHornPressed = state.isHornPressed,
                isGasPressed = state.isGasPressed,
                isBrakePressed = state.isBrakePressed,
                gasPedalLevel = state.gasPedalLevel,
                brakePedalLevel = state.brakePedalLevel,
                autoGasActive = state.autoGasActive,
                autoBrakeActive = state.autoBrakeActive,
                steeringInput = state.steeringInput,
                useLiveGps = state.useLiveGpsInDrive,
                hasArrived = state.hasArrived,
                onGearChange = viewModel::setGearMode,
                onManualGearChange = viewModel::setManualGear,
                onGasPedalChange = viewModel::setGasPedal,
                onBrakePedalChange = viewModel::setBrakePedal,
                onSteeringChange = viewModel::setSteeringControl,
                onSetTurnSignal = viewModel::setTurnSignal,
                onToggleCruise = viewModel::toggleCruiseControl,
                onAdjustCruiseSpeed = viewModel::adjustCruiseSpeed,
                onToggleRearCamera = viewModel::toggleRearCamera,
                onToggleHeadlights = viewModel::toggleHeadlights,
                onHornPressedChange = viewModel::pressHorn,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        } else {
            // LANDSCAPE ROUTE PLANNER: Sleek Left-Side Infotainment Drawer + Wide Map Right
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(12.dp)
                    .width(326.dp)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Traffic Source Pill
                        Surface(
                            onClick = { viewModel.setTrafficSheetVisible(true) },
                            shape = CircleShape,
                            color = NavNavy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("traffic_status_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (state.hasGoogleMapsKey && state.mapEngine == MapEngineMode.GOOGLE_MAPS && state.showRealTrafficLayer) {
                                                TrafficGreen
                                            } else TrafficAmber
                                        )
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (state.hasGoogleMapsKey && state.mapEngine == MapEngineMode.GOOGLE_MAPS) {
                                        "Google Maps • Live Traffic"
                                    } else {
                                        "Live Street Map • Mixed Traffic"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Quick Search Destination Bar (Opens TO search & auto-starts navigation)
                        Surface(
                            onClick = { viewModel.openSearch(ActiveSearchField.TO) },
                            shape = RoundedCornerShape(12.dp),
                            color = NavTeal.copy(alpha = 0.12f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, NavTeal.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .testTag("quick_search_destination_bar")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search destination",
                                    tint = NavTeal,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Search destination & start navigation...",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NavTeal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // From (Default Live GPS) / To Inputs
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.background,
                            tonalElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    RouteEndpointRow(
                                        dotColor = if (state.fromPlace.id == "gps_origin") NavTeal else TrafficGreen,
                                        label = when {
                                            state.fromPlace.id == "gps_origin" -> "From (My GPS Location)"
                                            !state.hasLocationPermission -> "From (Tap to enable GPS)"
                                            else -> "From"
                                        },
                                        value = state.fromPlace.name,
                                        onClick = {
                                            if (!state.hasLocationPermission && state.fromPlace.id == "gps_default") {
                                                onRequestLocationPermission()
                                            } else {
                                                viewModel.openSearch(ActiveSearchField.FROM)
                                            }
                                        },
                                        modifier = Modifier.testTag("from_location_button")
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(start = 24.dp))
                                    RouteEndpointRow(
                                        dotColor = TrafficRed,
                                        label = "To (Destination)",
                                        value = state.toPlace.name,
                                        onClick = { viewModel.openSearch(ActiveSearchField.TO) },
                                        modifier = Modifier.testTag("to_location_button")
                                    )
                                }
                                IconButton(
                                    onClick = viewModel::swapEndpoints,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("swap_locations_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SwapVert,
                                        contentDescription = "Swap From and To",
                                        tint = NavTeal
                                    )
                                }
                            }
                        }

                        if (state.isLoadingRoute) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(CircleShape),
                                color = NavTeal
                            )
                        }

                        // Route Summary Row
                        val track = state.routeTrack
                        val durationMin = ((track?.estimatedDurationSeconds ?: 0.0) / 60.0).toInt().coerceAtLeast(1)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (track != null) "$durationMin min" else "-- min",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = NavTeal,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (track != null) formatKmDist(track.totalDistanceMeters) else "",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Text(
                                    text = track?.sourceLabel ?: "Calculating track...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                onClick = { viewModel.setTrafficSheetVisible(true) },
                                shape = RoundedCornerShape(10.dp),
                                color = NavNavy.copy(alpha = 0.08f),
                                modifier = Modifier.testTag("open_legend_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Traffic,
                                        contentDescription = "Traffic filter",
                                        tint = NavTeal,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("${state.trafficAgents.size}", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        // Compact Mixed Traffic Chips Strip
                        if (state.showMixedTrafficSim) {
                            val counts = state.trafficAgents.groupingBy { it.type }.eachCount()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TrafficEntityType.entries.forEach { entity ->
                                    val active = entity in state.enabledTrafficTypes
                                    val count = counts[entity] ?: 0
                                    Surface(
                                        onClick = { viewModel.toggleTrafficEntityType(entity) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (active) {
                                            entity.badgeColor.copy(alpha = 0.13f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        },
                                        modifier = Modifier.testTag("strip_${entity.name.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            EntityMiniPreview(entityType = entity)
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "${entity.shortLabel} $count",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Button(
                        onClick = viewModel::startDriving,
                        enabled = state.routeTrack != null && !state.isLoadingRoute,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NavTeal,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("start_driving_button")
                    ) {
                        Icon(Icons.Default.Navigation, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Start Driving (Cabin View)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Top-Right Floating Map Actions
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmallFloatingActionButton(
                    onClick = { viewModel.setTrafficSheetVisible(true) },
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = NavNavy,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("open_traffic_controls_button")
                ) {
                    Icon(Icons.Default.Tune, contentDescription = "Traffic & Map Controls")
                }
                SmallFloatingActionButton(
                    onClick = {
                        if (!state.hasLocationPermission) {
                            onRequestLocationPermission()
                        } else {
                            viewModel.recenterCamera()
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = NavNavy,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("recenter_map_button")
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = "Recenter map")
                }
            }

            // Map Pin Pick Banner
            AnimatedVisibility(
                visible = state.mapPickMode != MapPickMode.NONE,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NavTeal,
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (state.mapPickMode == MapPickMode.PICK_FROM) {
                                "Tap map to set FROM"
                            } else {
                                "Tap map to set TO"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = { viewModel.startMapPick(MapPickMode.NONE) }) {
                            Text("Cancel", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 3. Selected Traffic Entity Callout Pill (Outer Map Mode)
        AnimatedVisibility(
            visible = state.selectedAgent != null && (!state.isDriving || !state.isInsideCarView),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 14.dp)
        ) {
            state.selectedAgent?.let { agent ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NavNavy,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EntityMiniPreview(entityType = agent.type)
                        Column {
                            Text(
                                text = agent.type.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = "${agent.currentSpeedKmh.toInt()} km/h • ${if (agent.direction > 0) "Same direction" else "Oncoming"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                        IconButton(onClick = viewModel::dismissSelectedAgent) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = Color.White)
                        }
                    }
                }
            }
        }

        // 4. Landscape 2-Column Location Search Overlay
        AnimatedVisibility(
            visible = state.activeSearchField != ActiveSearchField.NONE,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            LocationSearchOverlay(
                field = state.activeSearchField,
                query = if (state.activeSearchField == ActiveSearchField.FROM) state.fromQuery else state.toQuery,
                suggestions = state.searchSuggestions,
                isSearching = state.isSearchingPlaces,
                hasGps = state.currentGpsPoint != null,
                onQueryChange = { q -> viewModel.onSearchQueryChanged(state.activeSearchField, q) },
                onSubmitSearch = viewModel::submitSearchAndNavigate,
                onSelectPlace = viewModel::selectPlaceSuggestion,
                onSelectPreset = { preset -> viewModel.selectPreset(preset.from, preset.to) },
                onUseGps = {
                    if (!state.hasLocationPermission) {
                        onRequestLocationPermission()
                    } else {
                        viewModel.setFromToCurrentGps()
                    }
                },
                onPickOnMap = {
                    viewModel.startMapPick(
                        if (state.activeSearchField == ActiveSearchField.FROM) MapPickMode.PICK_FROM else MapPickMode.PICK_TO
                    )
                },
                onClose = viewModel::closeSearch
            )
        }

        // 5. Traffic, Steering, Transmission, Voice, Lighting & ADAS Controls Bottom Sheet
        if (state.showTrafficSheet) {
            TrafficLegendSheet(
                hasGoogleMapsKey = state.hasGoogleMapsKey,
                mapEngine = state.mapEngine,
                showRealTrafficLayer = state.showRealTrafficLayer,
                showMixedTrafficSim = state.showMixedTrafficSim,
                showCongestionOverlay = state.showCongestionOverlay,
                trafficDensity = state.trafficDensity,
                enabledTrafficTypes = state.enabledTrafficTypes,
                driverVehicleType = state.driverVehicleType,
                driveSide = state.driveSide,
                swapCockpitSides = state.swapCockpitSides,
                steeringSensitivity = state.steeringSensitivity,
                steeringWheelLock = state.steeringWheelLock,
                steeringAutoCenter = state.steeringAutoCenter,
                transmissionType = state.transmissionType,
                creepEnabled = state.creepEnabled,
                adasEnabled = state.adasEnabled,
                adasLaneKeepEnabled = state.adasLaneKeepEnabled,
                adasAutoBrakeEnabled = state.adasAutoBrakeEnabled,
                timeOfDay = state.timeOfDay,
                headlightsOn = state.headlightsOn,
                voiceConfig = state.voiceConfig,
                agents = state.trafficAgents,
                onDismiss = { viewModel.setTrafficSheetVisible(false) },
                onMapEngineChange = viewModel::setMapEngine,
                onToggleRealTraffic = viewModel::toggleRealTrafficLayer,
                onToggleMixedTraffic = viewModel::toggleMixedTrafficSim,
                onToggleCongestionOverlay = viewModel::toggleCongestionOverlay,
                onDensityChange = viewModel::setTrafficDensity,
                onToggleEntityType = viewModel::toggleTrafficEntityType,
                onDriverVehicleChange = viewModel::setDriverVehicleType,
                onDriveSideChange = viewModel::setDriveSide,
                onToggleSwapCockpitSides = viewModel::toggleSwapCockpitSides,
                onSteeringSensitivityChange = viewModel::setSteeringSensitivity,
                onSteeringWheelLockChange = viewModel::setSteeringWheelLock,
                onToggleSteeringAutoCenter = viewModel::toggleSteeringAutoCenter,
                onTransmissionTypeChange = viewModel::setTransmissionType,
                onToggleCreepEnabled = viewModel::toggleCreepEnabled,
                onToggleAdas = viewModel::toggleAdas,
                onToggleAdasLaneKeep = viewModel::toggleAdasLaneKeep,
                onToggleAdasAutoBrake = viewModel::toggleAdasAutoBrake,
                onTimeOfDayChange = viewModel::setTimeOfDay,
                onToggleHeadlights = viewModel::toggleHeadlights,
                onUpdateVoiceConfig = viewModel::updateVoiceConfig,
                onTestVoice = viewModel::testVoice
            )
        }
    }
}

@Composable
private fun InteractiveMapContent(
    state: NavUiState,
    viewModel: NavViewModel,
    isMinimap: Boolean
) {
    val effectiveCenter = if (isMinimap && state.driverPoint != null) state.driverPoint else state.mapCenter
    val effectiveZoom = if (isMinimap) 15.8f else state.mapZoom

    if (state.hasGoogleMapsKey && state.mapEngine == MapEngineMode.GOOGLE_MAPS) {
        GoogleMapView(
            center = effectiveCenter,
            zoom = effectiveZoom,
            routeTrack = state.routeTrack,
            showRealTrafficLayer = state.showRealTrafficLayer,
            showMixedTrafficSim = state.showMixedTrafficSim,
            hasLocationPermission = state.hasLocationPermission,
            trafficAgents = state.trafficAgents,
            fromPoint = state.fromPlace.point,
            toPoint = state.toPlace.point,
            isDriving = state.isDriving,
            followDriver = if (isMinimap) true else state.followDriverCamera,
            driverPoint = state.driverPoint,
            driverBearingDeg = state.driverBearingDeg,
            driverVehicleType = state.driverVehicleType,
            onMapTap = { pt -> if (isMinimap) viewModel.toggleInsideCarView() else viewModel.onMapTap(pt) },
            onAgentTap = viewModel::onAgentTap
        )
    } else {
        OsmStreetMapView(
            repository = viewModel.repository,
            center = effectiveCenter,
            zoom = effectiveZoom,
            routeTrack = state.routeTrack,
            congestionBySegment = state.congestionBySegment,
            showCongestionOverlay = state.showCongestionOverlay,
            trafficAgents = if (state.showMixedTrafficSim) state.trafficAgents else emptyList(),
            fromPoint = state.fromPlace.point,
            toPoint = state.toPlace.point,
            isDriving = state.isDriving,
            driverPoint = state.driverPoint,
            driverBearingDeg = state.driverBearingDeg,
            driverVehicleType = state.driverVehicleType,
            onCameraPanZoom = { c, z -> if (!isMinimap) viewModel.onCameraPanZoom(c, z) },
            onMapTap = { pt -> if (isMinimap) viewModel.toggleInsideCarView() else viewModel.onMapTap(pt) },
            onAgentTap = { ag -> if (!isMinimap) viewModel.onAgentTap(ag) }
        )
    }
}

@Composable
private fun RouteEndpointRow(
    dotColor: Color,
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LocationSearchOverlay(
    field: ActiveSearchField,
    query: String,
    suggestions: List<com.example.model.PlaceSuggestion>,
    isSearching: Boolean,
    hasGps: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onSelectPlace: (com.example.model.PlaceSuggestion) -> Unit,
    onSelectPreset: (com.example.model.RoutePreset) -> Unit,
    onUseGps: () -> Unit,
    onPickOnMap: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Left Column: Search Input & Map/GPS Shortcuts
            Column(
                modifier = Modifier.weight(0.45f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (field == ActiveSearchField.FROM) "Origin (From)" else "Destination (To)",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("close_search_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close search")
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmitSearch() }),
                    label = {
                        Text(if (field == ActiveSearchField.FROM) "Search start location" else "Search destination (auto-starts nav)")
                    },
                    leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, tint = NavTeal) },
                    trailingIcon = {
                        if (isSearching) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear text")
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("location_search_input")
                )

                if (field == ActiveSearchField.TO) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(NavTeal.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Navigation, contentDescription = null, tint = NavTeal, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Tap any result or press Search to set To & start navigation",
                            style = MaterialTheme.typography.labelMedium,
                            color = NavTeal
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (field == ActiveSearchField.FROM) {
                        FilledTonalButton(
                            onClick = onUseGps,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("use_gps_origin_button")
                        ) {
                            Icon(Icons.Default.GpsFixed, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (hasGps) "My GPS" else "GPS")
                        }
                    } else if (suggestions.isNotEmpty()) {
                        Button(
                            onClick = onSubmitSearch,
                            colors = ButtonDefaults.buttonColors(containerColor = NavTeal, contentColor = Color.White),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("search_go_button")
                        ) {
                            Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Go")
                        }
                    }
                    FilledTonalButton(
                        onClick = onPickOnMap,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pick_on_map_button")
                    ) {
                        Icon(Icons.Default.PinDrop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Map")
                    }
                }
            }

            // Right Column: Search Results & Quick City Routes
            LazyColumn(
                modifier = Modifier
                    .weight(0.55f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    Text(
                        text = if (field == ActiveSearchField.TO) "Tap Result to Set To & Start" else "Search Results",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
                items(suggestions, key = { it.id }) { item ->
                    Surface(
                        onClick = { onSelectPlace(item) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("suggestion_${item.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = NavTeal)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    item.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (field == ActiveSearchField.TO) {
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Default.Navigation,
                                    contentDescription = "Start navigation to ${item.name}",
                                    tint = NavTeal,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Quick City Routes",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
                items(SampleRoutes.presets) { preset ->
                    Surface(
                        onClick = { onSelectPreset(preset) },
                        shape = RoundedCornerShape(12.dp),
                        color = NavTeal.copy(alpha = 0.08f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("preset_${preset.from.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Route, contentDescription = null, tint = NavTeal)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(preset.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    preset.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
