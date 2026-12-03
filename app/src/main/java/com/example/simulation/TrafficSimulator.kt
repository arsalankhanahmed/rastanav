package com.example.simulation

import com.example.model.BlindSpotStatus
import com.example.model.LatLngPoint
import com.example.model.NearbyHazard
import com.example.model.RouteTrack
import com.example.model.TrafficAgent
import com.example.model.TrafficDensity
import com.example.model.TrafficEntityType
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

object TrafficSimulator {

    private const val EARTH_RADIUS_M = 6371000.0

    fun haversineMeters(a: LatLngPoint, b: LatLngPoint): Double {
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLng = Math.toRadians(b.lng - a.lng)
        val lat1 = Math.toRadians(a.lat)
        val lat2 = Math.toRadians(b.lat)
        val h = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLng / 2) * sin(dLng / 2)
        return 2 * EARTH_RADIUS_M * atan2(sqrt(h), sqrt(1 - h))
    }

    fun buildCumulativeDistances(points: List<LatLngPoint>): List<Double> {
        val cum = ArrayList<Double>(points.size)
        var total = 0.0
        cum.add(0.0)
        for (i in 1 until points.size) {
            total += haversineMeters(points[i - 1], points[i])
            cum.add(total)
        }
        return cum
    }

    fun bearingDegrees(from: LatLngPoint, to: LatLngPoint): Float {
        val lat1 = Math.toRadians(from.lat)
        val lat2 = Math.toRadians(to.lat)
        val dLon = Math.toRadians(to.lng - from.lng)
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val brng = Math.toDegrees(atan2(y, x))
        return ((brng + 360.0) % 360.0).toFloat()
    }

    data class InterpolatedPose(
        val point: LatLngPoint,
        val bearingDeg: Float,
        val segmentIndex: Int
    )

    fun normalizeAngleDelta(fromDeg: Float, toDeg: Float): Float {
        var diff = (toDeg - fromDeg) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return diff
    }

    fun interpolateAlongTrack(track: RouteTrack, distanceMeters: Double): InterpolatedPose {
        val pts = track.points
        val cum = track.cumulativeDistancesMeters
        if (pts.size < 2) {
            return InterpolatedPose(pts.firstOrNull() ?: LatLngPoint(24.86, 67.03), 0f, 0)
        }
        val clamped = distanceMeters.coerceIn(0.0, track.totalDistanceMeters)

        // Binary search for segment
        var low = 0
        var high = cum.lastIndex - 1
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (cum[mid + 1] < clamped) {
                low = mid + 1
            } else if (cum[mid] > clamped) {
                high = mid - 1
            } else {
                low = mid
                break
            }
        }
        val segIdx = low.coerceIn(0, pts.lastIndex - 1)
        val segStart = cum[segIdx]
        val segEnd = cum[segIdx + 1]
        val segLen = (segEnd - segStart).coerceAtLeast(0.001)
        val t = ((clamped - segStart) / segLen).coerceIn(0.0, 1.0)
        val p1 = pts[segIdx]
        val p2 = pts[segIdx + 1]
        val lat = p1.lat + (p2.lat - p1.lat) * t
        val lng = p1.lng + (p2.lng - p1.lng) * t
        return InterpolatedPose(
            point = LatLngPoint(lat, lng),
            bearingDeg = bearingDegrees(p1, p2),
            segmentIndex = segIdx
        )
    }

    /**
     * Smoothly blends track heading across a +/- window around [distanceMeters] using
     * unit-vector averaging so sharp polyline vertices turn progressively without frame-snaps.
     */
    fun interpolateSmoothPose(
        track: RouteTrack,
        distanceMeters: Double,
        lookBackMeters: Double = 7.0,
        lookAheadMeters: Double = 14.0
    ): InterpolatedPose {
        val exact = interpolateAlongTrack(track, distanceMeters)
        if (track.points.size < 2 || track.totalDistanceMeters < 5.0) return exact

        val offsets = doubleArrayOf(-lookBackMeters, -lookBackMeters * 0.45, 0.0, lookAheadMeters * 0.45, lookAheadMeters)
        val weights = doubleArrayOf(0.14, 0.22, 0.30, 0.20, 0.14)
        var sumSin = 0.0
        var sumCos = 0.0
        for (i in offsets.indices) {
            val sampleD = (distanceMeters + offsets[i]).coerceIn(0.0, track.totalDistanceMeters)
            val p = interpolateAlongTrack(track, sampleD)
            val rad = Math.toRadians(p.bearingDeg.toDouble())
            sumSin += sin(rad) * weights[i]
            sumCos += cos(rad) * weights[i]
        }
        val smoothDeg = ((Math.toDegrees(atan2(sumSin, sumCos)) + 360.0) % 360.0).toFloat()
        return exact.copy(bearingDeg = smoothDeg)
    }

    /**
     * Offsets a point laterally relative to its travel bearing.
     * Positive lateralMeters shifts to the RIGHT of travel bearing; negative shifts to the LEFT.
     * In Pakistan / left-hand traffic:
     * - Forward traffic stays slightly LEFT of road center (-2.5m to -8.5m), Pedestrians on far left (-12m to -15m)
     * - Oncoming traffic stays slightly RIGHT (+2.5m to +8.5m), Oncoming pedestrians (+12m to +15m)
     */
    fun offsetLatLng(point: LatLngPoint, bearingDeg: Float, lateralMeters: Double): LatLngPoint {
        val perpBearingRad = Math.toRadians((bearingDeg + 90f).toDouble())
        val dLat = (lateralMeters * cos(perpBearingRad)) / EARTH_RADIUS_M
        val dLng = (lateralMeters * sin(perpBearingRad)) / (EARTH_RADIUS_M * cos(Math.toRadians(point.lat)))
        return LatLngPoint(
            lat = point.lat + Math.toDegrees(dLat),
            lng = point.lng + Math.toDegrees(dLng)
        )
    }

    fun laneOffsetFor(type: TrafficEntityType, direction: Int, rng: Random): Double {
        // Left-hand traffic: forward (+1) uses negative offset (left of centerline); oncoming (-1) uses positive offset
        val base = when (type) {
            TrafficEntityType.CAR -> -3.2
            TrafficEntityType.BIKE -> -2.0 - rng.nextDouble(0.0, 2.5)
            TrafficEntityType.BIKE_CARGO -> -5.0
            TrafficEntityType.MINI_BUS -> -4.5
            TrafficEntityType.BUS -> -6.2
            TrafficEntityType.TRUCK -> -6.8
            TrafficEntityType.CHINGCHI -> -6.0
            TrafficEntityType.DONKEY_CART -> -8.8
            TrafficEntityType.PEDESTRIAN -> -12.5 - rng.nextDouble(0.0, 3.5)
        }
        return if (direction >= 0) base else -base
    }

    fun spawnTraffic(
        track: RouteTrack,
        density: TrafficDensity,
        enabledTypes: Set<TrafficEntityType>,
        seed: Int = 42
    ): List<TrafficAgent> {
        if (track.totalDistanceMeters < 50.0 || enabledTypes.isEmpty()) return emptyList()
        val rng = Random(seed)

        // Ensure every enabled category appears noticeably, weighted realistically for South Asian streets
        val weightedPool = buildList {
            val weights = mapOf(
                TrafficEntityType.CAR to 5,
                TrafficEntityType.BIKE to 5,
                TrafficEntityType.CHINGCHI to 4,
                TrafficEntityType.PEDESTRIAN to 5,
                TrafficEntityType.TRUCK to 2,
                TrafficEntityType.DONKEY_CART to 2,
                TrafficEntityType.BIKE_CARGO to 3,
                TrafficEntityType.MINI_BUS to 3,
                TrafficEntityType.BUS to 2
            )
            enabledTypes.forEach { t ->
                repeat(weights[t] ?: 2) { add(t) }
            }
        }

        val count = density.agentCount
        val agents = ArrayList<TrafficAgent>(count)

        // First guarantee at least 1 of each enabled type near the start/middle so user sees all types quickly
        val guaranteed = enabledTypes.toList()
        for (i in 0 until count) {
            val type = if (i < guaranteed.size) guaranteed[i] else weightedPool[rng.nextInt(weightedPool.size)]
            val direction = if (type == TrafficEntityType.PEDESTRIAN) {
                if (rng.nextBoolean()) 1 else -1
            } else {
                if (rng.nextFloat() < 0.62f) 1 else -1
            }

            // Cluster some vehicles near the start (first 2.2km) so the initial map & start of drive feel alive
            val maxSpawnSpan = track.totalDistanceMeters.coerceAtMost(4500.0)
            val dist = if (i < guaranteed.size) {
                (120.0 + i * (maxSpawnSpan / (guaranteed.size + 1))).coerceIn(40.0, track.totalDistanceMeters - 20.0)
            } else {
                rng.nextDouble(30.0, track.totalDistanceMeters - 20.0)
            }

            val maxSpeed = (type.baseSpeedKmh * (0.85f + rng.nextFloat() * 0.30f))
            val laneOffset = laneOffsetFor(type, direction, rng)
            val pose = interpolateAlongTrack(track, dist)
            val pos = offsetLatLng(pose.point, pose.bearingDeg, laneOffset)
            val effectiveBearing = if (direction >= 0) pose.bearingDeg else (pose.bearingDeg + 180f) % 360f

            agents.add(
                TrafficAgent(
                    id = i + 1,
                    type = type,
                    distanceAlongRoute = dist,
                    direction = direction,
                    laneOffsetMeters = laneOffset,
                    currentSpeedKmh = maxSpeed,
                    maxSpeedKmh = maxSpeed,
                    lat = pos.lat,
                    lng = pos.lng,
                    bearingDeg = effectiveBearing,
                    colorVariant = rng.nextInt(4),
                    animPhase = rng.nextFloat() * (2f * PI.toFloat())
                )
            )
        }
        return agents
    }

    fun stepSimulation(
        agents: List<TrafficAgent>,
        track: RouteTrack,
        dtSeconds: Float
    ): List<TrafficAgent> {
        if (agents.isEmpty() || track.totalDistanceMeters < 20.0) return agents
        val total = track.totalDistanceMeters

        return agents.mapIndexed { idx, agent ->
            // Check nearest vehicle ahead in similar lane & same direction for realistic slowing behind donkey carts/trucks/buses
            var targetSpeed = agent.maxSpeedKmh
            if (agent.type != TrafficEntityType.PEDESTRIAN) {
                for (j in agents.indices) {
                    if (j == idx) continue
                    val other = agents[j]
                    if (other.direction != agent.direction || other.type == TrafficEntityType.PEDESTRIAN) continue
                    if (kotlin.math.abs(other.laneOffsetMeters - agent.laneOffsetMeters) > 2.4) continue

                    val gap = (other.distanceAlongRoute - agent.distanceAlongRoute) * agent.direction
                    if (gap in 4.0..28.0) {
                        targetSpeed = minOf(targetSpeed, other.currentSpeedKmh * 0.92f)
                    }
                }
            }

            val smoothSpeed = agent.currentSpeedKmh + (targetSpeed - agent.currentSpeedKmh) * (dtSeconds * 3f).coerceAtMost(1f)
            val speedMs = (smoothSpeed / 3.6) * dtSeconds * agent.direction
            var nextDist = agent.distanceAlongRoute + speedMs
            if (nextDist > total - 10.0) {
                nextDist = 15.0 + (nextDist % (total - 25.0).coerceAtLeast(10.0))
            } else if (nextDist < 10.0) {
                nextDist = total - 15.0
            }

            val pose = interpolateAlongTrack(track, nextDist)
            val pos = offsetLatLng(pose.point, pose.bearingDeg, agent.laneOffsetMeters)
            val effectiveBearing = if (agent.direction >= 0) pose.bearingDeg else (pose.bearingDeg + 180f) % 360f
            val phaseStep = if (agent.type == TrafficEntityType.PEDESTRIAN) dtSeconds * 6f else dtSeconds * 3f

            agent.copy(
                distanceAlongRoute = nextDist,
                currentSpeedKmh = smoothSpeed,
                lat = pos.lat,
                lng = pos.lng,
                bearingDeg = effectiveBearing,
                animPhase = (agent.animPhase + phaseStep) % (2f * PI.toFloat())
            )
        }
    }

    fun detectNearbyHazard(
        driverDistanceMeters: Double,
        agents: List<TrafficAgent>
    ): NearbyHazard? {
        var closest: NearbyHazard? = null
        var bestDist = 115.0
        for (agent in agents) {
            if (agent.direction != 1) continue
            val ahead = agent.distanceAlongRoute - driverDistanceMeters
            if (ahead in 8.0..bestDist) {
                val isNotable = agent.type == TrafficEntityType.DONKEY_CART ||
                    agent.type == TrafficEntityType.CHINGCHI ||
                    agent.type == TrafficEntityType.TRUCK ||
                    agent.type == TrafficEntityType.BUS ||
                    agent.type == TrafficEntityType.PEDESTRIAN ||
                    agent.currentSpeedKmh < 24f
                if (isNotable) {
                    bestDist = ahead
                    closest = NearbyHazard(
                        type = agent.type,
                        distanceAheadMeters = ahead.toInt(),
                        speedKmh = agent.currentSpeedKmh.toInt()
                    )
                }
            }
        }
        return closest
    }

    /**
     * Computes normalized congestion [0f..1f] per point segment along the route track based on
     * slow-moving vehicles (donkey carts, trucks, buses, chingchis) occupying that segment.
     */
    fun computeSegmentCongestion(
        track: RouteTrack,
        agents: List<TrafficAgent>
    ): List<Float> {
        val segCount = (track.points.size - 1).coerceAtLeast(1)
        val scores = FloatArray(segCount)
        val cum = track.cumulativeDistancesMeters

        for (agent in agents) {
            if (agent.type == TrafficEntityType.PEDESTRIAN || agent.direction != 1) continue
            val slowness = ((42f - agent.currentSpeedKmh) / 34f).coerceIn(0.15f, 1.0f)
            val d = agent.distanceAlongRoute
            for (s in 0 until segCount) {
                val mid = (cum[s] + cum[s + 1]) * 0.5
                if (kotlin.math.abs(mid - d) < 160.0) {
                    scores[s] = (scores[s] + slowness * 0.45f).coerceAtMost(1f)
                }
            }
        }
        return scores.toList()
    }

    fun detectBlindSpot(
        driverDistanceMeters: Double,
        driverLaneOffsetMeters: Double,
        agents: List<TrafficAgent>
    ): BlindSpotStatus {
        var left = false
        var right = false
        for (agent in agents) {
            if (agent.type == TrafficEntityType.PEDESTRIAN) continue
            val dz = agent.distanceAlongRoute - driverDistanceMeters
            if (dz in -22.0..12.0) {
                val latDiff = agent.laneOffsetMeters - driverLaneOffsetMeters
                if (latDiff in -5.5..-1.6) left = true
                if (latDiff in 1.6..5.5) right = true
            }
        }
        return BlindSpotStatus(leftAlert = left, rightAlert = right)
    }

    fun detectRearClosest(
        driverDistanceMeters: Double,
        driverLaneOffsetMeters: Double,
        agents: List<TrafficAgent>
    ): NearbyHazard? {
        var closest: NearbyHazard? = null
        var bestDist = 40.0
        for (agent in agents) {
            val behind = driverDistanceMeters - agent.distanceAlongRoute
            if (behind in 1.5..bestDist && kotlin.math.abs(agent.laneOffsetMeters - driverLaneOffsetMeters) < 3.8) {
                bestDist = behind
                closest = NearbyHazard(
                    type = agent.type,
                    distanceAheadMeters = behind.toInt(),
                    speedKmh = agent.currentSpeedKmh.toInt()
                )
            }
        }
        return closest
    }

    fun isLaneClearForOvertake(
        driverDistanceMeters: Double,
        targetLaneOffsetMeters: Double,
        agents: List<TrafficAgent>
    ): Boolean {
        for (agent in agents) {
            if (agent.type == TrafficEntityType.PEDESTRIAN) continue
            if (kotlin.math.abs(agent.laneOffsetMeters - targetLaneOffsetMeters) < 2.2) {
                val dz = agent.distanceAlongRoute - driverDistanceMeters
                if (dz in -16.0..34.0) return false
            }
        }
        return true
    }
}
