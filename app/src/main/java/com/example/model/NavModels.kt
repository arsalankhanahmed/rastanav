package com.example.model

import androidx.compose.ui.graphics.Color
import com.google.android.gms.maps.model.LatLng

data class LatLngPoint(
    val lat: Double,
    val lng: Double
) {
    fun toGoogleLatLng(): LatLng = LatLng(lat, lng)
}

data class PlaceSuggestion(
    val id: String,
    val name: String,
    val subtitle: String,
    val point: LatLngPoint
)

enum class ManeuverType {
    STRAIGHT,
    LEFT,
    SLIGHT_LEFT,
    RIGHT,
    SLIGHT_RIGHT,
    UTURN,
    ROUNDABOUT,
    ARRIVE
}

data class RouteStep(
    val instruction: String,
    val roadName: String,
    val maneuverType: ManeuverType,
    val distanceMeters: Double,
    val startPointIndex: Int,
    val cumulativeStartMeters: Double
)

data class RouteTrack(
    val points: List<LatLngPoint>,
    val cumulativeDistancesMeters: List<Double>,
    val totalDistanceMeters: Double,
    val estimatedDurationSeconds: Double,
    val steps: List<RouteStep>,
    val sourceLabel: String,
    val hasLiveTrafficDuration: Boolean = false
)

enum class TrafficEntityType(
    val displayName: String,
    val shortLabel: String,
    val baseSpeedKmh: Float,
    val laneTrackIndex: Int, // 0=fast, 1=mid, 2=slow, 3=outermost slow, 4=footpath
    val badgeColor: Color
) {
    CAR("Car", "Car", 52f, 0, Color(0xFF0284C7)),
    TRUCK("Truck", "Truck", 28f, 2, Color(0xFFEA580C)),
    BIKE("Motorbike", "Bike", 48f, 0, Color(0xFF7C3AED)),
    CHINGCHI("Chingchi", "Chingchi", 26f, 2, Color(0xFF0D9488)),
    DONKEY_CART("Donkey Cart", "Donkey Cart", 10f, 3, Color(0xFFB45309)),
    BIKE_CARGO("Bike Cargo", "Cargo Bike", 34f, 1, Color(0xFF2563EB)),
    MINI_BUS("Mini Bus", "Mini Bus", 38f, 1, Color(0xFFDB2777)),
    BUS("City Bus", "Bus", 30f, 2, Color(0xFFDC2626)),
    PEDESTRIAN("Pedestrian", "Walking", 5f, 4, Color(0xFF16A34A))
}

enum class DriverVehicleType(val label: String, val cruiseSpeedKmh: Float, val maxSpeedKmh: Float) {
    CAR("Car", 56f, 110f),
    BIKE("Bike", 50f, 92f),
    CHINGCHI("Chingchi", 30f, 52f)
}

enum class GearMode(val code: String, val label: String) {
    PARK("P", "Park"),
    REVERSE("R", "Reverse"),
    NEUTRAL("N", "Neutral"),
    DRIVE("D", "Drive")
}

enum class DriveSide(val code: String, val label: String) {
    RIGHT_HAND_DRIVE("RHD", "Right-Hand Drive"),
    LEFT_HAND_DRIVE("LHD", "Left-Hand Drive")
}

enum class TransmissionType(val shortLabel: String, val label: String) {
    AUTOMATIC("Auto", "Automatic (P-R-N-D)"),
    MANUAL("Manual", "Manual (R-N-1..5)")
}

enum class ManualGear(
    val code: String,
    val gearNumber: Int,
    val maxSpeedKmh: Float,
    val minSweetKmh: Float,
    val accelRate: Float
) {
    REVERSE("R", -1, 24f, 0f, 7.5f),
    NEUTRAL("N", 0, 0f, 0f, 0f),
    G1("1", 1, 28f, 0f, 12.5f),
    G2("2", 2, 52f, 12f, 9.2f),
    G3("3", 3, 78f, 24f, 6.6f),
    G4("4", 4, 102f, 40f, 4.6f),
    G5("5", 5, 128f, 58f, 3.2f)
}

enum class SteeringSensitivity(val label: String, val multiplier: Float) {
    SMOOTH("Smooth", 0.72f),
    NORMAL("Normal", 1.0f),
    SPORT("Sport", 1.38f)
}

enum class SteeringWheelLock(val label: String, val halfLockDegrees: Float) {
    LOCK_180("180°", 90f),
    LOCK_270("270°", 135f),
    LOCK_540("540°", 220f)
}

enum class TrafficDensity(val label: String, val agentCount: Int) {
    LIGHT("Light", 18),
    MODERATE("Normal", 32),
    RUSH_HOUR("Heavy", 48)
}

enum class MapEngineMode(val label: String) {
    GOOGLE_MAPS("Google Maps"),
    STREET_MAP_OSM("Live Street Map")
}

enum class ActiveSearchField {
    NONE,
    FROM,
    TO
}

enum class MapPickMode {
    NONE,
    PICK_FROM,
    PICK_TO
}

data class TrafficAgent(
    val id: Int,
    val type: TrafficEntityType,
    val distanceAlongRoute: Double,
    val direction: Int, // +1 forward with driver, -1 oncoming
    val laneOffsetMeters: Double,
    val currentSpeedKmh: Float,
    val maxSpeedKmh: Float,
    val lat: Double,
    val lng: Double,
    val bearingDeg: Float,
    val colorVariant: Int,
    val animPhase: Float
)

data class NearbyHazard(
    val type: TrafficEntityType,
    val distanceAheadMeters: Int,
    val speedKmh: Int
)

data class RoutePreset(
    val title: String,
    val subtitle: String,
    val from: PlaceSuggestion,
    val to: PlaceSuggestion
)

enum class TurnSignalMode {
    OFF,
    LEFT,
    RIGHT,
    HAZARD
}

enum class AdasAlertLevel {
    NONE,
    CAUTION,
    CRITICAL_AEB
}

data class AccidentReport(
    val title: String,
    val details: String,
    val impactSpeedKmh: Int,
    val entityName: String
)

data class BlindSpotStatus(
    val leftAlert: Boolean = false,
    val rightAlert: Boolean = false
)

data class RoadBuilding(
    val id: String,
    val name: String,
    val distanceAlongRoute: Double,
    val lateralOffsetMeters: Double,
    val widthMeters: Float,
    val depthMeters: Float,
    val floors: Int,
    val colorIndex: Int,
    val isCornerLandmark: Boolean = false
)

data class JunctionFeature(
    val distanceMeters: Double,
    val maneuverType: ManeuverType,
    val roadName: String,
    val hasTrafficLight: Boolean,
    val signalOffsetSec: Int
)

enum class TrafficSignalColor(val label: String) {
    GREEN("GREEN"),
    AMBER("AMBER"),
    RED("RED")
}

enum class DrivingTimeOfDay(val label: String) {
    DAY("Day"),
    EVENING("Evening"),
    NIGHT("Night")
}

enum class VoiceLanguageStyle(val label: String) {
    URDU_ROMAN("Urdu / Hinglish"),
    ENGLISH("English")
}

enum class VoiceSpeedPreset(val label: String, val rate: Float) {
    SLOW("Slow", 0.82f),
    NORMAL("Normal", 1.0f),
    FAST("Fast", 1.24f)
}

enum class VoicePitchPreset(val label: String, val pitch: Float) {
    DEEP("Deep", 0.85f),
    NORMAL("Normal", 1.0f),
    CRISP("Crisp", 1.15f)
}

data class VoiceConfig(
    val enabled: Boolean = true,
    val languageStyle: VoiceLanguageStyle = VoiceLanguageStyle.URDU_ROMAN,
    val speedPreset: VoiceSpeedPreset = VoiceSpeedPreset.NORMAL,
    val pitchPreset: VoicePitchPreset = VoicePitchPreset.NORMAL,
    val announceDistanceMeters: Int = 100,
    val speakHazardAlerts: Boolean = true,
    val soundEffectsEnabled: Boolean = true
)


