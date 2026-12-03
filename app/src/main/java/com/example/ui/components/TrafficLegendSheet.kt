package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DriveSide
import com.example.model.DriverVehicleType
import com.example.model.DrivingTimeOfDay
import com.example.model.MapEngineMode
import com.example.model.SteeringSensitivity
import com.example.model.SteeringWheelLock
import com.example.model.TrafficAgent
import com.example.model.TrafficDensity
import com.example.model.TrafficEntityType
import com.example.model.TransmissionType
import com.example.model.VoiceConfig
import com.example.model.VoiceLanguageStyle
import com.example.model.VoicePitchPreset
import com.example.model.VoiceSpeedPreset
import com.example.ui.map.TrafficGraphics
import com.example.ui.theme.NavNavy
import com.example.ui.theme.NavTeal
import com.example.ui.theme.TrafficAmber

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TrafficLegendSheet(
    hasGoogleMapsKey: Boolean,
    mapEngine: MapEngineMode,
    showRealTrafficLayer: Boolean,
    showMixedTrafficSim: Boolean,
    showCongestionOverlay: Boolean,
    trafficDensity: TrafficDensity,
    enabledTrafficTypes: Set<TrafficEntityType>,
    driverVehicleType: DriverVehicleType,
    driveSide: DriveSide,
    swapCockpitSides: Boolean,
    steeringSensitivity: SteeringSensitivity,
    steeringWheelLock: SteeringWheelLock,
    steeringAutoCenter: Boolean,
    transmissionType: TransmissionType,
    creepEnabled: Boolean,
    adasEnabled: Boolean,
    adasLaneKeepEnabled: Boolean,
    adasAutoBrakeEnabled: Boolean,
    timeOfDay: DrivingTimeOfDay,
    headlightsOn: Boolean,
    voiceConfig: VoiceConfig,
    agents: List<TrafficAgent>,
    onDismiss: () -> Unit,
    onMapEngineChange: (MapEngineMode) -> Unit,
    onToggleRealTraffic: () -> Unit,
    onToggleMixedTraffic: () -> Unit,
    onToggleCongestionOverlay: () -> Unit,
    onDensityChange: (TrafficDensity) -> Unit,
    onToggleEntityType: (TrafficEntityType) -> Unit,
    onDriverVehicleChange: (DriverVehicleType) -> Unit,
    onDriveSideChange: (DriveSide) -> Unit,
    onToggleSwapCockpitSides: () -> Unit,
    onSteeringSensitivityChange: (SteeringSensitivity) -> Unit,
    onSteeringWheelLockChange: (SteeringWheelLock) -> Unit,
    onToggleSteeringAutoCenter: () -> Unit,
    onTransmissionTypeChange: (TransmissionType) -> Unit,
    onToggleCreepEnabled: () -> Unit,
    onToggleAdas: () -> Unit,
    onToggleAdasLaneKeep: () -> Unit,
    onToggleAdasAutoBrake: () -> Unit,
    onTimeOfDayChange: (DrivingTimeOfDay) -> Unit,
    onToggleHeadlights: () -> Unit,
    onUpdateVoiceConfig: ((VoiceConfig) -> VoiceConfig) -> Unit,
    onTestVoice: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val countsByType = agents.groupingBy { it.type }.eachCount()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Traffic,
                        contentDescription = null,
                        tint = NavTeal,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Traffic & Map Controls",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_traffic_sheet_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close controls")
                }
            }

            // Map Engine Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Map & Real Traffic Source",
                    style = MaterialTheme.typography.titleMedium
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    MapEngineMode.entries.forEachIndexed { index, mode ->
                        val enabled = mode == MapEngineMode.STREET_MAP_OSM || hasGoogleMapsKey
                        SegmentedButton(
                            selected = mapEngine == mode,
                            onClick = { if (enabled) onMapEngineChange(mode) },
                            enabled = enabled,
                            shape = SegmentedButtonDefaults.itemShape(index, MapEngineMode.entries.size),
                            modifier = Modifier.testTag("map_engine_${mode.name.lowercase()}")
                        ) {
                            Text(mode.label, maxLines = 1)
                        }
                    }
                }
                if (!hasGoogleMapsKey) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(TrafficAmber.copy(alpha = 0.14f))
                            .border(1.dp, TrafficAmber.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "Real Google Maps traffic activates automatically when MAPS_API_KEY is added in AI Studio Secrets. Currently using Live OSM Street Map + OSRM real road routing + Mixed Traffic Simulator.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (hasGoogleMapsKey && mapEngine == MapEngineMode.GOOGLE_MAPS) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Real Google Live Traffic Layer", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Shows live Google road congestion colors",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = showRealTrafficLayer,
                        onCheckedChange = { onToggleRealTraffic() },
                        modifier = Modifier.testTag("toggle_real_traffic_switch")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Mixed Street Traffic Simulation", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Cars, trucks, bikes, chingchi, donkey carts, cargo bikes, mini buses, buses & pedestrians",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = showMixedTrafficSim,
                    onCheckedChange = { onToggleMixedTraffic() },
                    modifier = Modifier.testTag("toggle_mixed_sim_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Road Congestion Highlight", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Color-codes slow stretches along your route",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = showCongestionOverlay,
                    onCheckedChange = { onToggleCongestionOverlay() },
                    modifier = Modifier.testTag("toggle_congestion_switch")
                )
            }

            HorizontalDivider()

            // Your Driving Vehicle
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Your Vehicle", style = MaterialTheme.typography.titleMedium)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    DriverVehicleType.entries.forEachIndexed { index, v ->
                        SegmentedButton(
                            selected = driverVehicleType == v,
                            onClick = { onDriverVehicleChange(v) },
                            shape = SegmentedButtonDefaults.itemShape(index, DriverVehicleType.entries.size),
                            modifier = Modifier.testTag("driver_vehicle_${v.name.lowercase()}")
                        ) {
                            Text("${v.label} (${v.cruiseSpeedKmh.toInt()} km/h)", maxLines = 1)
                        }
                    }
                }
            }

            HorizontalDivider()

            // Steering & Cabin Configuration (RHD Default)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Steering & Cabin Configuration", style = MaterialTheme.typography.titleMedium)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    DriveSide.entries.forEachIndexed { index, side ->
                        SegmentedButton(
                            selected = driveSide == side,
                            onClick = { onDriveSideChange(side) },
                            shape = SegmentedButtonDefaults.itemShape(index, DriveSide.entries.size),
                            modifier = Modifier.testTag("drive_side_${side.code.lowercase()}")
                        ) {
                            Text("${side.code} • ${side.label}", maxLines = 1)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Swap Steering & Pedals Side", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(
                            "RHD places steering on right by default; flip if preferred",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = swapCockpitSides,
                        onCheckedChange = { onToggleSwapCockpitSides() },
                        modifier = Modifier.testTag("swap_cockpit_sides_switch")
                    )
                }

                Text("Steering Sensitivity", style = MaterialTheme.typography.labelLarge)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SteeringSensitivity.entries.forEachIndexed { index, s ->
                        SegmentedButton(
                            selected = steeringSensitivity == s,
                            onClick = { onSteeringSensitivityChange(s) },
                            shape = SegmentedButtonDefaults.itemShape(index, SteeringSensitivity.entries.size),
                            modifier = Modifier.testTag("steering_sens_${s.name.lowercase()}")
                        ) {
                            Text(s.label, maxLines = 1)
                        }
                    }
                }

                Text("Steering Wheel Lock Angle", style = MaterialTheme.typography.labelLarge)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SteeringWheelLock.entries.forEachIndexed { index, lock ->
                        SegmentedButton(
                            selected = steeringWheelLock == lock,
                            onClick = { onSteeringWheelLockChange(lock) },
                            shape = SegmentedButtonDefaults.itemShape(index, SteeringWheelLock.entries.size),
                            modifier = Modifier.testTag("steering_lock_${lock.name.lowercase()}")
                        ) {
                            Text(lock.label, maxLines = 1)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Center Steering", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(
                            "Smoothly returns steering wheel to center when released",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = steeringAutoCenter,
                        onCheckedChange = { onToggleSteeringAutoCenter() },
                        modifier = Modifier.testTag("auto_center_steering_switch")
                    )
                }
            }

            HorizontalDivider()

            // Transmission & Creeping Configuration
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Transmission & Creeping", style = MaterialTheme.typography.titleMedium)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TransmissionType.entries.forEachIndexed { index, t ->
                        SegmentedButton(
                            selected = transmissionType == t,
                            onClick = { onTransmissionTypeChange(t) },
                            shape = SegmentedButtonDefaults.itemShape(index, TransmissionType.entries.size),
                            modifier = Modifier.testTag("transmission_${t.name.lowercase()}")
                        ) {
                            Text(t.label, maxLines = 1)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Creeping Feature", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(
                            "Car gently rolls (~7 km/h) in D, R, or 1st gear when brake is released",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = creepEnabled,
                        onCheckedChange = { onToggleCreepEnabled() },
                        modifier = Modifier.testTag("creep_enabled_switch")
                    )
                }
            }

            HorizontalDivider()

            // ADAS Safety Assist Configuration
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ADAS Safety & Driver Assistance", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ADAS Active (FCW, BSM, ACC)", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(
                            "Forward collision warning, blind-spot mirror LEDs, and adaptive cruise",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = adasEnabled,
                        onCheckedChange = { onToggleAdas() },
                        modifier = Modifier.testTag("adas_sheet_switch")
                    )
                }

                if (adasEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Lane Keep Assist (LKA)", style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = adasLaneKeepEnabled,
                            onCheckedChange = { onToggleAdasLaneKeep() },
                            modifier = Modifier.testTag("adas_lka_switch")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Auto Emergency Braking (AEB)", style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = adasAutoBrakeEnabled,
                            onCheckedChange = { onToggleAdasAutoBrake() },
                            modifier = Modifier.testTag("adas_aeb_switch")
                        )
                    }
                }
            }

            HorizontalDivider()

            // Environment & Headlights Configuration
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Environment & Lighting", style = MaterialTheme.typography.titleMedium)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    DrivingTimeOfDay.entries.forEachIndexed { index, tod ->
                        SegmentedButton(
                            selected = timeOfDay == tod,
                            onClick = { onTimeOfDayChange(tod) },
                            shape = SegmentedButtonDefaults.itemShape(index, DrivingTimeOfDay.entries.size),
                            modifier = Modifier.testTag("time_of_day_${tod.name.lowercase()}")
                        ) {
                            Text(tod.label, maxLines = 1)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Headlights Beam", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(
                            "Projects forward road beams in Cabin View",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = headlightsOn,
                        onCheckedChange = { onToggleHeadlights() },
                        modifier = Modifier.testTag("headlights_sheet_switch")
                    )
                }
            }

            HorizontalDivider()

            // Voice & Sound Effects Configuration
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.RecordVoiceOver,
                            contentDescription = null,
                            tint = NavTeal,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Voice & Audio Configuration", style = MaterialTheme.typography.titleMedium)
                    }
                    FilledTonalButton(
                        onClick = onTestVoice,
                        modifier = Modifier.testTag("test_voice_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Test voice",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Test Voice")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Voice Turn Guidance", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(
                            "Speaks upcoming turns & route instructions aloud",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = voiceConfig.enabled,
                        onCheckedChange = { enabled ->
                            onUpdateVoiceConfig { it.copy(enabled = enabled) }
                        },
                        modifier = Modifier.testTag("voice_enabled_switch")
                    )
                }

                if (voiceConfig.enabled) {
                    Text("Voice Language Style", style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        VoiceLanguageStyle.entries.forEachIndexed { index, style ->
                            SegmentedButton(
                                selected = voiceConfig.languageStyle == style,
                                onClick = {
                                    onUpdateVoiceConfig { it.copy(languageStyle = style) }
                                },
                                shape = SegmentedButtonDefaults.itemShape(index, VoiceLanguageStyle.entries.size),
                                modifier = Modifier.testTag("voice_lang_${style.name.lowercase()}")
                            ) {
                                Text(style.label, maxLines = 1)
                            }
                        }
                    }

                    Text("Speech Speed", style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        VoiceSpeedPreset.entries.forEachIndexed { index, speed ->
                            SegmentedButton(
                                selected = voiceConfig.speedPreset == speed,
                                onClick = {
                                    onUpdateVoiceConfig { it.copy(speedPreset = speed) }
                                },
                                shape = SegmentedButtonDefaults.itemShape(index, VoiceSpeedPreset.entries.size),
                                modifier = Modifier.testTag("voice_speed_${speed.name.lowercase()}")
                            ) {
                                Text(speed.label, maxLines = 1)
                            }
                        }
                    }

                    Text("Voice Pitch", style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        VoicePitchPreset.entries.forEachIndexed { index, pitch ->
                            SegmentedButton(
                                selected = voiceConfig.pitchPreset == pitch,
                                onClick = {
                                    onUpdateVoiceConfig { it.copy(pitchPreset = pitch) }
                                },
                                shape = SegmentedButtonDefaults.itemShape(index, VoicePitchPreset.entries.size),
                                modifier = Modifier.testTag("voice_pitch_${pitch.name.lowercase()}")
                            ) {
                                Text(pitch.label, maxLines = 1)
                            }
                        }
                    }

                    val distances = listOf(60, 100, 150)
                    Text("Turn Alert Distance", style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        distances.forEachIndexed { index, dist ->
                            SegmentedButton(
                                selected = voiceConfig.announceDistanceMeters == dist,
                                onClick = {
                                    onUpdateVoiceConfig { it.copy(announceDistanceMeters = dist) }
                                },
                                shape = SegmentedButtonDefaults.itemShape(index, distances.size),
                                modifier = Modifier.testTag("voice_dist_$dist")
                            ) {
                                Text("${dist}m", maxLines = 1)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Speak Hazard & Red-Light Alerts", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Announces red signals, sharp brakes & overspeed",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = voiceConfig.speakHazardAlerts,
                            onCheckedChange = { speak ->
                                onUpdateVoiceConfig { it.copy(speakHazardAlerts = speak) }
                            },
                            modifier = Modifier.testTag("voice_hazard_switch")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Cockpit Sound Effects", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(
                            "Indicator ticks, horn, AEB warning & reverse beeps",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = voiceConfig.soundEffectsEnabled,
                        onCheckedChange = { sfx ->
                            onUpdateVoiceConfig { it.copy(soundEffectsEnabled = sfx) }
                        },
                        modifier = Modifier.testTag("sound_effects_switch")
                    )
                }
            }

            HorizontalDivider()

            // Traffic Density
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Traffic Density (${agents.size} active on track)", style = MaterialTheme.typography.titleMedium)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TrafficDensity.entries.forEachIndexed { index, d ->
                        SegmentedButton(
                            selected = trafficDensity == d,
                            onClick = { onDensityChange(d) },
                            shape = SegmentedButtonDefaults.itemShape(index, TrafficDensity.entries.size),
                            modifier = Modifier.testTag("density_${d.name.lowercase()}")
                        ) {
                            Text(d.label)
                        }
                    }
                }
            }

            // All 9 Road Users Legend & Filter
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Road Users on Route (Tap to Filter)", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrafficEntityType.entries.forEach { entityType ->
                        val isSelected = entityType in enabledTrafficTypes
                        val count = countsByType[entityType] ?: 0
                        FilterChip(
                            selected = isSelected,
                            onClick = { onToggleEntityType(entityType) },
                            modifier = Modifier.testTag("filter_${entityType.name.lowercase()}"),
                            leadingIcon = {
                                EntityMiniPreview(entityType = entityType)
                            },
                            label = {
                                Text(
                                    text = "${entityType.shortLabel} ($count)",
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            trailingIcon = if (isSelected) {
                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EntityMiniPreview(
    entityType: TrafficEntityType,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(NavNavy.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                nc.save()
                nc.translate(size.width / 2f, size.height / 2f)
                TrafficGraphics.drawEntityOnNativeCanvas(
                    canvas = nc,
                    type = entityType,
                    colorVariant = 0,
                    animPhase = 0.6f,
                    scale = 0.55f
                )
                nc.restore()
            }
        }
    }
}
