package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GearMode
import com.example.model.ManualGear
import com.example.model.SteeringWheelLock
import com.example.model.TurnSignalMode
import com.example.ui.theme.NavNavy
import com.example.ui.theme.NavSlate
import com.example.ui.theme.NavSlateLight
import com.example.ui.theme.NavTeal
import com.example.ui.theme.TrafficAmber
import com.example.ui.theme.TrafficGreen
import com.example.ui.theme.TrafficRed
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt

@Composable
fun SteeringWheelControl(
    steeringInput: Float,
    wheelLock: SteeringWheelLock,
    autopilotEnabled: Boolean,
    onSteeringChange: (input: Float, touched: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val wheelAngleDeg = steeringInput * wheelLock.halfLockDegrees
    val displayDeg = (steeringInput * (wheelLock.halfLockDegrees * 0.42f)).roundToInt()
    val accentColor = if (autopilotEnabled) Color(0xFF38BDF8) else NavTeal
    val latestSteering by rememberUpdatedState(steeringInput)
    val latestWheelLock by rememberUpdatedState(wheelLock)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(126.dp)
                .testTag("steering_wheel")
                .semantics { contentDescription = "Steering wheel, drag or rotate smoothly to steer" }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val center = Offset(size.width / 2f, size.height / 2f)

                        fun angleFromCenter(pos: Offset): Float {
                            val dx = pos.x - center.x
                            val dy = center.y - pos.y
                            return Math.toDegrees(atan2(dx.toDouble(), dy.toDouble())).toFloat()
                        }

                        var prevPos = down.position
                        var prevAngle = angleFromCenter(down.position)
                        var currentInput = latestSteering
                        onSteeringChange(currentInput, true)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()

                            val curAngle = angleFromCenter(change.position)
                            var deltaAngle = curAngle - prevAngle
                            if (deltaAngle > 180f) deltaAngle -= 360f
                            if (deltaAngle < -180f) deltaAngle += 360f

                            val deltaX = change.position.x - prevPos.x
                            val lockScale = latestWheelLock.halfLockDegrees.coerceAtLeast(90f)
                            // Blend smooth angular wheel rotation + lateral thumb motion
                            val deltaInput = (deltaAngle / lockScale) * 0.85f + (deltaX / (size.width * 1.15f)) * 0.45f
                            currentInput = (currentInput + deltaInput).coerceIn(-1f, 1f)

                            prevPos = change.position
                            prevAngle = curAngle
                            onSteeringChange(currentInput, true)
                        }
                        onSteeringChange(currentInput, false)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f - 10f
                val center = Offset(size.width / 2f, size.height / 2f)

                // Subtle outer turn arc guide
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = radius + 6f,
                    center = center,
                    style = Stroke(width = 3f)
                )

                rotate(degrees = wheelAngleDeg, pivot = center) {
                    // Steering wheel rim shadow
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.45f),
                        radius = radius,
                        center = center + Offset(0f, 4f),
                        style = Stroke(width = 24f)
                    )

                    // Outer dark leather/carbon rim
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color(0xFF334155),
                                Color(0xFF0F172A),
                                Color(0xFF334155),
                                Color(0xFF1E293B),
                                Color(0xFF334155)
                            )
                        ),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 22f)
                    )

                    // Inner metallic highlight ring
                    drawCircle(
                        color = Color(0xFF64748B).copy(alpha = 0.55f),
                        radius = radius - 8f,
                        center = center,
                        style = Stroke(width = 2f)
                    )

                    // Bright top-center 12-o'clock alignment stripe
                    drawLine(
                        color = accentColor,
                        start = Offset(center.x, center.y - radius - 9f),
                        end = Offset(center.x, center.y - radius + 9f),
                        strokeWidth = 10f,
                        cap = StrokeCap.Round
                    )

                    // Left, Right & Bottom metallic spokes
                    drawLine(
                        color = Color(0xFF475569),
                        start = Offset(center.x - radius + 12f, center.y),
                        end = Offset(center.x - 16f, center.y + 4f),
                        strokeWidth = 14f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFF475569),
                        start = Offset(center.x + radius - 12f, center.y),
                        end = Offset(center.x + 16f, center.y + 4f),
                        strokeWidth = 14f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFF475569),
                        start = Offset(center.x, center.y + 16f),
                        end = Offset(center.x, center.y + radius - 12f),
                        strokeWidth = 15f,
                        cap = StrokeCap.Round
                    )

                    // Center horn pad
                    drawCircle(
                        color = Color(0xFF0F172A),
                        radius = 22f,
                        center = center
                    )
                    drawCircle(
                        color = accentColor,
                        radius = 20f,
                        center = center,
                        style = Stroke(width = 2.5f)
                    )
                    drawCircle(
                        color = accentColor,
                        radius = 5f,
                        center = center
                    )
                }
            }
        }

        Text(
            text = when {
                autopilotEnabled -> "AUTOPILOT STEER"
                abs(displayDeg) < 3 -> "CENTER • ${wheelLock.label}"
                displayDeg < 0 -> "LEFT ${abs(displayDeg)}°"
                else -> "RIGHT ${displayDeg}°"
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (autopilotEnabled || abs(displayDeg) >= 3) accentColor else Color.White.copy(alpha = 0.72f),
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun GearShifterControl(
    currentGear: GearMode,
    onSelectGear: (GearMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val gears = GearMode.entries
    val idx = gears.indexOf(currentGear).coerceAtLeast(0)
    val upGear = gears.getOrNull(idx - 1)   // D -> N -> R -> P
    val downGear = gears.getOrNull(idx + 1) // P -> R -> N -> D
    val activeColor = when (currentGear) {
        GearMode.PARK -> TrafficAmber
        GearMode.REVERSE -> TrafficRed
        GearMode.NEUTRAL -> Color(0xFF64748B)
        GearMode.DRIVE -> NavTeal
    }

    UpDownGearSwitcher(
        currentCode = currentGear.code,
        currentName = currentGear.label.uppercase(),
        activeColor = activeColor,
        upTargetCode = upGear?.code,
        downTargetCode = downGear?.code,
        footerLabel = "AUTO GEAR",
        upTestTag = "gear_up_button",
        downTestTag = "gear_down_button",
        upContentDescription = "Shift gear up to ${upGear?.label ?: "top"}",
        downContentDescription = "Shift gear down to ${downGear?.label ?: "bottom"}",
        onShiftUp = { upGear?.let(onSelectGear) },
        onShiftDown = { downGear?.let(onSelectGear) },
        modifier = modifier
    )
}

@Composable
fun ManualGearShifterControl(
    currentGear: ManualGear,
    onSelectGear: (ManualGear) -> Unit,
    modifier: Modifier = Modifier
) {
    val gears = ManualGear.entries
    val idx = gears.indexOf(currentGear).coerceAtLeast(0)
    val upGear = gears.getOrNull(idx + 1)   // R -> N -> 1 -> 2 -> 3 -> 4 -> 5
    val downGear = gears.getOrNull(idx - 1) // 5 -> 4 -> 3 -> 2 -> 1 -> N -> R
    val activeColor = when (currentGear) {
        ManualGear.REVERSE -> TrafficRed
        ManualGear.NEUTRAL -> Color(0xFF64748B)
        else -> NavTeal
    }
    val gearName = when (currentGear) {
        ManualGear.REVERSE -> "REV"
        ManualGear.NEUTRAL -> "NEU"
        else -> "GEAR ${currentGear.code}"
    }

    UpDownGearSwitcher(
        currentCode = currentGear.code,
        currentName = gearName,
        activeColor = activeColor,
        upTargetCode = upGear?.code,
        downTargetCode = downGear?.code,
        footerLabel = "MANUAL SHIFT",
        upTestTag = "manual_gear_up_button",
        downTestTag = "manual_gear_down_button",
        upContentDescription = "Shift manual gear up to ${upGear?.code ?: "top"}",
        downContentDescription = "Shift manual gear down to ${downGear?.code ?: "bottom"}",
        onShiftUp = { upGear?.let(onSelectGear) },
        onShiftDown = { downGear?.let(onSelectGear) },
        modifier = modifier
    )
}

@Composable
private fun UpDownGearSwitcher(
    currentCode: String,
    currentName: String,
    activeColor: Color,
    upTargetCode: String?,
    downTargetCode: String?,
    footerLabel: String,
    upTestTag: String,
    downTestTag: String,
    upContentDescription: String,
    downContentDescription: String,
    onShiftUp: () -> Unit,
    onShiftDown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeBg by animateColorAsState(
        targetValue = activeColor,
        label = "active_gear_bg"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .width(78.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(NavSlate)
                .border(1.5.dp, NavSlateLight, RoundedCornerShape(16.dp))
                .padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // UP Button
            Surface(
                onClick = onShiftUp,
                enabled = upTargetCode != null,
                shape = RoundedCornerShape(11.dp),
                color = if (upTargetCode != null) NavNavy.copy(alpha = 0.92f) else NavNavy.copy(alpha = 0.35f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(upTestTag)
                    .semantics { contentDescription = upContentDescription }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = null,
                        tint = if (upTargetCode != null) Color.White else Color.White.copy(alpha = 0.28f),
                        modifier = Modifier.size(22.dp)
                    )
                    if (upTargetCode != null) {
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = upTargetCode,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Current Gear Pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(activeBg)
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (currentCode == currentName) currentCode else "$currentCode • $currentName",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    fontSize = 10.sp
                )
            }

            // DOWN Button
            Surface(
                onClick = onShiftDown,
                enabled = downTargetCode != null,
                shape = RoundedCornerShape(11.dp),
                color = if (downTargetCode != null) NavNavy.copy(alpha = 0.92f) else NavNavy.copy(alpha = 0.35f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(downTestTag)
                    .semantics { contentDescription = downContentDescription }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = if (downTargetCode != null) Color.White else Color.White.copy(alpha = 0.28f),
                        modifier = Modifier.size(22.dp)
                    )
                    if (downTargetCode != null) {
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = downTargetCode,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Text(
            text = footerLabel,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.72f),
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp
        )
    }
}

@Composable
fun TurnSignalAndCruiseBar(
    turnSignal: TurnSignalMode,
    blinkPhaseOn: Boolean,
    cruiseControlEnabled: Boolean,
    cruiseTargetSpeedKmh: Float,
    rearCameraOn: Boolean,
    headlightsOn: Boolean = false,
    isHornPressed: Boolean = false,
    onSetTurnSignal: (TurnSignalMode) -> Unit,
    onToggleCruise: () -> Unit,
    onAdjustCruiseSpeed: (Float) -> Unit,
    onToggleRearCamera: () -> Unit,
    onToggleHeadlights: () -> Unit = {},
    onHornPressedChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val leftActive = (turnSignal == TurnSignalMode.LEFT || turnSignal == TurnSignalMode.HAZARD) && blinkPhaseOn
    val rightActive = (turnSignal == TurnSignalMode.RIGHT || turnSignal == TurnSignalMode.HAZARD) && blinkPhaseOn
    val hazardSelected = turnSignal == TurnSignalMode.HAZARD

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(NavNavy.copy(alpha = 0.90f))
            .border(1.dp, NavSlateLight, RoundedCornerShape(14.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Horn (Press & Hold)
        Box(
            modifier = Modifier
                .size(width = 34.dp, height = 34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(if (isHornPressed) TrafficAmber else NavSlate)
                .testTag("horn_button")
                .semantics { contentDescription = "Car horn, press and hold to honk" }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        try {
                            onHornPressedChange(true)
                            waitForUpOrCancellation()
                        } finally {
                            onHornPressedChange(false)
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Campaign,
                contentDescription = "Horn",
                tint = if (isHornPressed) NavNavy else Color.White,
                modifier = Modifier.size(17.dp)
            )
        }

        // Left Indicator
        Surface(
            onClick = { onSetTurnSignal(TurnSignalMode.LEFT) },
            shape = RoundedCornerShape(9.dp),
            color = if (leftActive) TrafficAmber else NavSlate,
            modifier = Modifier
                .size(width = 34.dp, height = 34.dp)
                .testTag("indicator_left_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Left indicator",
                    tint = if (leftActive) NavNavy else Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        // Hazard Indicator
        Surface(
            onClick = { onSetTurnSignal(TurnSignalMode.HAZARD) },
            shape = RoundedCornerShape(9.dp),
            color = if (hazardSelected && blinkPhaseOn) TrafficRed else if (hazardSelected) TrafficRed.copy(alpha = 0.45f) else NavSlate,
            modifier = Modifier
                .size(width = 34.dp, height = 34.dp)
                .testTag("indicator_hazard_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = "Hazard lights",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Right Indicator
        Surface(
            onClick = { onSetTurnSignal(TurnSignalMode.RIGHT) },
            shape = RoundedCornerShape(9.dp),
            color = if (rightActive) TrafficAmber else NavSlate,
            modifier = Modifier
                .size(width = 34.dp, height = 34.dp)
                .testTag("indicator_right_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Right indicator",
                    tint = if (rightActive) NavNavy else Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        // Headlights Toggle
        Surface(
            onClick = onToggleHeadlights,
            shape = RoundedCornerShape(9.dp),
            color = if (headlightsOn) Color(0xFF2563EB) else NavSlate,
            modifier = Modifier
                .size(width = 34.dp, height = 34.dp)
                .testTag("headlights_toggle_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Lightbulb,
                    contentDescription = "Toggle headlights",
                    tint = if (headlightsOn) Color(0xFFFEF08A) else Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Cruise Control Toggle + +/- Speed
        Surface(
            onClick = onToggleCruise,
            shape = RoundedCornerShape(9.dp),
            color = if (cruiseControlEnabled) TrafficGreen else NavSlate,
            modifier = Modifier
                .height(34.dp)
                .testTag("cruise_control_toggle")
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (cruiseControlEnabled) "CC ${cruiseTargetSpeedKmh.toInt()}" else "CRUISE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            }
        }

        if (cruiseControlEnabled) {
            Surface(
                onClick = { onAdjustCruiseSpeed(-5f) },
                shape = RoundedCornerShape(8.dp),
                color = NavSlate,
                modifier = Modifier
                    .size(32.dp)
                    .testTag("cruise_minus_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease cruise speed", tint = Color.White, modifier = Modifier.size(15.dp))
                }
            }
            Surface(
                onClick = { onAdjustCruiseSpeed(5f) },
                shape = RoundedCornerShape(8.dp),
                color = NavSlate,
                modifier = Modifier
                    .size(32.dp)
                    .testTag("cruise_plus_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Add, contentDescription = "Increase cruise speed", tint = Color.White, modifier = Modifier.size(15.dp))
                }
            }
        }

        // Manual Back Camera Button
        Surface(
            onClick = onToggleRearCamera,
            shape = RoundedCornerShape(9.dp),
            color = if (rearCameraOn) NavTeal else NavSlate,
            modifier = Modifier
                .height(34.dp)
                .testTag("rear_cam_toggle_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Videocam,
                    contentDescription = "Back camera",
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = "CAM",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
fun PedalControlsRow(
    isGasPressed: Boolean,
    isBrakePressed: Boolean,
    gasPedalLevel: Float = if (isGasPressed) 1f else 0f,
    brakePedalLevel: Float = if (isBrakePressed) 1f else 0f,
    autoGasActive: Boolean = false,
    autoBrakeActive: Boolean = false,
    onGasPedalChange: (Boolean, Float) -> Unit,
    onBrakePedalChange: (Boolean, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val effectiveBrake = isBrakePressed || autoBrakeActive
    val effectiveGas = isGasPressed || autoGasActive
    val displayBrakeLevel = when {
        autoBrakeActive && !isBrakePressed -> 0.85f
        isBrakePressed -> brakePedalLevel.coerceIn(0.20f, 1f)
        else -> 0f
    }
    val displayGasLevel = when {
        autoGasActive && !isGasPressed -> 0.78f
        isGasPressed -> gasPedalLevel.coerceIn(0.20f, 1f)
        else -> 0f
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        // BRAKE PEDAL (Bottom = Soft Brake, Slide Up = Firm Brake)
        val brakeScale by animateFloatAsState(
            targetValue = 1f - (displayBrakeLevel * 0.08f),
            animationSpec = spring(),
            label = "brake_scale"
        )
        Box(
            modifier = Modifier
                .width(58.dp)
                .height(94.dp)
                .scale(brakeScale)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF334155), Color(0xFF1E293B))
                    )
                )
                .border(
                    width = 2.dp,
                    color = if (effectiveBrake) Color(0xFFFCA5A5) else TrafficRed.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(14.dp)
                )
                .testTag("brake_pedal")
                .semantics { contentDescription = "Brake pedal, touch gently near bottom for soft braking or slide up for full braking" }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        fun calcLevel(y: Float): Float {
                            val frac = (1f - (y / size.height.toFloat().coerceAtLeast(1f))).coerceIn(0f, 1f)
                            return (0.24f + frac * 0.76f).coerceIn(0.24f, 1f)
                        }
                        try {
                            onBrakePedalChange(true, calcLevel(down.position.y))
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                change.consume()
                                onBrakePedalChange(true, calcLevel(change.position.y))
                            }
                        } finally {
                            onBrakePedalChange(false, 0f)
                        }
                    }
                }
        ) {
            // Live Bottom-Up Pressure Fill
            if (displayBrakeLevel > 0.01f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(displayBrakeLevel)
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(TrafficRed.copy(alpha = 0.92f), Color(0xFF991B1B))
                            )
                        )
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 8.dp)
            ) {
                repeat(4) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (effectiveBrake) 0.58f else 0.22f))
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = when {
                        autoBrakeActive && !isBrakePressed -> "AUTO"
                        isBrakePressed && displayBrakeLevel < 0.45f -> "SOFT"
                        isBrakePressed && displayBrakeLevel < 0.78f -> "MED"
                        isBrakePressed -> "FULL"
                        else -> "BRAKE"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            }
        }

        // ACCELERATOR (RACE) PEDAL (Bottom = Soft Throttle, Slide Up = Full Throttle)
        val gasScale by animateFloatAsState(
            targetValue = 1f - (displayGasLevel * 0.07f),
            animationSpec = spring(),
            label = "gas_scale"
        )
        Box(
            modifier = Modifier
                .width(64.dp)
                .height(118.dp)
                .scale(gasScale)
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 12.dp, bottomEnd = 12.dp))
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF475569), Color(0xFF1E293B))
                    )
                )
                .border(
                    width = 2.dp,
                    color = if (effectiveGas) Color(0xFF6EE7B7) else NavTeal.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 12.dp, bottomEnd = 12.dp)
                )
                .testTag("accel_pedal")
                .semantics { contentDescription = "Accelerator pedal, touch gently near bottom for soft acceleration or slide up for full power" }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        fun calcLevel(y: Float): Float {
                            val frac = (1f - (y / size.height.toFloat().coerceAtLeast(1f))).coerceIn(0f, 1f)
                            return (0.24f + frac * 0.76f).coerceIn(0.24f, 1f)
                        }
                        try {
                            onGasPedalChange(true, calcLevel(down.position.y))
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                change.consume()
                                onGasPedalChange(true, calcLevel(change.position.y))
                            }
                        } finally {
                            onGasPedalChange(false, 0f)
                        }
                    }
                }
        ) {
            // Live Bottom-Up Throttle Fill
            if (displayGasLevel > 0.01f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(displayGasLevel)
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(TrafficGreen.copy(alpha = 0.92f), NavTeal)
                            )
                        )
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 9.dp)
            ) {
                repeat(5) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (effectiveGas) 0.68f else 0.28f))
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = when {
                        autoGasActive && !isGasPressed -> "AUTO"
                        isGasPressed && displayGasLevel < 0.45f -> "SOFT"
                        isGasPressed && displayGasLevel < 0.78f -> "MED"
                        isGasPressed -> "FULL"
                        else -> "RACE"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
