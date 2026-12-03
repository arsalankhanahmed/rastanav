package com.example.ui.map

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.withSave
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.data.MapRepository
import com.example.model.DriverVehicleType
import com.example.model.LatLngPoint
import com.example.model.RouteTrack
import com.example.model.TrafficAgent
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan

private const val BASE_TILE_PX = 560f

private fun normX(lng: Double): Double = (lng + 180.0) / 360.0

private fun normY(lat: Double): Double {
    val clamped = lat.coerceIn(-85.0511, 85.0511)
    val rad = Math.toRadians(clamped)
    return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0
}

private fun invNormLat(ny: Double): Double {
    val n = PI * (1.0 - 2.0 * ny.coerceIn(0.0001, 0.9999))
    return Math.toDegrees(atan(sinh(n)))
}

private fun invNormLng(nx: Double): Double = (nx * 360.0 - 180.0).coerceIn(-180.0, 180.0)

@Composable
fun OsmStreetMapView(
    repository: MapRepository,
    center: LatLngPoint,
    zoom: Float,
    routeTrack: RouteTrack?,
    congestionBySegment: List<Float>,
    showCongestionOverlay: Boolean,
    trafficAgents: List<TrafficAgent>,
    fromPoint: LatLngPoint?,
    toPoint: LatLngPoint?,
    isDriving: Boolean,
    driverPoint: LatLngPoint?,
    driverBearingDeg: Float,
    driverVehicleType: DriverVehicleType,
    onCameraPanZoom: (newCenter: LatLngPoint, newZoom: Float) -> Unit,
    onMapTap: (LatLngPoint) -> Unit,
    onAgentTap: (TrafficAgent) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val loadedTiles = remember { mutableStateMapOf<String, Bitmap>() }
    val pendingTiles = remember { mutableSetOf<String>() }
    var viewportWidth by remember { mutableIntStateOf(1080) }
    var viewportHeight by remember { mutableIntStateOf(1920) }

    val tileZ = floor(zoom).toInt().coerceIn(3, 18)
    val tileCount = 1 shl tileZ
    val worldSize = BASE_TILE_PX * 2.0.pow(zoom.toDouble())
    val tileDrawPx = (worldSize / tileCount).toFloat()

    // Determine visible tile indices whenever camera changes
    val centerWorldX = normX(center.lng) * worldSize
    val centerWorldY = normY(center.lat) * worldSize
    val leftWorld = centerWorldX - viewportWidth / 2.0
    val topWorld = centerWorldY - viewportHeight / 2.0
    val minTileX = floor(leftWorld / tileDrawPx).toInt() - 1
    val maxTileX = floor((leftWorld + viewportWidth) / tileDrawPx).toInt() + 1
    val minTileY = (floor(topWorld / tileDrawPx).toInt() - 1).coerceIn(0, tileCount - 1)
    val maxTileY = (floor((topWorld + viewportHeight) / tileDrawPx).toInt() + 1).coerceIn(0, tileCount - 1)

    LaunchedEffect(tileZ, minTileX, maxTileX, minTileY, maxTileY) {
        for (ty in minTileY..maxTileY) {
            for (txRaw in minTileX..maxTileX) {
                val tx = ((txRaw % tileCount) + tileCount) % tileCount
                val key = "$tileZ/$tx/$ty"
                if (!loadedTiles.containsKey(key) && !pendingTiles.contains(key)) {
                    pendingTiles.add(key)
                    scope.launch {
                        val bmp = repository.fetchMapTile(tileZ, tx, ty)
                        if (bmp != null) {
                            loadedTiles[key] = bmp
                        }
                        pendingTiles.remove(key)
                    }
                }
            }
        }
    }

    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 26f
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFECEFF4))
            .onSizeChanged { size ->
                viewportWidth = size.width.coerceAtLeast(1)
                viewportHeight = size.height.coerceAtLeast(1)
            }
            .pointerInput(center, zoom, trafficAgents) {
                detectTapGestures { tapOffset ->
                    // Check if user tapped on a traffic agent first
                    val cWX = normX(center.lng) * worldSize
                    val cWY = normY(center.lat) * worldSize
                    val hitAgent = trafficAgents.firstOrNull { agent ->
                        val ax = (viewportWidth / 2f + (normX(agent.lng) * worldSize - cWX)).toFloat()
                        val ay = (viewportHeight / 2f + (normY(agent.lat) * worldSize - cWY)).toFloat()
                        val dx = tapOffset.x - ax
                        val dy = tapOffset.y - ay
                        dx * dx + dy * dy < 44f * 44f
                    }
                    if (hitAgent != null) {
                        onAgentTap(hitAgent)
                    } else {
                        val nx = (cWX + tapOffset.x - viewportWidth / 2.0) / worldSize
                        val ny = (cWY + tapOffset.y - viewportHeight / 2.0) / worldSize
                        onMapTap(LatLngPoint(invNormLat(ny), invNormLng(nx)))
                    }
                }
            }
            .pointerInput(center, zoom) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    val nextZoom = (zoom + (gestureZoom - 1f) * 2.2f).coerceIn(4f, 18.5f)
                    val nextWorldSize = BASE_TILE_PX * 2.0.pow(nextZoom.toDouble())
                    val curWX = normX(center.lng) * worldSize
                    val curWY = normY(center.lat) * worldSize
                    val scaleRatio = nextWorldSize / worldSize
                    val nextWX = curWX * scaleRatio - pan.x
                    val nextWY = curWY * scaleRatio - pan.y
                    val newLat = invNormLat(nextWY / nextWorldSize)
                    val newLng = invNormLng(nextWX / nextWorldSize)
                    onCameraPanZoom(LatLngPoint(newLat, newLng), nextZoom)
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val cWX = normX(center.lng) * worldSize
        val cWY = normY(center.lat) * worldSize

        fun toScreen(lat: Double, lng: Double): Offset {
            val sx = (w / 2f + (normX(lng) * worldSize - cWX)).toFloat()
            val sy = (h / 2f + (normY(lat) * worldSize - cWY)).toFloat()
            return Offset(sx, sy)
        }

        // 1. Subtle map grid fallback behind tiles
        val gridStep = 140f
        var gx = -(cWX % gridStep).toFloat()
        while (gx < w) {
            drawLine(Color(0xFFE2E8F0), Offset(gx, 0f), Offset(gx, h), strokeWidth = 1.5f)
            gx += gridStep
        }
        var gy = -(cWY % gridStep).toFloat()
        while (gy < h) {
            drawLine(Color(0xFFE2E8F0), Offset(0f, gy), Offset(w, gy), strokeWidth = 1.5f)
            gy += gridStep
        }

        // 2. Render OSM / CartoDB Voyager street tiles
        for (ty in minTileY..maxTileY) {
            for (txRaw in minTileX..maxTileX) {
                val tx = ((txRaw % tileCount) + tileCount) % tileCount
                val bmp = loadedTiles["$tileZ/$tx/$ty"]
                if (bmp != null) {
                    val left = (w / 2f + (txRaw * tileDrawPx - cWX)).roundToInt()
                    val top = (h / 2f + (ty * tileDrawPx - cWY)).roundToInt()
                    val drawSize = tileDrawPx.roundToInt() + 1
                    drawImage(
                        image = bmp.asImageBitmap(),
                        dstOffset = IntOffset(left, top),
                        dstSize = IntSize(drawSize, drawSize)
                    )
                }
            }
        }

        // 3. Draw Original Route Track
        if (routeTrack != null && routeTrack.points.size >= 2) {
            val routePath = Path()
            val first = toScreen(routeTrack.points.first().lat, routeTrack.points.first().lng)
            routePath.moveTo(first.x, first.y)
            for (i in 1 until routeTrack.points.size) {
                val p = toScreen(routeTrack.points[i].lat, routeTrack.points[i].lng)
                routePath.lineTo(p.x, p.y)
            }

            // Outer dark road border
            drawPath(
                path = routePath,
                color = Color(0xFF0F172A),
                style = Stroke(width = 20f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Inner vibrant route track
            drawPath(
                path = routePath,
                color = Color(0xFF0284C7),
                style = Stroke(width = 13f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Traffic congestion segment highlights along the track
            if (showCongestionOverlay && congestionBySegment.size == routeTrack.points.size - 1) {
                for (i in 0 until routeTrack.points.lastIndex) {
                    val cScore = congestionBySegment[i]
                    if (cScore > 0.12f) {
                        val segColor = when {
                            cScore >= 0.65f -> Color(0xFFEF4444)
                            cScore >= 0.35f -> Color(0xFFF59E0B)
                            else -> Color(0xFF10B981)
                        }
                        val a = toScreen(routeTrack.points[i].lat, routeTrack.points[i].lng)
                        val b = toScreen(routeTrack.points[i + 1].lat, routeTrack.points[i + 1].lng)
                        drawLine(
                            color = segColor,
                            start = a,
                            end = b,
                            strokeWidth = 9f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        // 4. Draw Origin ("A") & Destination ("B") pins
        fromPoint?.let { fp ->
            val pos = toScreen(fp.lat, fp.lng)
            drawCircle(Color(0x4010B981), radius = 28f, center = pos)
            drawCircle(Color.White, radius = 18f, center = pos)
            drawCircle(Color(0xFF10B981), radius = 14f, center = pos)
            drawIntoCanvas { canvas ->
                canvas.nativeCanvas.drawText("A", pos.x, pos.y + 9f, labelPaint)
            }
        }

        toPoint?.let { tp ->
            val pos = toScreen(tp.lat, tp.lng)
            drawCircle(Color(0x40EF4444), radius = 30f, center = pos)
            drawCircle(Color.White, radius = 19f, center = pos)
            drawCircle(Color(0xFFEF4444), radius = 15f, center = pos)
            drawIntoCanvas { canvas ->
                canvas.nativeCanvas.drawText("B", pos.x, pos.y + 9f, labelPaint)
            }
        }

        // 5. Draw Mixed Traffic Entities (Cars, Trucks, Bikes, Chingchi, Donkey Carts, Cargo Bikes, Mini Buses, Buses, Pedestrians)
        val agentScale = ((zoom - 10f) / 6f).coerceIn(0.65f, 1.35f)
        drawIntoCanvas { composeCanvas ->
            val nc = composeCanvas.nativeCanvas
            for (agent in trafficAgents) {
                val pos = toScreen(agent.lat, agent.lng)
                if (pos.x < -80f || pos.x > w + 80f || pos.y < -80f || pos.y > h + 80f) continue
                nc.save()
                nc.translate(pos.x, pos.y)
                nc.rotate(agent.bearingDeg)
                TrafficGraphics.drawEntityOnNativeCanvas(
                    canvas = nc,
                    type = agent.type,
                    colorVariant = agent.colorVariant,
                    animPhase = agent.animPhase,
                    scale = agentScale
                )
                nc.restore()
            }
        }

        // 6. Draw Active Driver Vehicle Puck
        if (isDriving && driverPoint != null) {
            val dPos = toScreen(driverPoint.lat, driverPoint.lng)
            drawIntoCanvas { composeCanvas ->
                val nc = composeCanvas.nativeCanvas
                nc.save()
                nc.translate(dPos.x, dPos.y)
                nc.rotate(driverBearingDeg)
                TrafficGraphics.drawDriverPuckOnNativeCanvas(
                    canvas = nc,
                    vehicleType = driverVehicleType,
                    scale = 1.2f
                )
                nc.restore()
            }
        }
    }
}
