package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.NearbyHazard
import com.example.model.RouteTrack
import com.example.model.TrafficAgent
import com.example.ui.map.draw3DRoadEntity
import com.example.ui.theme.NavNavy
import com.example.ui.theme.NavSlateLight
import com.example.ui.theme.NavTeal
import com.example.ui.theme.TrafficAmber
import com.example.ui.theme.TrafficGreen
import com.example.ui.theme.TrafficRed

@Composable
fun RearCameraOverlay(
    routeTrack: RouteTrack?,
    driverDistanceMeters: Double,
    driverLaneOffsetMeters: Double,
    steeringInput: Float,
    isReverseGear: Boolean,
    trafficAgents: List<TrafficAgent>,
    rearHazard: NearbyHazard?,
    onCloseManualCam: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = NavNavy.copy(alpha = 0.95f),
        shadowElevation = 12.dp,
        modifier = modifier
            .width(248.dp)
            .height(146.dp)
            .border(
                width = 2.dp,
                color = if (isReverseGear) TrafficRed.copy(alpha = 0.85f) else NavTeal.copy(alpha = 0.85f),
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("rear_camera_overlay")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Wide-angle Rear Camera Live Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
            ) {
                val w = size.width
                val h = size.height
                val horizonY = h * 0.28f
                val focal = h * 0.86f
                val eyeHeight = 1.15f

                // Sky & Asphalt looking backwards
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF0F172A), Color(0xFF334155))
                    ),
                    topLeft = Offset.Zero,
                    size = Size(w, horizonY)
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF1E293B), Color(0xFF0B1120))
                    ),
                    topLeft = Offset(0f, horizonY),
                    size = Size(w, h - horizonY)
                )

                fun projX(latM: Double, depth: Double): Float {
                    val d = depth.coerceAtLeast(1.8).toFloat()
                    return w * 0.5f - (latM.toFloat() * focal * 0.95f) / d
                }

                fun projY(depth: Double): Float {
                    val d = depth.coerceAtLeast(1.8).toFloat()
                    return horizonY + (eyeHeight * focal) / d
                }

                // Road edges & lane dashes behind
                val farD = 75.0
                val nearD = 2.2
                val roadPath = Path().apply {
                    moveTo(projX(-10.5 - driverLaneOffsetMeters, farD), projY(farD))
                    lineTo(projX(10.5 - driverLaneOffsetMeters, farD), projY(farD))
                    lineTo(projX(10.5 - driverLaneOffsetMeters, nearD), projY(nearD))
                    lineTo(projX(-10.5 - driverLaneOffsetMeters, nearD), projY(nearD))
                    close()
                }
                drawPath(roadPath, Color(0xFF334155))

                drawLine(
                    color = Color(0xFFFACC15).copy(alpha = 0.75f),
                    start = Offset(projX(0.0 - driverLaneOffsetMeters, farD), projY(farD)),
                    end = Offset(projX(0.0 - driverLaneOffsetMeters, nearD), projY(nearD)),
                    strokeWidth = 2.5f
                )

                // Traffic behind driver (within 95m behind)
                val totalLen = routeTrack?.totalDistanceMeters ?: 1000.0
                val rearAgents = trafficAgents.mapNotNull { agent ->
                    var behind = driverDistanceMeters - agent.distanceAlongRoute
                    if (behind < -totalLen * 0.5) behind += totalLen
                    if (behind > totalLen * 0.5) behind -= totalLen
                    if (behind in 2.4..95.0) {
                        agent to behind
                    } else null
                }.sortedByDescending { it.second }

                for ((agent, behind) in rearAgents) {
                    val latDiff = agent.laneOffsetMeters - driverLaneOffsetMeters
                    val sx = projX(latDiff, behind)
                    val sy = projY(behind)
                    val s = ((focal * 0.056f) / behind.toFloat()).coerceIn(0.09f, 2.2f)
                    draw3DRoadEntity(
                        agent = agent,
                        bottomCenter = Offset(sx, sy),
                        scale = s
                    )
                }

                // Dynamic Bending Reverse Parking Guidelines
                val bendPx = steeringInput * w * 0.24f
                val leftBaseX = w * 0.24f
                val rightBaseX = w * 0.76f
                val topLeftX = (w * 0.38f + bendPx).coerceIn(w * 0.10f, w * 0.65f)
                val topRightX = (w * 0.62f + bendPx).coerceIn(w * 0.35f, w * 0.90f)

                val leftCurve = Path().apply {
                    moveTo(leftBaseX, h * 0.98f)
                    quadraticTo(
                        (leftBaseX + topLeftX) * 0.5f + bendPx * 0.2f,
                        h * 0.68f,
                        topLeftX,
                        h * 0.42f
                    )
                }
                val rightCurve = Path().apply {
                    moveTo(rightBaseX, h * 0.98f)
                    quadraticTo(
                        (rightBaseX + topRightX) * 0.5f + bendPx * 0.2f,
                        h * 0.68f,
                        topRightX,
                        h * 0.42f
                    )
                }
                drawPath(leftCurve, TrafficGreen, style = Stroke(width = 4f, cap = StrokeCap.Round))
                drawPath(rightCurve, TrafficGreen, style = Stroke(width = 4f, cap = StrokeCap.Round))

                // Amber 1.5m zone bar
                drawLine(
                    color = TrafficAmber,
                    start = Offset((leftBaseX + topLeftX) * 0.48f + bendPx * 0.35f, h * 0.66f),
                    end = Offset((rightBaseX + topRightX) * 0.52f + bendPx * 0.35f, h * 0.66f),
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round
                )
                // Red 0.6m danger bumper bar
                drawLine(
                    color = TrafficRed,
                    start = Offset(leftBaseX + w * 0.04f, h * 0.85f),
                    end = Offset(rightBaseX - w * 0.04f, h * 0.85f),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )

                // Fisheye vignette subtle frame
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.28f),
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = CornerRadius(14f),
                    style = Stroke(width = 6f)
                )
            }

            // Top Camera Header Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(TrafficRed)
                    )
                    Spacer(Modifier.width(5.dp))
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = "Back camera",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isReverseGear) "REVERSE CAM" else "REAR CAM",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }

                if (!isReverseGear) {
                    IconButton(
                        onClick = onCloseManualCam,
                        modifier = Modifier
                            .size(24.dp)
                            .testTag("close_rear_cam_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close rear camera",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            // Bottom Parking Ultrasonic Sensor Pill
            val sensorColor = when {
                rearHazard != null && rearHazard.distanceAheadMeters <= 5 -> TrafficRed
                rearHazard != null && rearHazard.distanceAheadMeters <= 12 -> TrafficAmber
                else -> TrafficGreen
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = NavNavy.copy(alpha = 0.88f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
                    .border(1.dp, NavSlateLight, RoundedCornerShape(8.dp))
            ) {
                Text(
                    text = if (rearHazard != null) {
                        "${rearHazard.type.shortLabel.uppercase()} • ${rearHazard.distanceAheadMeters}m BEHIND"
                    } else {
                        "REAR SENSORS CLEAR"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = sensorColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}
