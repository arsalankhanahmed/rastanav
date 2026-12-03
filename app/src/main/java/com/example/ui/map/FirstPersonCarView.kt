package com.example.ui.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.model.AdasAlertLevel
import com.example.model.BlindSpotStatus
import com.example.model.DriveSide
import com.example.model.DriverVehicleType
import com.example.model.DrivingTimeOfDay
import com.example.model.JunctionFeature
import com.example.model.LatLngPoint
import com.example.model.RoadBuilding
import com.example.model.RouteTrack
import com.example.model.TrafficAgent
import com.example.model.TrafficEntityType
import com.example.model.TrafficSignalColor
import com.example.model.TurnSignalMode
import com.example.simulation.TrafficSimulator
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private data class ProjectedSample(
    val dz: Double,
    val rightM: Double,
    val forwardM: Double
)

private sealed interface WorldDrawable {
    val forwardM: Double
    data class AgentItem(val agent: TrafficAgent, override val forwardM: Double, val rightM: Double) : WorldDrawable
    data class BuildingItem(val building: RoadBuilding, override val forwardM: Double, val rightM: Double) : WorldDrawable
}

@Composable
fun FirstPersonCarView(
    routeTrack: RouteTrack?,
    driverDistanceMeters: Double,
    driverLaneOffsetMeters: Double,
    driverSpeedKmh: Float,
    steeringInput: Float,
    isBrakePressed: Boolean,
    driverVehicleType: DriverVehicleType,
    driveSide: DriveSide,
    turnSignal: TurnSignalMode,
    blinkPhaseOn: Boolean,
    blindSpotStatus: BlindSpotStatus,
    adasEnabled: Boolean,
    adasAlertLevel: AdasAlertLevel,
    autopilotEnabled: Boolean,
    timeOfDay: DrivingTimeOfDay,
    headlightsOn: Boolean,
    roadBuildings: List<RoadBuilding>,
    junctions: List<JunctionFeature>,
    simClockSeconds: Double,
    trafficAgents: List<TrafficAgent>,
    isAccidented: Boolean = false,
    impactFlashAlpha: Float = 0f,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val horizonY = h * 0.37f
        val focal = h * 0.88f
        val eyeHeight = 1.48f
        val seatEyeOffsetM = when {
            driverVehicleType == DriverVehicleType.BIKE -> 0.0
            driveSide == DriveSide.RIGHT_HAND_DRIVE -> 0.38
            else -> -0.38
        }
        val effectiveEyeOffsetM = driverLaneOffsetMeters + seatEyeOffsetM

        val basePose = if (routeTrack != null) {
            TrafficSimulator.interpolateSmoothPose(
                track = routeTrack,
                distanceMeters = driverDistanceMeters,
                lookBackMeters = 7.0,
                lookAheadMeters = 14.0
            )
        } else {
            TrafficSimulator.InterpolatedPose(LatLngPoint(24.86, 67.03), 0f, 0)
        }

        val headingRad = Math.toRadians(basePose.bearingDeg.toDouble())
        val cosLat = cos(Math.toRadians(basePose.point.lat)).coerceAtLeast(0.2)

        fun toDriverFrame(pt: LatLngPoint): Pair<Double, Double> {
            val northM = (pt.lat - basePose.point.lat) * 111320.0
            val eastM = (pt.lng - basePose.point.lng) * 111320.0 * cosLat
            val forwardM = northM * cos(headingRad) + eastM * sin(headingRad)
            val rightM = -northM * sin(headingRad) + eastM * cos(headingRad)
            return rightM to forwardM
        }

        fun projectX(lateralM: Double, depthM: Double): Float {
            val d = depthM.coerceAtLeast(2.2).toFloat()
            return w * 0.5f + (lateralM.toFloat() * focal * 0.92f) / d
        }

        fun projectY(depthM: Double, heightOffsetM: Float = 0f): Float {
            val d = depthM.coerceAtLeast(2.2).toFloat()
            return horizonY + ((eyeHeight - heightOffsetM) * focal) / d
        }

        // Subtle cabin roll/lean while steering + brief impact shake on crash
        val crashShakeDeg = if (impactFlashAlpha > 0.05f) {
            sin(simClockSeconds.toFloat() * 48f) * 3.8f * impactFlashAlpha
        } else 0f
        val leanDeg = -steeringInput * 1.6f * (abs(driverSpeedKmh) / 60f).coerceIn(0.2f, 1f) + crashShakeDeg

        rotate(degrees = leanDeg, pivot = Offset(w * 0.5f, horizonY)) {
            // 1. Sky & Horizon Gradient (Day / Evening / Night)
            val skyColors = when (timeOfDay) {
                DrivingTimeOfDay.DAY -> listOf(Color(0xFF0284C7), Color(0xFF7DD3FC), Color(0xFFE0F2FE))
                DrivingTimeOfDay.EVENING -> listOf(Color(0xFF1E1B4B), Color(0xFFC2410C), Color(0xFFFDBA74))
                DrivingTimeOfDay.NIGHT -> listOf(Color(0xFF020617), Color(0xFF0F172A), Color(0xFF1E293B))
            }
            drawRect(
                brush = Brush.verticalGradient(
                    colors = skyColors,
                    startY = 0f,
                    endY = horizonY + 12f
                ),
                topLeft = Offset(-40f, -40f),
                size = Size(w + 80f, horizonY + 60f)
            )

            // Ground / Roadside Terrain below horizon
            val groundColors = when (timeOfDay) {
                DrivingTimeOfDay.DAY -> listOf(Color(0xFFCBD5E1), Color(0xFF94A3B8), Color(0xFF64748B))
                DrivingTimeOfDay.EVENING -> listOf(Color(0xFF64748B), Color(0xFF475569), Color(0xFF334155))
                DrivingTimeOfDay.NIGHT -> listOf(Color(0xFF1E293B), Color(0xFF0F172A), Color(0xFF020617))
            }
            drawRect(
                brush = Brush.verticalGradient(
                    colors = groundColors,
                    startY = horizonY,
                    endY = h
                ),
                topLeft = Offset(-40f, horizonY),
                size = Size(w + 80f, h - horizonY + 60f)
            )

            // Seamless Distant City Skyline silhouettes wrapping smoothly across 0/360 degrees
            val wrappedBearing = ((basePose.bearingDeg % 360f) + 360f) % 360f
            val buildingHeights = listOf(42f, 68f, 34f, 82f, 54f, 46f, 94f, 60f, 38f, 74f, 50f, 64f)
            val skySlotW = w * 0.08f
            val skyPeriod = buildingHeights.size * skySlotW
            val skyShift = -(wrappedBearing / 360f) * skyPeriod
            for (rep in -1..2) {
                buildingHeights.forEachIndexed { idx, bh ->
                    val bx = skyShift + rep * skyPeriod + idx * skySlotW
                    if (bx > -120f && bx < w + 120f) {
                        val bColor = when (timeOfDay) {
                            DrivingTimeOfDay.NIGHT -> Color(0xFF0F172A).copy(alpha = 0.85f)
                            DrivingTimeOfDay.EVENING -> Color(0xFF334155).copy(alpha = 0.65f)
                            DrivingTimeOfDay.DAY -> if (idx % 2 == 0) Color(0xFF64748B).copy(alpha = 0.55f) else Color(0xFF475569).copy(alpha = 0.45f)
                        }
                        drawRect(
                            color = bColor,
                            topLeft = Offset(bx, horizonY - bh),
                            size = Size(skySlotW * 0.85f, bh + 4f)
                        )
                    }
                }
            }

            // 2. Sample real route track ahead in 3D perspective (monotonic depth prevents turn dropouts or quad twists!)
            val sampleDistances = listOf(2.0, 4.0, 7.0, 11.0, 16.0, 23.0, 32.0, 44.0, 60.0, 80.0, 106.0, 138.0, 178.0, 225.0)
            val roadSamples = mutableListOf<ProjectedSample>()
            var lastForward = 1.4
            for (dz in sampleDistances) {
                val pose = if (routeTrack != null) {
                    TrafficSimulator.interpolateAlongTrack(routeTrack, driverDistanceMeters + dz)
                } else {
                    TrafficSimulator.InterpolatedPose(basePose.point, 0f, 0)
                }
                val (rM, fM) = if (routeTrack != null) toDriverFrame(pose.point) else (0.0 to dz)
                val safeForward = maxOf(fM, lastForward + 0.55)
                roadSamples.add(ProjectedSample(dz, rM, safeForward))
                lastForward = safeForward
            }

            // Draw road ribbons back-to-front per slice
            val roadHalfWidth = 10.5
            val sidewalkOuter = 15.5
            for (i in roadSamples.lastIndex downTo 1) {
                val far = roadSamples[i]
                val near = roadSamples[i - 1]

                val yFar = projectY(far.forwardM)
                val yNear = projectY(near.forwardM)

                // Widen lateral width smoothly on tight 90-degree bends so the road never pinches thin
                val segDf = (far.forwardM - near.forwardM).coerceAtLeast(0.5)
                val segDr = abs(far.rightM - near.rightM)
                val bendRatio = (segDr / (segDr + segDf)).coerceIn(0.0, 0.85)
                val effRoadHalf = roadHalfWidth + bendRatio * 5.0
                val effSidewalk = sidewalkOuter + bendRatio * 5.0

                // Left & Right Footpaths (where pedestrians walk!)
                drawQuad(
                    Offset(projectX(far.rightM - effSidewalk - effectiveEyeOffsetM, far.forwardM), yFar),
                    Offset(projectX(far.rightM - effRoadHalf - effectiveEyeOffsetM, far.forwardM), yFar),
                    Offset(projectX(near.rightM - effRoadHalf - effectiveEyeOffsetM, near.forwardM), yNear),
                    Offset(projectX(near.rightM - effSidewalk - effectiveEyeOffsetM, near.forwardM), yNear),
                    if (i % 2 == 0) Color(0xFF94A3B8) else Color(0xFFA8B3C2)
                )
                drawQuad(
                    Offset(projectX(far.rightM + effRoadHalf - effectiveEyeOffsetM, far.forwardM), yFar),
                    Offset(projectX(far.rightM + effSidewalk - effectiveEyeOffsetM, far.forwardM), yFar),
                    Offset(projectX(near.rightM + effSidewalk - effectiveEyeOffsetM, near.forwardM), yNear),
                    Offset(projectX(near.rightM + effRoadHalf - effectiveEyeOffsetM, near.forwardM), yNear),
                    if (i % 2 == 0) Color(0xFF94A3B8) else Color(0xFFA8B3C2)
                )

                // Main Asphalt Road Surface
                drawQuad(
                    Offset(projectX(far.rightM - effRoadHalf - effectiveEyeOffsetM, far.forwardM), yFar),
                    Offset(projectX(far.rightM + effRoadHalf - effectiveEyeOffsetM, far.forwardM), yFar),
                    Offset(projectX(near.rightM + effRoadHalf - effectiveEyeOffsetM, near.forwardM), yNear),
                    Offset(projectX(near.rightM - effRoadHalf - effectiveEyeOffsetM, near.forwardM), yNear),
                    if (i % 2 == 0) Color(0xFF334155) else Color(0xFF2B3748)
                )

                // Glowing AR Navigation Route Track Strip in our driving lane (-3.2m)
                drawQuad(
                    Offset(projectX(far.rightM - 4.1 - effectiveEyeOffsetM, far.forwardM), yFar),
                    Offset(projectX(far.rightM - 2.3 - effectiveEyeOffsetM, far.forwardM), yFar),
                    Offset(projectX(near.rightM - 2.3 - effectiveEyeOffsetM, near.forwardM), yNear),
                    Offset(projectX(near.rightM - 4.1 - effectiveEyeOffsetM, near.forwardM), yNear),
                    Color(0xFF00A896).copy(alpha = 0.28f)
                )

                // Yellow center median line
                drawLine(
                    color = Color(0xFFFACC15),
                    start = Offset(projectX(far.rightM - effectiveEyeOffsetM, far.forwardM), yFar),
                    end = Offset(projectX(near.rightM - effectiveEyeOffsetM, near.forwardM), yNear),
                    strokeWidth = (18f / far.forwardM.toFloat()).coerceIn(1.5f, 8f)
                )

                // Dashed lane dividers at -5.3m and +5.3m
                val phase = ((driverDistanceMeters + near.dz) % 18.0) < 9.5
                if (phase) {
                    val dashW = (16f / far.forwardM.toFloat()).coerceIn(1.2f, 6f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.78f),
                        start = Offset(projectX(far.rightM - 5.3 - effectiveEyeOffsetM, far.forwardM), yFar),
                        end = Offset(projectX(near.rightM - 5.3 - effectiveEyeOffsetM, near.forwardM), yNear),
                        strokeWidth = dashW
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.78f),
                        start = Offset(projectX(far.rightM + 5.3 - effectiveEyeOffsetM, far.forwardM), yFar),
                        end = Offset(projectX(near.rightM + 5.3 - effectiveEyeOffsetM, near.forwardM), yNear),
                        strokeWidth = dashW
                    )
                }

                // Roadside Trees & Streetlamp Poles projected in true curved driver-frame coordinates
                val poleStep = 36.0
                val worldStart = ((driverDistanceMeters + near.dz) / poleStep).toInt()
                val worldEnd = ((driverDistanceMeters + far.dz) / poleStep).toInt()
                if (worldEnd > worldStart) {
                    val poleDist = worldEnd * poleStep - driverDistanceMeters
                    if (poleDist in 2.5..210.0) {
                        val t = ((poleDist - near.dz) / (far.dz - near.dz).coerceAtLeast(1.0)).coerceIn(0.0, 1.0)
                        val rInterp = near.rightM + (far.rightM - near.rightM) * t
                        val fInterp = (near.forwardM + (far.forwardM - near.forwardM) * t).coerceAtLeast(2.4)
                        val baseY = projectY(fInterp)
                        val scale = ((focal * 0.048f) / fInterp.toFloat()).coerceIn(0.08f, 2.2f)

                        // Left tree / pole
                        val lx = projectX(rInterp - 15.8 - effectiveEyeOffsetM, fInterp)
                        if (lx in -120f..(w + 120f)) {
                            drawRoadsideTree(Offset(lx, baseY), scale)
                        }

                        // Right streetlamp
                        val rx = projectX(rInterp + 15.8 - effectiveEyeOffsetM, fInterp)
                        if (rx in -120f..(w + 120f)) {
                            drawStreetLamp(Offset(rx, baseY), scale)
                        }
                    }
                }
            }

            // 2B. Intersecting Cross-Roads, Zebra Crossings, Roundabouts, Signboards & Traffic Lights at upcoming Turns
            val visibleJunctions = junctions.mapNotNull { j ->
                val dz = j.distanceMeters - driverDistanceMeters
                if (dz in -4.0..210.0) j to dz else null
            }.sortedByDescending { it.second }

            for ((j, dz) in visibleJunctions) {
                val (jCurveRight, jCurveFwd) = if (routeTrack != null) {
                    val p = TrafficSimulator.interpolateAlongTrack(routeTrack, j.distanceMeters)
                    toDriverFrame(p.point)
                } else (0.0 to dz)
                val jDepth = maxOf(jCurveFwd, dz, 2.5)
                val jCenterX = projectX(jCurveRight - effectiveEyeOffsetM, jDepth)
                val yBase = projectY(jDepth)
                val yFar = projectY(jDepth + 14.0)
                val jScale = ((focal * 0.056f) / jDepth.toFloat()).coerceIn(0.10f, 1.85f)
                val jAlpha = ((dz + 4.0) / 7.5).coerceIn(0.0, 1.0).toFloat()

                val cycleSec = ((simClockSeconds + j.signalOffsetSec) % 27.0).toInt()
                val sigColor = when {
                    cycleSec < 14 -> TrafficSignalColor.GREEN
                    cycleSec < 17 -> TrafficSignalColor.AMBER
                    else -> TrafficSignalColor.RED
                }
                drawJunctionCrossRoad(
                    centerX = jCenterX,
                    yBase = yBase,
                    yFarEdge = yFar,
                    scale = jScale,
                    maneuverType = j.maneuverType,
                    hasTrafficLight = j.hasTrafficLight,
                    signalColor = sigColor,
                    roadName = j.roadName,
                    timeOfDay = timeOfDay,
                    w = w,
                    horizonY = horizonY,
                    alpha = jAlpha
                )
            }

            // 3. Project & Unified Depth-Sort: Corner/Roadside 3D Buildings + All 9 Mixed Traffic Entities
            val totalLen = routeTrack?.totalDistanceMeters ?: 1000.0
            val worldObjects = mutableListOf<WorldDrawable>()

            for (b in roadBuildings) {
                val dz = b.distanceAlongRoute - driverDistanceMeters
                if (dz in 1.5..235.0) {
                    val (curveOffset, curveFwd) = if (routeTrack != null) {
                        val p = TrafficSimulator.interpolateAlongTrack(routeTrack, b.distanceAlongRoute)
                        toDriverFrame(p.point)
                    } else (0.0 to dz)
                    val effFwd = maxOf(curveFwd, 2.2)
                    if (curveFwd >= -2.5) {
                        worldObjects.add(
                            WorldDrawable.BuildingItem(
                                building = b,
                                forwardM = effFwd,
                                rightM = curveOffset + b.lateralOffsetMeters - effectiveEyeOffsetM
                            )
                        )
                    }
                }
            }

            trafficAgents.forEach { agent ->
                var dz = agent.distanceAlongRoute - driverDistanceMeters
                if (dz < -totalLen * 0.5) dz += totalLen
                if (dz > totalLen * 0.5) dz -= totalLen
                if (dz in 1.2..230.0) {
                    val (curveOffset, curveFwd) = if (routeTrack != null) {
                        val p = TrafficSimulator.interpolateAlongTrack(routeTrack, driverDistanceMeters + dz)
                        toDriverFrame(p.point)
                    } else (0.0 to dz)
                    if (curveFwd >= 1.2) {
                        worldObjects.add(
                            WorldDrawable.AgentItem(
                                agent = agent,
                                forwardM = maxOf(curveFwd, 2.2),
                                rightM = curveOffset + agent.laneOffsetMeters - effectiveEyeOffsetM
                            )
                        )
                    }
                }
            }

            worldObjects.sortedByDescending { it.forwardM }.forEach { obj ->
                when (obj) {
                    is WorldDrawable.BuildingItem -> {
                        val sx = projectX(obj.rightM, obj.forwardM)
                        if (sx in -260f..(w + 260f)) {
                            val sy = projectY(obj.forwardM)
                            val perspScale = ((focal * 0.056f) / obj.forwardM.toFloat()).coerceIn(0.08f, 2.6f)
                            val fadeAlpha = ((obj.forwardM - 2.0) / 3.0).coerceIn(0.0, 1.0).toFloat()
                            draw3DBuilding(
                                building = obj.building,
                                bottomCenter = Offset(sx, sy),
                                scale = perspScale,
                                timeOfDay = timeOfDay,
                                alpha = fadeAlpha
                            )
                        }
                    }
                    is WorldDrawable.AgentItem -> {
                        val sx = projectX(obj.rightM, obj.forwardM)
                        if (sx in -180f..(w + 180f)) {
                            val sy = projectY(obj.forwardM)
                            val perspScale = ((focal * 0.058f) / obj.forwardM.toFloat()).coerceIn(0.08f, 3.2f)
                            draw3DRoadEntity(
                                agent = obj.agent,
                                bottomCenter = Offset(sx, sy),
                                scale = perspScale
                            )

                            // ADAS / Autopilot AR Forward Vehicle Radar Box
                            if ((adasEnabled || autopilotEnabled) &&
                                obj.agent.direction == 1 &&
                                obj.agent.type != TrafficEntityType.PEDESTRIAN &&
                                abs(obj.agent.laneOffsetMeters - driverLaneOffsetMeters) < 2.3 &&
                                obj.forwardM < 45.0
                            ) {
                                val boxColor = when {
                                    obj.forwardM < 18.0 -> Color(0xFFEF4444)
                                    obj.forwardM < 30.0 -> Color(0xFFF59E0B)
                                    else -> Color(0xFF38BDF8)
                                }
                                val bw = 54f * perspScale
                                val bh = 44f * perspScale
                                drawRoundRect(
                                    color = boxColor.copy(alpha = 0.85f),
                                    topLeft = Offset(sx - bw / 2f, sy - bh),
                                    size = Size(bw, bh),
                                    cornerRadius = CornerRadius(6f),
                                    style = Stroke(width = 2.5f)
                                )
                            }
                        }
                    }
                }
            }

            // Headlight Illumination Cones (Night / Evening / Manual Headlights)
            if (headlightsOn || timeOfDay == DrivingTimeOfDay.NIGHT) {
                drawHeadlightBeams(w = w, h = h, horizonY = horizonY)
            }

            // ADAS / Autopilot AR Lane-Keep Guide Rails on windshield
            if ((adasEnabled || autopilotEnabled) && roadSamples.size >= 4) {
                val railColor = when {
                    isAccidented -> Color(0xFFEF4444).copy(alpha = 0.9f)
                    autopilotEnabled -> Color(0xFF38BDF8).copy(alpha = 0.65f)
                    adasAlertLevel == AdasAlertLevel.CRITICAL_AEB -> Color(0xFFEF4444).copy(alpha = 0.8f)
                    adasAlertLevel == AdasAlertLevel.CAUTION -> Color(0xFFF59E0B).copy(alpha = 0.75f)
                    else -> Color(0xFF00A896).copy(alpha = 0.45f)
                }
                val nearS = roadSamples.first()
                val farS = roadSamples[minOf(5, roadSamples.lastIndex)]
                val laneLeftM = driverLaneOffsetMeters - 1.35
                val laneRightM = driverLaneOffsetMeters + 1.35
                drawLine(
                    color = railColor,
                    start = Offset(projectX(nearS.rightM + laneLeftM - effectiveEyeOffsetM, nearS.forwardM), projectY(nearS.forwardM)),
                    end = Offset(projectX(farS.rightM + laneLeftM - effectiveEyeOffsetM, farS.forwardM), projectY(farS.forwardM)),
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = railColor,
                    start = Offset(projectX(nearS.rightM + laneRightM - effectiveEyeOffsetM, nearS.forwardM), projectY(nearS.forwardM)),
                    end = Offset(projectX(farS.rightM + laneRightM - effectiveEyeOffsetM, farS.forwardM), projectY(farS.forwardM)),
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Windshield Crash Crack & Red Impact Flash when Accidented
        if (isAccidented) {
            val cx = w * 0.52f
            val cy = h * 0.34f
            val crackRays = listOf(
                Offset(-0.26f, -0.22f),
                Offset(0.28f, -0.18f),
                Offset(-0.34f, 0.14f),
                Offset(0.32f, 0.18f),
                Offset(0.06f, 0.28f),
                Offset(-0.14f, 0.26f),
                Offset(-0.04f, -0.28f)
            )
            crackRays.forEach { ray ->
                val mid = Offset(cx + w * ray.x * 0.48f, cy + h * ray.y * 0.44f)
                val end = Offset(cx + w * ray.x, cy + h * ray.y)
                drawLine(
                    color = Color.White.copy(alpha = 0.78f),
                    start = Offset(cx, cy),
                    end = mid,
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.52f),
                    start = mid,
                    end = end,
                    strokeWidth = 1.8f,
                    cap = StrokeCap.Round
                )
            }
            drawCircle(
                color = Color.White.copy(alpha = 0.45f),
                radius = 44f,
                center = Offset(cx, cy),
                style = Stroke(width = 2f)
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0xFFEF4444).copy(alpha = 0.32f)),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = w * 0.65f
                ),
                topLeft = Offset.Zero,
                size = Size(w, h)
            )
        }
        if (impactFlashAlpha > 0.01f) {
            drawRect(
                color = Color(0xFFEF4444).copy(alpha = (impactFlashAlpha * 0.52f).coerceIn(0f, 0.52f)),
                topLeft = Offset.Zero,
                size = Size(w, h)
            )
        }

        // 4. Inside-The-Car Cabin Interior Frame (A-Pillars, Live Rear-View Mirror, Side Mirror Indicators & BSM, Hood, Dashboard)
        drawCarInteriorCabin(
            w = w,
            h = h,
            vehicleType = driverVehicleType,
            driveSide = driveSide,
            steeringInput = steeringInput,
            isBrakePressed = isBrakePressed,
            turnSignal = turnSignal,
            blinkPhaseOn = blinkPhaseOn,
            blindSpotStatus = blindSpotStatus,
            adasEnabled = adasEnabled,
            driverDistanceMeters = driverDistanceMeters,
            driverLaneOffsetMeters = driverLaneOffsetMeters,
            totalTrackMeters = routeTrack?.totalDistanceMeters ?: 1000.0,
            trafficAgents = trafficAgents
        )
    }
}

private fun DrawScope.drawQuad(
    topLeft: Offset,
    topRight: Offset,
    bottomRight: Offset,
    bottomLeft: Offset,
    color: Color
) {
    val path = Path().apply {
        moveTo(topLeft.x, topLeft.y)
        lineTo(topRight.x, topRight.y)
        lineTo(bottomRight.x, bottomRight.y)
        lineTo(bottomLeft.x, bottomLeft.y)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawRoadsideTree(base: Offset, scale: Float) {
    val trunkH = 38f * scale
    val trunkW = 8f * scale
    drawRect(
        color = Color(0xFF78350F),
        topLeft = Offset(base.x - trunkW / 2f, base.y - trunkH),
        size = Size(trunkW, trunkH)
    )
    drawCircle(
        color = Color(0xFF15803D),
        radius = 24f * scale,
        center = Offset(base.x, base.y - trunkH - 12f * scale)
    )
    drawCircle(
        color = Color(0xFF22C55E).copy(alpha = 0.7f),
        radius = 16f * scale,
        center = Offset(base.x - 6f * scale, base.y - trunkH - 18f * scale)
    )
}

private fun DrawScope.drawStreetLamp(base: Offset, scale: Float) {
    val poleH = 68f * scale
    drawLine(
        color = Color(0xFF475569),
        start = base,
        end = Offset(base.x, base.y - poleH),
        strokeWidth = (4f * scale).coerceAtLeast(1.2f)
    )
    drawLine(
        color = Color(0xFF475569),
        start = Offset(base.x, base.y - poleH),
        end = Offset(base.x - 18f * scale, base.y - poleH + 4f * scale),
        strokeWidth = (3f * scale).coerceAtLeast(1f)
    )
    drawCircle(
        color = Color(0xFFFEF08A),
        radius = (4.5f * scale).coerceAtLeast(1.5f),
        center = Offset(base.x - 18f * scale, base.y - poleH + 6f * scale)
    )
}

internal fun DrawScope.draw3DRoadEntity(
    agent: TrafficAgent,
    bottomCenter: Offset,
    scale: Float
) {
    val x = bottomCenter.x
    val y = bottomCenter.y
    val oncoming = agent.direction < 0

    // Ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.35f),
        topLeft = Offset(x - 24f * scale, y - 5f * scale),
        size = Size(48f * scale, 10f * scale)
    )

    when (agent.type) {
        TrafficEntityType.CAR -> {
            val bodyColors = listOf(Color(0xFFE2E8F0), Color(0xFF0284C7), Color(0xFFDC2626), Color(0xFF475569))
            val bodyColor = bodyColors[agent.colorVariant % bodyColors.size]
            val bw = 42f * scale
            val bh = 20f * scale
            // Tires
            drawRect(Color(0xFF0F172A), Offset(x - bw * 0.45f, y - 6f * scale), Size(8f * scale, 7f * scale))
            drawRect(Color(0xFF0F172A), Offset(x + bw * 0.45f - 8f * scale, y - 6f * scale), Size(8f * scale, 7f * scale))
            // Lower body
            drawRoundRect(bodyColor, Offset(x - bw / 2f, y - bh - 3f * scale), Size(bw, bh), CornerRadius(5f * scale))
            // Cabin / Roof
            drawRoundRect(bodyColor.copy(alpha = 0.9f), Offset(x - bw * 0.36f, y - bh * 1.65f), Size(bw * 0.72f, bh * 0.75f), CornerRadius(5f * scale))
            // Rear/Front glass
            drawRoundRect(Color(0xFF1E293B), Offset(x - bw * 0.31f, y - bh * 1.52f), Size(bw * 0.62f, bh * 0.52f), CornerRadius(3f * scale))
            // Lights (red taillights if same direction, warm headlights if oncoming)
            val lightColor = if (oncoming) Color(0xFFFEF08A) else Color(0xFFEF4444)
            drawRect(lightColor, Offset(x - bw * 0.44f, y - bh * 0.75f), Size(8f * scale, 4.5f * scale))
            drawRect(lightColor, Offset(x + bw * 0.44f - 8f * scale, y - bh * 0.75f), Size(8f * scale, 4.5f * scale))
        }

        TrafficEntityType.TRUCK -> {
            val bw = 54f * scale
            val bh = 58f * scale
            // Dual rear wheels
            drawRect(Color(0xFF0F172A), Offset(x - bw * 0.46f, y - 10f * scale), Size(11f * scale, 10f * scale))
            drawRect(Color(0xFF0F172A), Offset(x + bw * 0.46f - 11f * scale, y - 10f * scale), Size(11f * scale, 10f * scale))
            // Tall cargo box with colorful Pakistani truck-art stripes
            drawRoundRect(Color(0xFFEA580C), Offset(x - bw / 2f, y - bh - 6f * scale), Size(bw, bh), CornerRadius(4f * scale))
            drawRect(Color(0xFFFACC15), Offset(x - bw / 2f + 3f * scale, y - bh * 0.85f), Size(bw - 6f * scale, 8f * scale))
            drawRect(Color(0xFF10B981), Offset(x - bw / 2f + 3f * scale, y - bh * 0.45f), Size(bw - 6f * scale, 8f * scale))
            // Decorative crown arch on top
            drawRoundRect(Color(0xFFFACC15), Offset(x - bw * 0.42f, y - bh - 12f * scale), Size(bw * 0.84f, 8f * scale), CornerRadius(3f * scale))
            val lightColor = if (oncoming) Color(0xFFFEF08A) else Color(0xFFEF4444)
            drawCircle(lightColor, 4f * scale, Offset(x - bw * 0.36f, y - 12f * scale))
            drawCircle(lightColor, 4f * scale, Offset(x + bw * 0.36f, y - 12f * scale))
        }

        TrafficEntityType.BIKE -> {
            // Rear/front wheel
            drawRoundRect(Color(0xFF0F172A), Offset(x - 3f * scale, y - 15f * scale), Size(6f * scale, 15f * scale), CornerRadius(2f * scale))
            // Rider torso & helmet
            drawRoundRect(Color(0xFF7C3AED), Offset(x - 8f * scale, y - 34f * scale), Size(16f * scale, 18f * scale), CornerRadius(4f * scale))
            drawCircle(Color(0xFFF8FAFC), 7f * scale, Offset(x, y - 40f * scale))
            drawCircle(if (oncoming) Color(0xFFFEF08A) else Color(0xFFEF4444), 3f * scale, Offset(x, y - 16f * scale))
        }

        TrafficEntityType.CHINGCHI -> {
            val bw = 38f * scale
            val bh = 36f * scale
            // Left & right rear wheels
            drawRect(Color(0xFF0F172A), Offset(x - bw * 0.46f, y - 9f * scale), Size(7f * scale, 9f * scale))
            drawRect(Color(0xFF0F172A), Offset(x + bw * 0.46f - 7f * scale, y - 9f * scale), Size(7f * scale, 9f * scale))
            // Iconic teal & yellow canopy
            drawRoundRect(Color(0xFF0D9488), Offset(x - bw / 2f, y - bh - 5f * scale), Size(bw, bh), CornerRadius(6f * scale))
            drawRoundRect(Color(0xFFFACC15), Offset(x - bw * 0.42f, y - bh - 2f * scale), Size(bw * 0.84f, 10f * scale), CornerRadius(3f * scale))
            // Open rear passenger silhouette
            drawRect(Color(0xFF1E293B), Offset(x - bw * 0.35f, y - bh * 0.68f), Size(bw * 0.7f, bh * 0.42f))
            drawCircle(Color(0xFFE2E8F0), 4.5f * scale, Offset(x - 6f * scale, y - bh * 0.55f))
            drawCircle(Color(0xFFCBD5E1), 4.5f * scale, Offset(x + 6f * scale, y - bh * 0.55f))
        }

        TrafficEntityType.DONKEY_CART -> {
            val sway = sin(agent.animPhase) * 2.2f * scale
            val cw = 40f * scale
            // Wooden spoked wheels
            drawCircle(Color(0xFF451A03), 11f * scale, Offset(x - cw * 0.48f, y - 11f * scale), style = Stroke(width = 3.5f * scale))
            drawCircle(Color(0xFF451A03), 11f * scale, Offset(x + cw * 0.48f, y - 11f * scale), style = Stroke(width = 3.5f * scale))
            // Donkey silhouette slightly ahead of cart
            drawRoundRect(Color(0xFF64748B), Offset(x - 7f * scale + sway, y - 34f * scale), Size(14f * scale, 18f * scale), CornerRadius(4f * scale))
            // Donkey ears!
            drawLine(Color(0xFF475569), Offset(x - 3f * scale + sway, y - 34f * scale), Offset(x - 7f * scale + sway, y - 43f * scale), strokeWidth = 2.5f * scale)
            drawLine(Color(0xFF475569), Offset(x + 3f * scale + sway, y - 34f * scale), Offset(x + 7f * scale + sway, y - 43f * scale), strokeWidth = 2.5f * scale)
            // Wooden cart bed + cargo sacks
            drawRoundRect(Color(0xFF92400E), Offset(x - cw * 0.42f, y - 22f * scale), Size(cw * 0.84f, 12f * scale), CornerRadius(2f * scale))
            drawOval(Color(0xFFD97706), Offset(x - cw * 0.34f, y - 28f * scale), Size(cw * 0.68f, 10f * scale))
        }

        TrafficEntityType.BIKE_CARGO -> {
            drawRoundRect(Color(0xFF0F172A), Offset(x - 3.5f * scale, y - 14f * scale), Size(7f * scale, 14f * scale), CornerRadius(2f * scale))
            // Wide blue/yellow delivery cargo crate on rear rack
            drawRoundRect(Color(0xFF2563EB), Offset(x - 14f * scale, y - 30f * scale), Size(28f * scale, 18f * scale), CornerRadius(3f * scale))
            drawRect(Color(0xFFFACC15), Offset(x - 11f * scale, y - 26f * scale), Size(22f * scale, 5f * scale))
            // Rider head above crate
            drawCircle(Color(0xFF1E40AF), 6f * scale, Offset(x, y - 36f * scale))
        }

        TrafficEntityType.MINI_BUS -> {
            val vanColors = listOf(Color(0xFFEC4899), Color(0xFFF59E0B), Color(0xFF0EA5E9), Color(0xFF10B981))
            val c = vanColors[agent.colorVariant % vanColors.size]
            val bw = 46f * scale
            val bh = 38f * scale
            drawRect(Color(0xFF0F172A), Offset(x - bw * 0.44f, y - 8f * scale), Size(9f * scale, 8f * scale))
            drawRect(Color(0xFF0F172A), Offset(x + bw * 0.44f - 9f * scale, y - 8f * scale), Size(9f * scale, 8f * scale))
            drawRoundRect(c, Offset(x - bw / 2f, y - bh - 4f * scale), Size(bw, bh), CornerRadius(6f * scale))
            // Roof luggage rack
            drawRect(Color(0xFF1E293B), Offset(x - bw * 0.36f, y - bh - 8f * scale), Size(bw * 0.72f, 4f * scale))
            // Rear/front window
            drawRoundRect(Color(0xFF1E293B), Offset(x - bw * 0.38f, y - bh * 0.85f), Size(bw * 0.76f, bh * 0.34f), CornerRadius(3f * scale))
        }

        TrafficEntityType.BUS -> {
            val bw = 54f * scale
            val bh = 64f * scale
            drawRect(Color(0xFF0F172A), Offset(x - bw * 0.45f, y - 9f * scale), Size(10f * scale, 9f * scale))
            drawRect(Color(0xFF0F172A), Offset(x + bw * 0.45f - 10f * scale, y - 9f * scale), Size(10f * scale, 9f * scale))
            drawRoundRect(Color(0xFFDC2626), Offset(x - bw / 2f, y - bh - 5f * scale), Size(bw, bh), CornerRadius(5f * scale))
            drawRect(Color(0xFFF8FAFC), Offset(x - bw / 2f, y - bh * 0.52f), Size(bw, 10f * scale))
            drawRoundRect(Color(0xFF0F172A), Offset(x - bw * 0.42f, y - bh * 0.9f), Size(bw * 0.84f, bh * 0.28f), CornerRadius(3f * scale))
            val lightColor = if (oncoming) Color(0xFFFEF08A) else Color(0xFFEF4444)
            drawRect(lightColor, Offset(x - bw * 0.42f, y - 16f * scale), Size(10f * scale, 5f * scale))
            drawRect(lightColor, Offset(x + bw * 0.42f - 10f * scale, y - 16f * scale), Size(10f * scale, 5f * scale))
        }

        TrafficEntityType.PEDESTRIAN -> {
            val shirtColors = listOf(Color(0xFF16A34A), Color(0xFF2563EB), Color(0xFFEA580C), Color(0xFF9333EA))
            val shirt = shirtColors[agent.colorVariant % shirtColors.size]
            val stride = sin(agent.animPhase) * 4f * scale
            // Walking legs
            drawLine(Color(0xFF1E293B), Offset(x - 3f * scale, y - 13f * scale), Offset(x - 4f * scale - stride * 0.4f, y), strokeWidth = 4f * scale, cap = StrokeCap.Round)
            drawLine(Color(0xFF1E293B), Offset(x + 3f * scale, y - 13f * scale), Offset(x + 4f * scale + stride * 0.4f, y), strokeWidth = 4f * scale, cap = StrokeCap.Round)
            // Torso
            drawRoundRect(shirt, Offset(x - 6f * scale, y - 26f * scale), Size(12f * scale, 14f * scale), CornerRadius(3f * scale))
            // Head
            drawCircle(Color(0xFF78350F), 4.5f * scale, Offset(x, y - 31f * scale))
        }
    }
}

private fun DrawScope.drawCarInteriorCabin(
    w: Float,
    h: Float,
    vehicleType: DriverVehicleType,
    driveSide: DriveSide,
    steeringInput: Float,
    isBrakePressed: Boolean,
    turnSignal: TurnSignalMode,
    blinkPhaseOn: Boolean,
    blindSpotStatus: BlindSpotStatus,
    adasEnabled: Boolean,
    driverDistanceMeters: Double,
    driverLaneOffsetMeters: Double,
    totalTrackMeters: Double,
    trafficAgents: List<TrafficAgent>
) {
    val seatShiftX = when {
        vehicleType == DriverVehicleType.BIKE -> 0f
        driveSide == DriveSide.RIGHT_HAND_DRIVE -> -w * 0.085f
        else -> w * 0.085f
    }

    val leftIndLit = (turnSignal == TurnSignalMode.LEFT || turnSignal == TurnSignalMode.HAZARD) && blinkPhaseOn
    val rightIndLit = (turnSignal == TurnSignalMode.RIGHT || turnSignal == TurnSignalMode.HAZARD) && blinkPhaseOn

    // 1. Top Windshield Tint & Roofliner Edge
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF0F172A), Color(0xFF0F172A).copy(alpha = 0.0f)),
            startY = 0f,
            endY = h * 0.14f
        ),
        topLeft = Offset.Zero,
        size = Size(w, h * 0.14f)
    )

    // 2. Left & Right A-Pillars + Side Mirrors (with Live Indicators & Blind Spot Warning) + Live Rear-View Mirror
    if (vehicleType != DriverVehicleType.BIKE) {
        val leftPillarW = if (driveSide == DriveSide.RIGHT_HAND_DRIVE) 0.055f else 0.085f
        val rightPillarW = if (driveSide == DriveSide.RIGHT_HAND_DRIVE) 0.085f else 0.055f

        val leftPillar = Path().apply {
            moveTo(0f, 0f)
            lineTo(w * leftPillarW, 0f)
            lineTo(w * (leftPillarW * 0.35f), h * 0.72f)
            lineTo(0f, h * 0.75f)
            close()
        }
        drawPath(leftPillar, Color(0xFF0F172A).copy(alpha = 0.9f))

        val rightPillar = Path().apply {
            moveTo(w, 0f)
            lineTo(w * (1f - rightPillarW), 0f)
            lineTo(w * (1f - rightPillarW * 0.35f), h * 0.72f)
            lineTo(w, h * 0.75f)
            close()
        }
        drawPath(rightPillar, Color(0xFF0F172A).copy(alpha = 0.9f))

        // --- LEFT SIDE-VIEW MIRROR ---
        val lmLeft = w * 0.012f
        val lmTop = h * 0.52f
        val lmW = w * 0.082f
        val lmH = h * 0.12f
        drawRoundRect(
            color = if (leftIndLit) Color(0xFF7C2D12) else Color(0xFF1E293B),
            topLeft = Offset(lmLeft, lmTop),
            size = Size(lmW, lmH),
            cornerRadius = CornerRadius(12f)
        )
        // Side mirror glass reflection
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF38BDF8).copy(alpha = 0.42f), Color(0xFF334155))
            ),
            topLeft = Offset(lmLeft + lmW * 0.10f, lmTop + lmH * 0.14f),
            size = Size(lmW * 0.80f, lmH * 0.72f),
            cornerRadius = CornerRadius(8f)
        )
        // Left Blind Spot Alert (BSM) triangle inside mirror
        if (adasEnabled && blindSpotStatus.leftAlert) {
            drawRoundRect(
                color = Color(0xFFF59E0B).copy(alpha = 0.28f),
                topLeft = Offset(lmLeft + lmW * 0.10f, lmTop + lmH * 0.14f),
                size = Size(lmW * 0.80f, lmH * 0.72f),
                cornerRadius = CornerRadius(8f)
            )
            val bsmPath = Path().apply {
                moveTo(lmLeft + lmW * 0.25f, lmTop + lmH * 0.24f)
                lineTo(lmLeft + lmW * 0.42f, lmTop + lmH * 0.48f)
                lineTo(lmLeft + lmW * 0.16f, lmTop + lmH * 0.48f)
                close()
            }
            drawPath(bsmPath, Color(0xFFF59E0B))
        }
        // Left Side Mirror Turn Signal Indicator LED Strip
        drawRoundRect(
            color = if (leftIndLit) Color(0xFFFF9500) else Color(0xFF64748B).copy(alpha = 0.45f),
            topLeft = Offset(lmLeft + 3f, lmTop + lmH * 0.42f),
            size = Size(lmW * 0.24f, lmH * 0.18f),
            cornerRadius = CornerRadius(6f)
        )
        if (leftIndLit) {
            drawCircle(
                color = Color(0xFFFFB703).copy(alpha = 0.45f),
                radius = lmH * 0.42f,
                center = Offset(lmLeft + lmW * 0.14f, lmTop + lmH * 0.50f)
            )
        }

        // --- RIGHT SIDE-VIEW MIRROR ---
        val rmLeft = w * (1f - 0.012f - 0.082f)
        val rmTop = h * 0.52f
        val rmW = lmW
        val rmH = lmH
        drawRoundRect(
            color = if (rightIndLit) Color(0xFF7C2D12) else Color(0xFF1E293B),
            topLeft = Offset(rmLeft, rmTop),
            size = Size(rmW, rmH),
            cornerRadius = CornerRadius(12f)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF38BDF8).copy(alpha = 0.42f), Color(0xFF334155))
            ),
            topLeft = Offset(rmLeft + rmW * 0.10f, rmTop + rmH * 0.14f),
            size = Size(rmW * 0.80f, rmH * 0.72f),
            cornerRadius = CornerRadius(8f)
        )
        // Right Blind Spot Alert (BSM) triangle inside mirror
        if (adasEnabled && blindSpotStatus.rightAlert) {
            drawRoundRect(
                color = Color(0xFFF59E0B).copy(alpha = 0.28f),
                topLeft = Offset(rmLeft + rmW * 0.10f, rmTop + rmH * 0.14f),
                size = Size(rmW * 0.80f, rmH * 0.72f),
                cornerRadius = CornerRadius(8f)
            )
            val bsmPath = Path().apply {
                moveTo(rmLeft + rmW * 0.75f, rmTop + rmH * 0.24f)
                lineTo(rmLeft + rmW * 0.84f, rmTop + lmH * 0.48f)
                lineTo(rmLeft + rmW * 0.58f, rmTop + lmH * 0.48f)
                close()
            }
            drawPath(bsmPath, Color(0xFFF59E0B))
        }
        // Right Side Mirror Turn Signal Indicator LED Strip
        drawRoundRect(
            color = if (rightIndLit) Color(0xFFFF9500) else Color(0xFF64748B).copy(alpha = 0.45f),
            topLeft = Offset(rmLeft + rmW * 0.74f, rmTop + rmH * 0.42f),
            size = Size(rmW * 0.24f, rmH * 0.18f),
            cornerRadius = CornerRadius(6f)
        )
        if (rightIndLit) {
            drawCircle(
                color = Color(0xFFFFB703).copy(alpha = 0.45f),
                radius = rmH * 0.42f,
                center = Offset(rmLeft + rmW * 0.86f, rmTop + rmH * 0.50f)
            )
        }

        // --- LIVE TOP REAR-VIEW MIRROR (Real Rear Traffic Projection) ---
        val mirrorW = w * 0.23f
        val mirrorH = h * 0.115f
        val mirrorX = (w * 0.385f + seatShiftX).coerceIn(w * 0.23f, w * 0.54f)
        val mirrorY = h * 0.022f

        // Mirror stalk
        drawLine(
            color = Color(0xFF0F172A),
            start = Offset(mirrorX + mirrorW * 0.5f, 0f),
            end = Offset(mirrorX + mirrorW * 0.5f, mirrorY + 4f),
            strokeWidth = 7f
        )
        // Outer casing
        drawRoundRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(mirrorX, mirrorY),
            size = Size(mirrorW, mirrorH),
            cornerRadius = CornerRadius(14f)
        )
        val glassLeft = mirrorX + 5f
        val glassTop = mirrorY + 5f
        val glassW = mirrorW - 10f
        val glassH = mirrorH - 10f
        val glassClip = Path().apply {
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    left = glassLeft,
                    top = glassTop,
                    right = glassLeft + glassW,
                    bottom = glassTop + glassH,
                    cornerRadius = CornerRadius(10f)
                )
            )
        }
        clipPath(glassClip) {
            val mHorizonY = glassTop + glassH * 0.38f
            // Rear sky & road
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF0284C7), Color(0xFFBAE6FD)),
                    startY = glassTop,
                    endY = mHorizonY
                ),
                topLeft = Offset(glassLeft, glassTop),
                size = Size(glassW, mHorizonY - glassTop)
            )
            drawRect(
                color = Color(0xFF334155),
                topLeft = Offset(glassLeft, mHorizonY),
                size = Size(glassW, glassTop + glassH - mHorizonY)
            )
            // Center road divider line receding behind
            val mCenterX = glassLeft + glassW * 0.5f
            drawLine(
                color = Color(0xFFFACC15).copy(alpha = 0.8f),
                start = Offset(mCenterX, mHorizonY),
                end = Offset(mCenterX + (driverLaneOffsetMeters.toFloat() * 2.4f), glassTop + glassH),
                strokeWidth = 2f
            )

            // Render real traffic agents behind the car inside the rearview mirror!
            val rearAgents = trafficAgents.mapNotNull { agent ->
                var behind = driverDistanceMeters - agent.distanceAlongRoute
                if (behind < -totalTrackMeters * 0.5) behind += totalTrackMeters
                if (behind > totalTrackMeters * 0.5) behind -= totalTrackMeters
                if (behind in 3.0..120.0) agent to behind else null
            }.sortedByDescending { it.second }

            val mFocal = glassH * 0.88f
            for ((agent, behind) in rearAgents) {
                val latDiff = agent.laneOffsetMeters - driverLaneOffsetMeters
                val d = behind.toFloat().coerceAtLeast(3f)
                // Mirror view horizontally flips left/right naturally
                val rx = mCenterX + (latDiff.toFloat() * mFocal * 0.65f) / d
                val ry = mHorizonY + (1.25f * mFocal) / d
                val rs = ((mFocal * 0.055f) / d).coerceIn(0.06f, 0.95f)
                draw3DRoadEntity(
                    agent = agent,
                    bottomCenter = Offset(rx, ry),
                    scale = rs
                )
            }
        }
        // Mirror border highlight
        drawRoundRect(
            color = Color(0xFF475569),
            topLeft = Offset(glassLeft, glassTop),
            size = Size(glassW, glassH),
            cornerRadius = CornerRadius(10f),
            style = Stroke(width = 1.5f)
        )
    }

    // 3. Vehicle Hood / Bonnet OR Bike Handlebar at Bottom of Windshield
    val steerShift = steeringInput * w * 0.025f
    if (vehicleType == DriverVehicleType.CAR) {
        val hoodPath = Path().apply {
            moveTo(w * 0.14f + seatShiftX * 0.8f, h * 0.78f)
            lineTo(w * 0.23f + seatShiftX + steerShift, h * 0.67f)
            lineTo(w * 0.77f + seatShiftX + steerShift, h * 0.67f)
            lineTo(w * 0.86f + seatShiftX * 0.8f, h * 0.78f)
            close()
        }
        drawPath(
            hoodPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF1E293B), Color(0xFF0F172A)),
                startY = h * 0.67f,
                endY = h * 0.78f
            )
        )
        drawLine(
            color = Color.White.copy(alpha = 0.16f),
            start = Offset(w * 0.29f + seatShiftX + steerShift, h * 0.675f),
            end = Offset(w * 0.24f + seatShiftX * 0.8f, h * 0.76f),
            strokeWidth = 3f
        )
        drawLine(
            color = Color.White.copy(alpha = 0.16f),
            start = Offset(w * 0.71f + seatShiftX + steerShift, h * 0.675f),
            end = Offset(w * 0.76f + seatShiftX * 0.8f, h * 0.76f),
            strokeWidth = 3f
        )
    } else if (vehicleType == DriverVehicleType.CHINGCHI) {
        drawRoundRect(
            color = Color(0xFF0D9488),
            topLeft = Offset(w * 0.38f + seatShiftX * 0.4f + steerShift, h * 0.68f),
            size = Size(w * 0.24f, h * 0.10f),
            cornerRadius = CornerRadius(18f)
        )
    } else {
        drawOval(
            color = Color(0xFF1E293B),
            topLeft = Offset(w * 0.37f + steerShift, h * 0.68f),
            size = Size(w * 0.26f, h * 0.14f)
        )
    }

    // 4. Lower Soft-Touch Dashboard Cowl (under steering/gear/pedals)
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1E293B), Color(0xFF0B1120)),
            startY = h * 0.74f,
            endY = h
        ),
        topLeft = Offset(0f, h * 0.74f),
        size = Size(w, h * 0.26f)
    )
    drawLine(
        color = if (isBrakePressed) Color(0xFFEF4444).copy(alpha = 0.6f) else Color(0xFF00A896).copy(alpha = 0.4f),
        start = Offset(0f, h * 0.74f),
        end = Offset(w, h * 0.74f),
        strokeWidth = 3f
    )
}
