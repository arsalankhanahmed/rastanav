package com.example.ui.map

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import com.example.model.DrivingTimeOfDay
import com.example.model.JunctionFeature
import com.example.model.ManeuverType
import com.example.model.RoadBuilding
import com.example.model.TrafficSignalColor

private val signTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.WHITE
    textAlign = Paint.Align.CENTER
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
}

internal fun DrawScope.drawJunctionCrossRoad(
    centerX: Float,
    yBase: Float,
    yFarEdge: Float,
    scale: Float,
    maneuverType: ManeuverType,
    hasTrafficLight: Boolean,
    signalColor: TrafficSignalColor,
    roadName: String,
    timeOfDay: DrivingTimeOfDay,
    w: Float,
    horizonY: Float = 0f,
    alpha: Float = 1f
) {
    val a = alpha.coerceIn(0f, 1f)
    if (a <= 0.01f) return

    val roadColor = when (timeOfDay) {
        DrivingTimeOfDay.NIGHT -> Color(0xFF1E293B)
        DrivingTimeOfDay.EVENING -> Color(0xFF283548)
        DrivingTimeOfDay.DAY -> Color(0xFF334155)
    }.copy(alpha = a)

    // 1. Intersecting Cross-Road Asphalt Strip (clamped safely below horizon)
    val roadTop = yFarEdge.coerceAtMost(yBase - 2f).coerceAtLeast(horizonY + 1f)
    val roadBottom = (yBase + (22f * scale).coerceAtLeast(3f)).coerceAtLeast(roadTop + 4f)
    val leftEdge = when (maneuverType) {
        ManeuverType.RIGHT, ManeuverType.SLIGHT_RIGHT -> (centerX - 11f * scale).coerceIn(0f, w)
        else -> 0f
    }
    val rightEdge = when (maneuverType) {
        ManeuverType.LEFT, ManeuverType.SLIGHT_LEFT -> (centerX + 11f * scale).coerceIn(0f, w)
        else -> w
    }
    if (rightEdge > leftEdge + 2f) {
        drawRect(
            color = roadColor,
            topLeft = Offset(leftEdge, roadTop),
            size = Size((rightEdge - leftEdge).coerceAtLeast(6f), (roadBottom - roadTop).coerceAtLeast(4f))
        )
    }

    // 2. White Stop Line & Zebra Crossing Stripes
    val stripeCount = 6
    val stripeW = (8f * scale).coerceAtLeast(2f)
    val stripeGap = stripeW * 1.85f
    val startX = centerX - (stripeCount * stripeGap) * 0.5f
    val stripeH = (9f * scale).coerceIn(2f, 18f)
    for (i in 0 until stripeCount) {
        drawRect(
            color = Color.White.copy(alpha = 0.85f * a),
            topLeft = Offset(startX + i * stripeGap, (yBase - stripeH * 0.4f).coerceAtLeast(horizonY + 1f)),
            size = Size(stripeW, stripeH)
        )
    }

    // 3. Roundabout (Chowrangi) Center Island + Monument
    if (maneuverType == ManeuverType.ROUNDABOUT) {
        val islandW = (92f * scale).coerceAtLeast(16f)
        val islandH = (24f * scale).coerceAtLeast(6f)
        drawOval(
            color = Color(0xFFCBD5E1).copy(alpha = a),
            topLeft = Offset(centerX - islandW * 0.54f, yBase - islandH * 0.65f),
            size = Size(islandW * 1.08f, islandH * 1.15f)
        )
        drawOval(
            color = (if (timeOfDay == DrivingTimeOfDay.NIGHT) Color(0xFF14532D) else Color(0xFF16A34A)).copy(alpha = a),
            topLeft = Offset(centerX - islandW * 0.5f, yBase - islandH * 0.6f),
            size = Size(islandW, islandH)
        )
        // Central monument column
        drawRoundRect(
            color = Color(0xFFE2E8F0).copy(alpha = a),
            topLeft = Offset(centerX - 8f * scale, yBase - 44f * scale),
            size = Size(16f * scale, 36f * scale),
            cornerRadius = CornerRadius(4f * scale)
        )
        drawCircle(
            color = Color(0xFF00A896).copy(alpha = a),
            radius = 7f * scale,
            center = Offset(centerX, yBase - 48f * scale)
        )
    } else {
        // Yellow-black warning Chevron Board across the T-junction edge so turn reason is crystal clear
        val chevW = (76f * scale).coerceAtLeast(14f)
        val chevH = (16f * scale).coerceAtLeast(4f)
        val chevY = (roadTop - chevH - (4f * scale)).coerceAtLeast(horizonY - chevH * 0.5f)
        drawRoundRect(
            color = Color(0xFFFACC15).copy(alpha = a),
            topLeft = Offset(centerX - chevW * 0.5f, chevY),
            size = Size(chevW, chevH),
            cornerRadius = CornerRadius(3f * scale)
        )
        val isLeft = maneuverType == ManeuverType.LEFT || maneuverType == ManeuverType.SLIGHT_LEFT
        val dirSign = if (isLeft) -1f else 1f
        for (c in -1..1) {
            val cx = centerX + c * (chevW * 0.28f)
            val cy = chevY + chevH * 0.5f
            drawLine(
                color = Color(0xFF0F172A).copy(alpha = a),
                start = Offset(cx - 5f * scale * dirSign, cy - 4f * scale),
                end = Offset(cx + 5f * scale * dirSign, cy),
                strokeWidth = (2.8f * scale).coerceAtLeast(1.2f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF0F172A).copy(alpha = a),
                start = Offset(cx + 5f * scale * dirSign, cy),
                end = Offset(cx - 5f * scale * dirSign, cy + 4f * scale),
                strokeWidth = (2.8f * scale).coerceAtLeast(1.2f),
                cap = StrokeCap.Round
            )
        }
    }

    // 4. Green Highway Direction Signboard on Roadside
    if (scale > 0.26f) {
        val poleX = centerX + 58f * scale
        val boardW = (84f * scale).coerceAtLeast(36f)
        val boardH = (32f * scale).coerceAtLeast(14f)
        val boardTop = yBase - 84f * scale
        drawLine(
            color = Color(0xFF64748B).copy(alpha = a),
            start = Offset(poleX, yBase),
            end = Offset(poleX, boardTop + boardH),
            strokeWidth = (4f * scale).coerceAtLeast(1.5f)
        )
        drawRoundRect(
            color = Color(0xFF065F46).copy(alpha = a),
            topLeft = Offset(poleX - boardW * 0.5f, boardTop),
            size = Size(boardW, boardH),
            cornerRadius = CornerRadius(4f * scale)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = a),
            topLeft = Offset(poleX - boardW * 0.5f + 2f, boardTop + 2f),
            size = Size(boardW - 4f, boardH - 4f),
            cornerRadius = CornerRadius(3f * scale),
            style = Stroke(width = (1.5f * scale).coerceAtLeast(1f))
        )
        if (scale > 0.42f && a > 0.35f) {
            val arrow = when (maneuverType) {
                ManeuverType.LEFT, ManeuverType.SLIGHT_LEFT -> "← "
                ManeuverType.RIGHT, ManeuverType.SLIGHT_RIGHT -> "→ "
                ManeuverType.ROUNDABOUT -> "↻ "
                ManeuverType.UTURN -> "↺ "
                else -> "↑ "
            }
            val label = (arrow + roadName).take(16)
            drawIntoCanvas { canvas ->
                signTextPaint.textSize = (9.5f * scale).coerceIn(8f, 22f)
                signTextPaint.alpha = (a * 255).toInt().coerceIn(0, 255)
                canvas.nativeCanvas.drawText(
                    label,
                    poleX,
                    boardTop + boardH * 0.64f,
                    signTextPaint
                )
                signTextPaint.alpha = 255
            }
        }
    }

    // 5. Traffic Signal Pole & Glowing R/A/G Lenses
    if (hasTrafficLight && scale > 0.16f) {
        val sigX = centerX - 54f * scale
        val poleTopY = yBase - 88f * scale
        drawLine(
            color = Color(0xFF334155).copy(alpha = a),
            start = Offset(sigX, yBase),
            end = Offset(sigX, poleTopY),
            strokeWidth = (4.5f * scale).coerceAtLeast(1.5f)
        )
        val boxW = (18f * scale).coerceAtLeast(6f)
        val boxH = (42f * scale).coerceAtLeast(14f)
        drawRoundRect(
            color = Color(0xFF0F172A).copy(alpha = a),
            topLeft = Offset(sigX - boxW * 0.5f, poleTopY - boxH * 0.25f),
            size = Size(boxW, boxH),
            cornerRadius = CornerRadius(4f * scale)
        )
        val rRadius = (4.2f * scale).coerceAtLeast(1.8f)
        val redCenter = Offset(sigX, poleTopY - boxH * 0.04f)
        val amberCenter = Offset(sigX, poleTopY + boxH * 0.24f)
        val greenCenter = Offset(sigX, poleTopY + boxH * 0.52f)

        drawCircle(
            color = (if (signalColor == TrafficSignalColor.RED) Color(0xFFEF4444) else Color(0xFF450A0A)).copy(alpha = a),
            radius = rRadius,
            center = redCenter
        )
        drawCircle(
            color = (if (signalColor == TrafficSignalColor.AMBER) Color(0xFFF59E0B) else Color(0xFF451A03)).copy(alpha = a),
            radius = rRadius,
            center = amberCenter
        )
        drawCircle(
            color = (if (signalColor == TrafficSignalColor.GREEN) Color(0xFF22C55E) else Color(0xFF052E16)).copy(alpha = a),
            radius = rRadius,
            center = greenCenter
        )

        // Glowing halo around active lens
        val activeCenter = when (signalColor) {
            TrafficSignalColor.RED -> redCenter
            TrafficSignalColor.AMBER -> amberCenter
            TrafficSignalColor.GREEN -> greenCenter
        }
        val glowColor = when (signalColor) {
            TrafficSignalColor.RED -> Color(0xFFEF4444)
            TrafficSignalColor.AMBER -> Color(0xFFF59E0B)
            TrafficSignalColor.GREEN -> Color(0xFF22C55E)
        }
        drawCircle(
            color = glowColor.copy(alpha = (if (timeOfDay == DrivingTimeOfDay.NIGHT) 0.50f else 0.30f) * a),
            radius = rRadius * 2.6f,
            center = activeCenter
        )
    }
}

internal fun DrawScope.draw3DBuilding(
    building: RoadBuilding,
    bottomCenter: Offset,
    scale: Float,
    timeOfDay: DrivingTimeOfDay,
    alpha: Float = 1f
) {
    val a = alpha.coerceIn(0f, 1f)
    if (a <= 0.02f) return
    val bw = (building.widthMeters * 5.2f * scale).coerceAtLeast(10f)
    val floorH = (16f * scale).coerceAtLeast(4f)
    val bh = floorH * building.floors
    val x = bottomCenter.x
    val y = bottomCenter.y

    val palettes = listOf(
        Color(0xFFE2E8F0) to Color(0xFF94A3B8), // Concrete / Glass
        Color(0xFFFDE68A) to Color(0xFFD97706), // Sandstone Plaza
        Color(0xFFBAE6FD) to Color(0xFF0284C7), // Modern Blue Tower
        Color(0xFFFECACA) to Color(0xFFDC2626), // Brick Commercial
        Color(0xFFD1FAE5) to Color(0xFF059669)  // Trade Center
    )
    val (dayFront, dayTrim) = palettes[building.colorIndex % palettes.size]
    val nightDim = when (timeOfDay) {
        DrivingTimeOfDay.DAY -> 1f
        DrivingTimeOfDay.EVENING -> 0.72f
        DrivingTimeOfDay.NIGHT -> 0.42f
    }
    val frontColor = Color(
        red = dayFront.red * nightDim,
        green = dayFront.green * nightDim,
        blue = dayFront.blue * nightDim,
        alpha = a
    )
    val sideColor = Color(
        red = dayTrim.red * nightDim * 0.75f,
        green = dayTrim.green * nightDim * 0.75f,
        blue = dayTrim.blue * nightDim * 0.75f,
        alpha = a
    )

    // Ground shadow
    drawRect(
        color = Color.Black.copy(alpha = 0.25f * a),
        topLeft = Offset(x - bw * 0.52f, y - 3f * scale),
        size = Size(bw * 1.08f, 6f * scale)
    )

    // Main front facade
    val facadeLeft = x - bw * 0.5f
    val facadeTop = y - bh
    drawRect(
        color = frontColor,
        topLeft = Offset(facadeLeft, facadeTop),
        size = Size(bw, bh)
    )

    // Subtle 3D side depth extrusion
    val sideW = bw * 0.16f
    val sidePath = Path().apply {
        moveTo(facadeLeft + bw, facadeTop)
        lineTo(facadeLeft + bw + sideW, facadeTop + 5f * scale)
        lineTo(facadeLeft + bw + sideW, y)
        lineTo(facadeLeft + bw, y)
        close()
    }
    drawPath(sidePath, sideColor)

    // Roofline parapet trim
    drawRect(
        color = sideColor,
        topLeft = Offset(facadeLeft - 2f * scale, facadeTop - 4f * scale),
        size = Size(bw + 4f * scale, 5f * scale)
    )

    // Windows Grid (glow warm amber at Evening/Night!)
    val cols = 4
    val winColor = when (timeOfDay) {
        DrivingTimeOfDay.NIGHT -> Color(0xFFFEF08A).copy(alpha = 0.88f * a)
        DrivingTimeOfDay.EVENING -> Color(0xFFFDE047).copy(alpha = 0.65f * a)
        DrivingTimeOfDay.DAY -> Color(0xFF1E293B).copy(alpha = 0.78f * a)
    }
    val padX = bw * 0.12f
    val colSpan = (bw - padX * 2f) / cols
    for (f in 0 until building.floors - 1) {
        val wy = facadeTop + 6f * scale + f * floorH
        for (c in 0 until cols) {
            val wx = facadeLeft + padX + c * colSpan + colSpan * 0.15f
            drawRoundRect(
                color = winColor,
                topLeft = Offset(wx, wy),
                size = Size(colSpan * 0.68f, floorH * 0.58f),
                cornerRadius = CornerRadius(1.5f * scale)
            )
        }
    }

    // Ground-floor shop awning + building fascia signboard
    val awningH = floorH * 0.92f
    drawRect(
        color = dayTrim.copy(alpha = a),
        topLeft = Offset(facadeLeft, y - awningH),
        size = Size(bw, awningH * 0.35f)
    )
    drawRect(
        color = Color(0xFF0F172A).copy(alpha = a),
        topLeft = Offset(facadeLeft + bw * 0.1f, y - awningH * 0.65f),
        size = Size(bw * 0.8f, awningH * 0.65f)
    )

    if (building.isCornerLandmark && scale > 0.35f && a > 0.35f) {
        drawIntoCanvas { canvas ->
            signTextPaint.textSize = (8.5f * scale).coerceIn(8f, 18f)
            signTextPaint.alpha = (a * 255).toInt().coerceIn(0, 255)
            canvas.nativeCanvas.drawText(
                building.name.take(18),
                x,
                y - awningH - 4f * scale,
                signTextPaint
            )
            signTextPaint.alpha = 255
        }
    }
}

internal fun DrawScope.drawHeadlightBeams(w: Float, h: Float, horizonY: Float) {
    val leftBeam = Path().apply {
        moveTo(w * 0.24f, h * 0.70f)
        lineTo(w * 0.06f, horizonY + 8f)
        lineTo(w * 0.44f, horizonY + 8f)
        lineTo(w * 0.36f, h * 0.70f)
        close()
    }
    val rightBeam = Path().apply {
        moveTo(w * 0.64f, h * 0.70f)
        lineTo(w * 0.56f, horizonY + 8f)
        lineTo(w * 0.94f, horizonY + 8f)
        lineTo(w * 0.76f, h * 0.70f)
        close()
    }
    val beamBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFFEF9C3).copy(alpha = 0.04f),
            Color(0xFFFEF08A).copy(alpha = 0.26f)
        ),
        startY = horizonY,
        endY = h * 0.72f
    )
    drawPath(leftBeam, beamBrush)
    drawPath(rightBeam, beamBrush)
}
