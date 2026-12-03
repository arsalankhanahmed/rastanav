package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brightness3
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.TurnLeft
import androidx.compose.material.icons.filled.TurnRight
import androidx.compose.material.icons.filled.UTurnLeft
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AccidentReport
import com.example.model.AdasAlertLevel
import com.example.model.DriveSide
import com.example.model.DrivingTimeOfDay
import com.example.model.GearMode
import com.example.model.ManeuverType
import com.example.model.ManualGear
import com.example.model.NearbyHazard
import com.example.model.RouteStep
import com.example.model.RouteTrack
import com.example.model.SteeringWheelLock
import com.example.model.TrafficSignalColor
import com.example.model.TransmissionType
import com.example.model.TurnSignalMode
import com.example.ui.theme.NavNavy
import com.example.ui.theme.NavSlate
import com.example.ui.theme.NavSlateLight
import com.example.ui.theme.NavTeal
import com.example.ui.theme.TrafficAmber
import com.example.ui.theme.TrafficGreen
import com.example.ui.theme.TrafficRed
import kotlin.math.abs

@Composable
fun DrivingTopLeftBanner(
    currentStep: RouteStep?,
    distanceToNextStepMeters: Double,
    nearbyHazard: NearbyHazard?,
    adasAlertLevel: AdasAlertLevel,
    adasAlertMessage: String?,
    autopilotEnabled: Boolean,
    autopilotAction: String,
    currentSpeedLimitKmh: Int = 60,
    upcomingSignalColor: TrafficSignalColor? = null,
    upcomingSignalDistanceMeters: Int? = null,
    isAccidented: Boolean = false,
    hasArrived: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .statusBarsPadding()
            .padding(start = 14.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = when {
                    isAccidented -> TrafficRed
                    hasArrived -> TrafficGreen
                    else -> NavNavy
                }.copy(alpha = 0.92f),
                shadowElevation = 8.dp,
                modifier = Modifier.widthIn(max = 276.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background((if (isAccidented) Color.White else NavTeal).copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                isAccidented -> Icons.Default.WarningAmber
                                hasArrived -> Icons.Default.Flag
                                else -> maneuverIcon(currentStep?.maneuverType)
                            },
                            contentDescription = "Next turn or accident status",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isAccidented -> "ACCIDENTED!"
                                hasArrived -> "ARRIVED"
                                else -> formatShortDist(distanceToNextStepMeters)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when {
                                isAccidented -> adasAlertMessage ?: "Vehicle stopped • Hazards ON"
                                hasArrived -> "Destination reached"
                                else -> currentStep?.instruction ?: "Follow route track"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Circular Road Speed Limit Sign
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(4.dp, TrafficRed, CircleShape)
                    .testTag("speed_limit_sign"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$currentSpeedLimitKmh",
                    style = MaterialTheme.typography.titleSmall,
                    color = NavNavy,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Upcoming Traffic Signal Pill
        AnimatedVisibility(
            visible = upcomingSignalColor != null && upcomingSignalDistanceMeters != null && !hasArrived,
            enter = fadeIn() + slideInVertically(),
            exit = fadeOut()
        ) {
            val sigColor = upcomingSignalColor ?: TrafficSignalColor.GREEN
            val dotColor = when (sigColor) {
                TrafficSignalColor.RED -> TrafficRed
                TrafficSignalColor.AMBER -> TrafficAmber
                TrafficSignalColor.GREEN -> TrafficGreen
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NavNavy.copy(alpha = 0.92f),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .border(1.dp, dotColor.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    .testTag("traffic_signal_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Text(
                        text = "SIGNAL ${sigColor.label} • ${upcomingSignalDistanceMeters ?: 0}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Autopilot Self-Driving Live Banner
        AnimatedVisibility(
            visible = autopilotEnabled && !hasArrived,
            enter = fadeIn() + slideInVertically(),
            exit = fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF0284C7).copy(alpha = 0.95f),
                shadowElevation = 6.dp,
                modifier = Modifier.testTag("autopilot_status_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Autopilot active",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = autopilotAction,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // ADAS Alert Banner (FCW / AEB / LDW) OR Road Hazard Pill
        AnimatedVisibility(
            visible = (adasAlertMessage != null || nearbyHazard != null) && !hasArrived,
            enter = fadeIn() + slideInVertically(),
            exit = fadeOut()
        ) {
            val isCritical = adasAlertLevel == AdasAlertLevel.CRITICAL_AEB
            val bgColor = when {
                isCritical -> TrafficRed
                adasAlertMessage != null -> TrafficAmber
                else -> TrafficAmber.copy(alpha = 0.95f)
            }
            val textColor = if (isCritical) Color.White else NavNavy
            val labelText = adasAlertMessage ?: nearbyHazard?.let {
                "${it.type.displayName} • ${it.distanceAheadMeters}m (${it.speedKmh} km/h)"
            } ?: ""

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = bgColor,
                shadowElevation = 6.dp,
                modifier = Modifier.testTag("adas_hazard_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (adasAlertMessage != null) Icons.Default.Shield else Icons.Default.WarningAmber,
                        contentDescription = "ADAS warning",
                        tint = textColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.labelMedium,
                        color = textColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun AccidentAlertOverlay(
    report: AccidentReport,
    accidentCount: Int,
    onResumeDrive: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = NavNavy.copy(alpha = 0.96f),
        shadowElevation = 14.dp,
        modifier = modifier
            .widthIn(max = 360.dp)
            .border(2.5.dp, TrafficRed, RoundedCornerShape(18.dp))
            .testTag("accident_alert_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(TrafficRed),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = "Accident warning",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = report.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TrafficRed,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = report.details,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
                if (accidentCount > 1) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(TrafficRed.copy(alpha = 0.22f))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "#$accidentCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Button(
                onClick = onResumeDrive,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NavTeal,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("resume_after_accident_button")
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Resume drive",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Resume Drive (Clear Road)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun DrivingTopRightControls(
    isInsideCarView: Boolean,
    autopilotEnabled: Boolean,
    adasEnabled: Boolean,
    voiceEnabled: Boolean = true,
    timeOfDay: DrivingTimeOfDay = DrivingTimeOfDay.DAY,
    followCamera: Boolean,
    hasLocationPermission: Boolean,
    useLiveGps: Boolean,
    hasArrived: Boolean,
    onOpenConfig: () -> Unit,
    onToggleVoice: () -> Unit = {},
    onCycleTimeOfDay: () -> Unit = {},
    onToggleViewMode: () -> Unit,
    onToggleAdas: () -> Unit,
    onToggleAutopilot: () -> Unit,
    onToggleLiveGps: () -> Unit,
    onRecenter: () -> Unit,
    onStopDriving: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .statusBarsPadding()
            .padding(end = 14.dp, top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Steering, Transmission, Voice, Lighting & Traffic Config Button
        FilledTonalIconButton(
            onClick = onOpenConfig,
            modifier = Modifier
                .size(36.dp)
                .testTag("driving_config_button")
        ) {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = "Driving, steering & voice configuration",
                modifier = Modifier.size(17.dp)
            )
        }

        // Quick Voice Mute / Unmute Button
        FilledTonalIconButton(
            onClick = onToggleVoice,
            modifier = Modifier
                .size(36.dp)
                .testTag("voice_mute_button")
        ) {
            Icon(
                imageVector = if (voiceEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                contentDescription = if (voiceEnabled) "Mute voice guidance" else "Enable voice guidance",
                tint = if (voiceEnabled) NavTeal else Color.Unspecified,
                modifier = Modifier.size(17.dp)
            )
        }

        // Quick Day / Evening / Night Cycle Button
        Surface(
            onClick = onCycleTimeOfDay,
            shape = RoundedCornerShape(10.dp),
            color = NavNavy.copy(alpha = 0.90f),
            shadowElevation = 6.dp,
            modifier = Modifier
                .height(36.dp)
                .testTag("time_of_day_cycle_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = when (timeOfDay) {
                        DrivingTimeOfDay.DAY -> Icons.Default.WbSunny
                        DrivingTimeOfDay.EVENING -> Icons.Default.WbTwilight
                        DrivingTimeOfDay.NIGHT -> Icons.Default.Brightness3
                    },
                    contentDescription = "Switch Day, Evening or Night",
                    tint = TrafficAmber,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        // ADAS Toggle Pill
        if (!useLiveGps) {
            Surface(
                onClick = onToggleAdas,
                shape = RoundedCornerShape(10.dp),
                color = if (adasEnabled) NavTeal.copy(alpha = 0.92f) else NavNavy.copy(alpha = 0.88f),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .height(38.dp)
                    .testTag("adas_toggle_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = "Toggle ADAS",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (adasEnabled) "ADAS" else "ADAS OFF",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Autopilot Self-Driving Toggle Pill
            Surface(
                onClick = onToggleAutopilot,
                shape = RoundedCornerShape(10.dp),
                color = if (autopilotEnabled) Color(0xFF0284C7) else NavNavy.copy(alpha = 0.90f),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .height(38.dp)
                    .testTag("autopilot_toggle_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Toggle Autopilot self-driving",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (autopilotEnabled) "PILOT ON" else "PILOT",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Surface(
            onClick = onToggleViewMode,
            shape = RoundedCornerShape(10.dp),
            color = NavNavy.copy(alpha = 0.90f),
            shadowElevation = 6.dp,
            modifier = Modifier
                .height(38.dp)
                .testTag("toggle_cockpit_view_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isInsideCarView) Icons.Default.Map else Icons.Default.DirectionsCar,
                    contentDescription = "Switch view",
                    tint = NavTeal,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (isInsideCarView) "Map" else "Cabin",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (hasLocationPermission) {
            FilledTonalIconButton(
                onClick = onToggleLiveGps,
                modifier = Modifier
                    .size(38.dp)
                    .testTag("drive_gps_toggle_button")
            ) {
                Icon(
                    imageVector = Icons.Default.GpsFixed,
                    contentDescription = "Toggle live GPS",
                    tint = if (useLiveGps) NavTeal else Color.Unspecified,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        if (!followCamera && !isInsideCarView) {
            FilledTonalIconButton(
                onClick = onRecenter,
                modifier = Modifier
                    .size(38.dp)
                    .testTag("drive_recenter_button")
            ) {
                Icon(
                    Icons.Default.MyLocation,
                    contentDescription = "Recenter camera",
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        Button(
            onClick = onStopDriving,
            colors = ButtonDefaults.buttonColors(
                containerColor = TrafficRed,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 0.dp),
            modifier = Modifier
                .height(38.dp)
                .testTag("stop_driving_button")
        ) {
            Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (hasArrived) "Done" else "End",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun LandscapeDrivingCockpitBar(
    routeTrack: RouteTrack,
    driverDistanceMeters: Double,
    driverSpeedKmh: Float,
    engineRpm: Int,
    isCreeping: Boolean,
    driveSide: DriveSide,
    swapCockpitSides: Boolean,
    transmissionType: TransmissionType,
    gearMode: GearMode,
    manualGear: ManualGear,
    steeringWheelLock: SteeringWheelLock,
    turnSignal: TurnSignalMode,
    blinkPhaseOn: Boolean,
    cruiseControlEnabled: Boolean,
    cruiseTargetSpeedKmh: Float,
    autopilotEnabled: Boolean,
    rearCameraOn: Boolean,
    headlightsOn: Boolean = false,
    isHornPressed: Boolean = false,
    isGasPressed: Boolean,
    isBrakePressed: Boolean,
    gasPedalLevel: Float = 0f,
    brakePedalLevel: Float = 0f,
    autoGasActive: Boolean = false,
    autoBrakeActive: Boolean = false,
    steeringInput: Float,
    useLiveGps: Boolean,
    hasArrived: Boolean,
    onGearChange: (GearMode) -> Unit,
    onManualGearChange: (ManualGear) -> Unit,
    onGasPedalChange: (Boolean, Float) -> Unit,
    onBrakePedalChange: (Boolean, Float) -> Unit,
    onSteeringChange: (Float, Boolean) -> Unit,
    onSetTurnSignal: (TurnSignalMode) -> Unit,
    onToggleCruise: () -> Unit,
    onAdjustCruiseSpeed: (Float) -> Unit,
    onToggleRearCamera: () -> Unit,
    onToggleHeadlights: () -> Unit = {},
    onHornPressedChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val total = routeTrack.totalDistanceMeters.coerceAtLeast(1.0)
    val remainingMeters = (total - driverDistanceMeters).coerceAtLeast(0.0)
    val progress = (driverDistanceMeters / total).toFloat().coerceIn(0f, 1f)
    val absSpeed = abs(driverSpeedKmh).toInt()
    val estEtaMinutes = ((remainingMeters / 1000.0) / 36.0 * 60.0).toInt().coerceAtLeast(if (hasArrived) 0 else 1)

    // By default (Right-Hand Drive + !swapCockpitSides): Pedals on Left, Steering Wheel on Right!
    val steeringOnRight = if (driveSide == DriveSide.RIGHT_HAND_DRIVE) !swapCockpitSides else swapCockpitSides

    val shiftReadout = if (transmissionType == TransmissionType.MANUAL) {
        manualGear.code
    } else {
        when (gearMode) {
            GearMode.PARK -> "P"
            GearMode.REVERSE -> "R"
            GearMode.NEUTRAL -> "N"
            GearMode.DRIVE -> when {
                absSpeed < 12 -> "D1"
                absSpeed < 28 -> "D2"
                absSpeed < 48 -> "D3"
                absSpeed < 72 -> "D4"
                else -> "D5"
            }
        }
    }

    val rpmRatio = (engineRpm / 6500f).coerceIn(0.08f, 1f)
    val rpmColor = when {
        engineRpm >= 5400 -> TrafficRed
        engineRpm >= 3900 -> TrafficAmber
        else -> NavTeal
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        // Left Side: Pedals (when steeringOnRight / RHD default) OR Steering Wheel (when LHD)
        if (!useLiveGps) {
            if (steeringOnRight) {
                PedalControlsRow(
                    isGasPressed = isGasPressed,
                    isBrakePressed = isBrakePressed,
                    gasPedalLevel = gasPedalLevel,
                    brakePedalLevel = brakePedalLevel,
                    autoGasActive = autoGasActive,
                    autoBrakeActive = autoBrakeActive,
                    onGasPedalChange = onGasPedalChange,
                    onBrakePedalChange = onBrakePedalChange
                )
            } else {
                SteeringWheelControl(
                    steeringInput = steeringInput,
                    wheelLock = steeringWheelLock,
                    autopilotEnabled = autopilotEnabled,
                    onSteeringChange = onSteeringChange
                )
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }

        // Center Column: Turn Signals / Horn / Headlights / Cruise / Cam Strip + Digital Gauge Cluster & Shifter
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!useLiveGps) {
                TurnSignalAndCruiseBar(
                    turnSignal = turnSignal,
                    blinkPhaseOn = blinkPhaseOn,
                    cruiseControlEnabled = cruiseControlEnabled,
                    cruiseTargetSpeedKmh = cruiseTargetSpeedKmh,
                    rearCameraOn = rearCameraOn,
                    headlightsOn = headlightsOn,
                    isHornPressed = isHornPressed,
                    onSetTurnSignal = onSetTurnSignal,
                    onToggleCruise = onToggleCruise,
                    onAdjustCruiseSpeed = onAdjustCruiseSpeed,
                    onToggleRearCamera = onToggleRearCamera,
                    onToggleHeadlights = onToggleHeadlights,
                    onHornPressedChange = onHornPressedChange
                )
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!useLiveGps) {
                    if (transmissionType == TransmissionType.MANUAL) {
                        ManualGearShifterControl(
                            currentGear = manualGear,
                            onSelectGear = onManualGearChange
                        )
                    } else {
                        GearShifterControl(
                            currentGear = gearMode,
                            onSelectGear = onGearChange
                        )
                    }
                }

                // Digital Instrument Cluster (Speed, RPM Bar, Gear, CREEP, RHD/LHD)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NavNavy.copy(alpha = 0.90f),
                    modifier = Modifier.border(1.dp, NavSlateLight, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(NavSlate),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = shiftReadout,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (shiftReadout == "R") TrafficRed else NavTeal,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "$absSpeed",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "km/h",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NavTeal,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }
                        }

                        // Live Engine RPM Gauge Bar
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = { rpmRatio },
                                modifier = Modifier
                                    .width(86.dp)
                                    .height(5.dp)
                                    .clip(CircleShape),
                                color = rpmColor,
                                trackColor = NavSlate
                            )
                            Text(
                                text = "${engineRpm}rpm",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 9.sp
                            )
                        }

                        // Status Chips Row: CREEP + RHD/LHD + Route Remaining
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(NavSlate)
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = driveSide.code,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (isCreeping) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(TrafficAmber)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                        .testTag("creep_active_badge")
                                ) {
                                    Text(
                                        text = "CREEP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NavNavy,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = if (hasArrived) "ARRIVED" else "${formatKmDist(remainingMeters)} • ${estEtaMinutes}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 10.sp
                            )
                        }

                        // Route progress thin strip
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .width(142.dp)
                                .height(3.dp)
                                .clip(CircleShape),
                            color = NavTeal,
                            trackColor = NavSlate
                        )
                    }
                }
            }
        }

        // Right Side: Steering Wheel (RHD default) OR Pedals (when LHD / swapped)
        if (!useLiveGps) {
            if (steeringOnRight) {
                SteeringWheelControl(
                    steeringInput = steeringInput,
                    wheelLock = steeringWheelLock,
                    autopilotEnabled = autopilotEnabled,
                    onSteeringChange = onSteeringChange
                )
            } else {
                PedalControlsRow(
                    isGasPressed = isGasPressed,
                    isBrakePressed = isBrakePressed,
                    gasPedalLevel = gasPedalLevel,
                    brakePedalLevel = brakePedalLevel,
                    autoGasActive = autoGasActive,
                    autoBrakeActive = autoBrakeActive,
                    onGasPedalChange = onGasPedalChange,
                    onBrakePedalChange = onBrakePedalChange
                )
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }
    }
}

private fun maneuverIcon(type: ManeuverType?): ImageVector = when (type) {
    ManeuverType.LEFT -> Icons.Default.TurnLeft
    ManeuverType.SLIGHT_LEFT -> Icons.AutoMirrored.Filled.RotateLeft
    ManeuverType.RIGHT -> Icons.Default.TurnRight
    ManeuverType.SLIGHT_RIGHT -> Icons.AutoMirrored.Filled.RotateRight
    ManeuverType.UTURN -> Icons.Default.UTurnLeft
    ManeuverType.ROUNDABOUT -> Icons.AutoMirrored.Filled.ArrowForward
    ManeuverType.ARRIVE -> Icons.Default.Flag
    else -> Icons.Default.ArrowUpward
}

fun formatShortDist(meters: Double): String {
    return if (meters >= 1000) {
        "${"%.1f".format(meters / 1000.0)} km"
    } else {
        "${meters.toInt().coerceAtLeast(10)} m"
    }
}

fun formatKmDist(meters: Double): String {
    return if (meters >= 1000) {
        "${"%.1f".format(meters / 1000.0)} km"
    } else {
        "${meters.toInt()} m"
    }
}
