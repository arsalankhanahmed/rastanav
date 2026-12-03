package com.example.viewmodel

import android.app.Application
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundAndVoiceManager
import com.example.data.MapRepository
import com.example.data.SampleRoutes
import com.example.model.AccidentReport
import com.example.model.ActiveSearchField
import com.example.model.AdasAlertLevel
import com.example.model.BlindSpotStatus
import com.example.model.DriveSide
import com.example.model.DriverVehicleType
import com.example.model.DrivingTimeOfDay
import com.example.model.GearMode
import com.example.model.JunctionFeature
import com.example.model.LatLngPoint
import com.example.model.ManeuverType
import com.example.model.ManualGear
import com.example.model.MapEngineMode
import com.example.model.MapPickMode
import com.example.model.NearbyHazard
import com.example.model.PlaceSuggestion
import com.example.model.RoadBuilding
import com.example.model.RouteStep
import com.example.model.RouteTrack
import com.example.model.SteeringSensitivity
import com.example.model.SteeringWheelLock
import com.example.model.TrafficAgent
import com.example.model.TrafficDensity
import com.example.model.TrafficEntityType
import com.example.model.TrafficSignalColor
import com.example.model.TransmissionType
import com.example.model.TurnSignalMode
import com.example.model.VoiceConfig
import com.example.simulation.TrafficSimulator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class NavUiState(
    val hasGoogleMapsKey: Boolean = false,
    val mapEngine: MapEngineMode = MapEngineMode.STREET_MAP_OSM,
    val showRealTrafficLayer: Boolean = true,
    val showMixedTrafficSim: Boolean = true,
    val showCongestionOverlay: Boolean = true,
    val hasLocationPermission: Boolean = false,
    val currentGpsPoint: LatLngPoint? = null,
    val useLiveGpsInDrive: Boolean = false,

    val fromPlace: PlaceSuggestion = PlaceSuggestion(
        id = "gps_default",
        name = "My Current Location",
        subtitle = "Locating live GPS...",
        point = SampleRoutes.presets[0].from.point
    ),
    val toPlace: PlaceSuggestion = SampleRoutes.presets[0].to,
    val fromQuery: String = "",
    val toQuery: String = "",
    val activeSearchField: ActiveSearchField = ActiveSearchField.NONE,
    val searchSuggestions: List<PlaceSuggestion> = SampleRoutes.knownPlaces.take(6),
    val isSearchingPlaces: Boolean = false,
    val mapPickMode: MapPickMode = MapPickMode.NONE,

    val routeTrack: RouteTrack? = null,
    val isLoadingRoute: Boolean = false,
    val routeError: String? = null,

    val mapCenter: LatLngPoint = LatLngPoint(24.8280, 67.0296),
    val mapZoom: Float = 13.0f,

    val trafficDensity: TrafficDensity = TrafficDensity.MODERATE,
    val enabledTrafficTypes: Set<TrafficEntityType> = TrafficEntityType.entries.toSet(),
    val trafficAgents: List<TrafficAgent> = emptyList(),
    val congestionBySegment: List<Float> = emptyList(),
    val selectedAgent: TrafficAgent? = null,

    val isDriving: Boolean = false,
    val isInsideCarView: Boolean = true,
    val isDrivePaused: Boolean = false,
    val isAutoCruise: Boolean = false,
    val driveSide: DriveSide = DriveSide.RIGHT_HAND_DRIVE,
    val swapCockpitSides: Boolean = false,
    val transmissionType: TransmissionType = TransmissionType.AUTOMATIC,
    val gearMode: GearMode = GearMode.DRIVE,
    val manualGear: ManualGear = ManualGear.G1,
    val creepEnabled: Boolean = true,
    val isCreeping: Boolean = false,
    val steeringSensitivity: SteeringSensitivity = SteeringSensitivity.NORMAL,
    val steeringAutoCenter: Boolean = true,
    val steeringWheelLock: SteeringWheelLock = SteeringWheelLock.LOCK_270,
    val isGasPressed: Boolean = false,
    val isBrakePressed: Boolean = false,
    val gasTargetLevel: Float = 0f,
    val brakeTargetLevel: Float = 0f,
    val gasPedalLevel: Float = 0f,
    val brakePedalLevel: Float = 0f,
    val autoGasActive: Boolean = false,
    val autoBrakeActive: Boolean = false,
    val steeringInput: Float = 0f, // -1f (left) to +1f (right)
    val frontWheelAngle: Float = 0f, // smoothed front tire steering rack angle -1f..+1f
    val isSteeringTouched: Boolean = false,
    val driverLaneOffsetMeters: Double = -3.2,
    val driveSpeedMultiplier: Float = 1f,
    val followDriverCamera: Boolean = true,
    val driverVehicleType: DriverVehicleType = DriverVehicleType.CAR,
    val driverDistanceMeters: Double = 0.0,
    val driverPoint: LatLngPoint? = null,
    val driverBearingDeg: Float = 0f,
    val driverSpeedKmh: Float = 0f, // signed during reverse, displayed abs
    val engineRpm: Int = 850,
    val currentStep: RouteStep? = null,
    val distanceToNextStepMeters: Double = 0.0,
    val nearbyHazard: NearbyHazard? = null,
    val rearHazard: NearbyHazard? = null,
    val hasArrived: Boolean = false,

    val turnSignal: TurnSignalMode = TurnSignalMode.OFF,
    val blinkPhaseOn: Boolean = false,
    val blindSpotStatus: BlindSpotStatus = BlindSpotStatus(),
    val rearCameraManualOn: Boolean = false,
    val cruiseControlEnabled: Boolean = false,
    val cruiseTargetSpeedKmh: Float = 50f,
    val adasEnabled: Boolean = true,
    val adasLaneKeepEnabled: Boolean = true,
    val adasAutoBrakeEnabled: Boolean = true,
    val adasAlertLevel: AdasAlertLevel = AdasAlertLevel.NONE,
    val adasAlertMessage: String? = null,
    val accidentReport: AccidentReport? = null,
    val accidentCount: Int = 0,
    val impactFlashAlpha: Float = 0f,
    val autopilotEnabled: Boolean = false,
    val autopilotAction: String = "Standby",

    val roadBuildings: List<RoadBuilding> = emptyList(),
    val junctions: List<JunctionFeature> = emptyList(),
    val simClockSeconds: Double = 0.0,
    val upcomingSignalColor: TrafficSignalColor? = null,
    val upcomingSignalDistanceMeters: Int? = null,
    val currentSpeedLimitKmh: Int = 60,
    val timeOfDay: DrivingTimeOfDay = DrivingTimeOfDay.DAY,
    val headlightsOn: Boolean = false,
    val isHornPressed: Boolean = false,
    val voiceConfig: VoiceConfig = VoiceConfig(),

    val showTrafficSheet: Boolean = false
)

class NavViewModel(application: Application) : AndroidViewModel(application) {

    val repository = MapRepository(application.applicationContext)
    private val soundAndVoice = SoundAndVoiceManager(application, viewModelScope)

    private val _uiState = MutableStateFlow(
        NavUiState(
            hasGoogleMapsKey = repository.hasValidGoogleMapsKey(),
            mapEngine = if (repository.hasValidGoogleMapsKey()) {
                MapEngineMode.GOOGLE_MAPS
            } else {
                MapEngineMode.STREET_MAP_OSM
            }
        )
    )
    val uiState: StateFlow<NavUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var simLoopJob: Job? = null
    private var routeJob: Job? = null
    private var hasUserEditedFrom: Boolean = false
    private var reverseGeocodeJob: Job? = null

    init {
        loadRoute()
        startSimulationLoop()
    }

    fun onLocationPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(hasLocationPermission = granted) }
    }

    fun updateGpsLocation(location: Location) {
        val pt = LatLngPoint(location.latitude, location.longitude)
        val prevState = _uiState.value
        val shouldAutoSetFrom = !hasUserEditedFrom && !prevState.isDriving && (
            prevState.fromPlace.id != "gps_origin" ||
                TrafficSimulator.haversineMeters(prevState.fromPlace.point, pt) > 120.0
            )

        _uiState.update { state ->
            if (state.isDriving && state.useLiveGpsInDrive && state.routeTrack != null) {
                state.copy(
                    currentGpsPoint = pt,
                    driverPoint = pt,
                    driverBearingDeg = if (location.hasBearing()) location.bearing else state.driverBearingDeg,
                    driverSpeedKmh = if (location.hasSpeed()) location.speed * 3.6f else state.driverSpeedKmh,
                    mapCenter = if (state.followDriverCamera) pt else state.mapCenter
                )
            } else if (shouldAutoSetFrom) {
                val gpsPlace = PlaceSuggestion(
                    id = "gps_origin",
                    name = "My Current Location",
                    subtitle = "${"%.4f".format(pt.lat)}, ${"%.4f".format(pt.lng)}",
                    point = pt
                )
                state.copy(
                    currentGpsPoint = pt,
                    fromPlace = gpsPlace,
                    mapCenter = pt
                )
            } else {
                state.copy(currentGpsPoint = pt)
            }
        }

        if (shouldAutoSetFrom) {
            loadRoute(autoStartNavigation = false)
            reverseGeocodeJob?.cancel()
            reverseGeocodeJob = viewModelScope.launch {
                val label = repository.reverseGeocodeShort(pt)
                if (!label.isNullOrBlank()) {
                    _uiState.update { cur ->
                        if (cur.fromPlace.id == "gps_origin") {
                            cur.copy(
                                fromPlace = cur.fromPlace.copy(
                                    name = "My Location ($label)",
                                    subtitle = "Current GPS • ${"%.4f".format(pt.lat)}, ${"%.4f".format(pt.lng)}"
                                )
                            )
                        } else cur
                    }
                }
            }
        }
    }

    fun setFromToCurrentGps() {
        val gps = _uiState.value.currentGpsPoint ?: return
        hasUserEditedFrom = false
        val place = PlaceSuggestion(
            id = "gps_origin",
            name = "My Current Location",
            subtitle = "${"%.4f".format(gps.lat)}, ${"%.4f".format(gps.lng)}",
            point = gps
        )
        _uiState.update {
            it.copy(
                fromPlace = place,
                fromQuery = "",
                activeSearchField = ActiveSearchField.NONE
            )
        }
        loadRoute(autoStartNavigation = false)
        reverseGeocodeJob?.cancel()
        reverseGeocodeJob = viewModelScope.launch {
            val label = repository.reverseGeocodeShort(gps)
            if (!label.isNullOrBlank()) {
                _uiState.update { cur ->
                    if (cur.fromPlace.id == "gps_origin") {
                        cur.copy(fromPlace = cur.fromPlace.copy(name = "My Location ($label)"))
                    } else cur
                }
            }
        }
    }

    fun openSearch(field: ActiveSearchField) {
        _uiState.update {
            it.copy(
                activeSearchField = field,
                mapPickMode = MapPickMode.NONE,
                fromQuery = if (field == ActiveSearchField.FROM) "" else it.fromQuery,
                toQuery = if (field == ActiveSearchField.TO) "" else it.toQuery
            )
        }
        triggerPlaceSearch("")
    }

    fun closeSearch() {
        _uiState.update { state ->
            state.copy(
                activeSearchField = ActiveSearchField.NONE,
                fromQuery = "",
                toQuery = ""
            )
        }
    }

    fun onSearchQueryChanged(field: ActiveSearchField, query: String) {
        _uiState.update {
            if (field == ActiveSearchField.FROM) it.copy(fromQuery = query) else it.copy(toQuery = query)
        }
        triggerPlaceSearch(query)
    }

    private fun triggerPlaceSearch(query: String) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearchingPlaces = true) }
            delay(220)
            val near = _uiState.value.currentGpsPoint ?: _uiState.value.fromPlace.point
            val results = repository.searchPlaces(query, near)
            _uiState.update { it.copy(searchSuggestions = results, isSearchingPlaces = false) }
        }
    }

    fun submitSearchAndNavigate() {
        val state = _uiState.value
        val field = state.activeSearchField
        if (field == ActiveSearchField.NONE) return
        val query = if (field == ActiveSearchField.FROM) state.fromQuery else state.toQuery
        if (query.isBlank() && state.searchSuggestions.isNotEmpty()) {
            selectPlaceSuggestion(state.searchSuggestions.first())
            return
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearchingPlaces = true) }
            val near = _uiState.value.currentGpsPoint ?: _uiState.value.fromPlace.point
            val results = repository.searchPlaces(query, near)
            _uiState.update { it.copy(searchSuggestions = results, isSearchingPlaces = false) }
            val top = results.firstOrNull() ?: return@launch
            selectPlaceSuggestion(top)
        }
    }

    fun selectPlaceSuggestion(place: PlaceSuggestion) {
        val field = _uiState.value.activeSearchField
        if (field == ActiveSearchField.FROM) {
            hasUserEditedFrom = true
        }
        val shouldStartNav = field == ActiveSearchField.TO
        _uiState.update { state ->
            when (field) {
                ActiveSearchField.FROM -> state.copy(
                    fromPlace = place,
                    fromQuery = "",
                    activeSearchField = ActiveSearchField.NONE
                )
                ActiveSearchField.TO -> state.copy(
                    toPlace = place,
                    toQuery = "",
                    activeSearchField = ActiveSearchField.NONE
                )
                ActiveSearchField.NONE -> state
            }
        }
        loadRoute(autoStartNavigation = shouldStartNav)
    }

    fun selectPreset(from: PlaceSuggestion, to: PlaceSuggestion) {
        hasUserEditedFrom = true
        _uiState.update {
            it.copy(
                fromPlace = from,
                toPlace = to,
                fromQuery = "",
                toQuery = "",
                activeSearchField = ActiveSearchField.NONE,
                isDriving = false
            )
        }
        loadRoute(autoStartNavigation = false)
    }

    fun swapEndpoints() {
        hasUserEditedFrom = true
        _uiState.update { state ->
            state.copy(
                fromPlace = state.toPlace,
                toPlace = state.fromPlace,
                fromQuery = "",
                toQuery = ""
            )
        }
        loadRoute(autoStartNavigation = false)
    }

    fun startMapPick(mode: MapPickMode) {
        _uiState.update {
            it.copy(
                mapPickMode = mode,
                activeSearchField = ActiveSearchField.NONE
            )
        }
    }

    fun onMapTap(point: LatLngPoint) {
        val pickMode = _uiState.value.mapPickMode
        if (pickMode == MapPickMode.NONE) {
            _uiState.update { it.copy(selectedAgent = null) }
            return
        }
        if (pickMode == MapPickMode.PICK_FROM) {
            hasUserEditedFrom = true
        }
        val shouldStartNav = pickMode == MapPickMode.PICK_TO
        val customPlace = PlaceSuggestion(
            id = "map_tap_${System.currentTimeMillis()}",
            name = if (pickMode == MapPickMode.PICK_FROM) "Pinned Origin" else "Pinned Destination",
            subtitle = "${"%.4f".format(point.lat)}, ${"%.4f".format(point.lng)}",
            point = point
        )
        _uiState.update { state ->
            if (pickMode == MapPickMode.PICK_FROM) {
                state.copy(
                    fromPlace = customPlace,
                    fromQuery = "",
                    mapPickMode = MapPickMode.NONE
                )
            } else {
                state.copy(
                    toPlace = customPlace,
                    toQuery = "",
                    mapPickMode = MapPickMode.NONE
                )
            }
        }
        loadRoute(autoStartNavigation = shouldStartNav)
    }

    fun onAgentTap(agent: TrafficAgent) {
        _uiState.update { it.copy(selectedAgent = agent) }
    }

    fun dismissSelectedAgent() {
        _uiState.update { it.copy(selectedAgent = null) }
    }

    fun loadRoute(autoStartNavigation: Boolean = false) {
        val state = _uiState.value
        routeJob?.cancel()
        routeJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRoute = true, routeError = null, hasArrived = false) }
            val track = repository.fetchOriginalRoute(
                from = state.fromPlace.point,
                to = state.toPlace.point,
                preferGoogleDirections = state.hasGoogleMapsKey && state.mapEngine == MapEngineMode.GOOGLE_MAPS
            )
            val junctions = repository.buildRouteJunctions(track)
            val agents = TrafficSimulator.spawnTraffic(
                track = track,
                density = state.trafficDensity,
                enabledTypes = state.enabledTrafficTypes
            )
            val congestion = TrafficSimulator.computeSegmentCongestion(track, agents)
            val center = computeRouteMidpoint(track)
            val fitZoom = computeFitZoom(track)
            val startPose = TrafficSimulator.interpolateAlongTrack(track, 0.0)

            _uiState.update {
                it.copy(
                    routeTrack = track,
                    junctions = junctions,
                    roadBuildings = emptyList(),
                    trafficAgents = agents,
                    congestionBySegment = congestion,
                    isLoadingRoute = false,
                    mapCenter = center,
                    mapZoom = fitZoom,
                    driverDistanceMeters = 0.0,
                    driverPoint = startPose.point,
                    driverBearingDeg = startPose.bearingDeg,
                    currentStep = track.steps.firstOrNull(),
                    distanceToNextStepMeters = track.steps.firstOrNull()?.distanceMeters ?: 0.0
                )
            }

            if (autoStartNavigation) {
                startDriving()
            }

            // Fetch real OSM + corner/T-junction buildings asynchronously without blocking map load
            val buildings = repository.fetchBuildingsNearRoute(track, junctions)
            _uiState.update { it.copy(roadBuildings = buildings) }
        }
    }

    fun startDriving() {
        val track = _uiState.value.routeTrack ?: return
        val startPose = TrafficSimulator.interpolateAlongTrack(track, 0.0)
        val lanePoint = TrafficSimulator.offsetLatLng(startPose.point, startPose.bearingDeg, -3.2)
        soundAndVoice.resetNavigationSpeech()
        _uiState.update {
            it.copy(
                isDriving = true,
                isInsideCarView = true,
                isDrivePaused = false,
                isAutoCruise = false,
                autopilotEnabled = false,
                autopilotAction = "Standby",
                cruiseControlEnabled = false,
                cruiseTargetSpeedKmh = it.driverVehicleType.cruiseSpeedKmh,
                turnSignal = TurnSignalMode.OFF,
                rearCameraManualOn = false,
                adasAlertLevel = AdasAlertLevel.NONE,
                adasAlertMessage = null,
                gearMode = GearMode.DRIVE,
                manualGear = ManualGear.G1,
                isGasPressed = false,
                isBrakePressed = false,
                gasTargetLevel = 0f,
                brakeTargetLevel = 0f,
                gasPedalLevel = 0f,
                brakePedalLevel = 0f,
                autoGasActive = false,
                autoBrakeActive = false,
                isCreeping = false,
                steeringInput = 0f,
                frontWheelAngle = 0f,
                isSteeringTouched = false,
                driverLaneOffsetMeters = -3.2,
                hasArrived = false,
                followDriverCamera = true,
                driverDistanceMeters = 0.0,
                driverPoint = lanePoint,
                driverBearingDeg = startPose.bearingDeg,
                driverSpeedKmh = 0f,
                engineRpm = 850,
                accidentReport = null,
                impactFlashAlpha = 0f,
                mapCenter = lanePoint,
                mapZoom = 16.8f,
                activeSearchField = ActiveSearchField.NONE,
                mapPickMode = MapPickMode.NONE
            )
        }
    }

    fun stopDriving() {
        val track = _uiState.value.routeTrack
        _uiState.update {
            it.copy(
                isDriving = false,
                isDrivePaused = false,
                autopilotEnabled = false,
                cruiseControlEnabled = false,
                turnSignal = TurnSignalMode.OFF,
                rearCameraManualOn = false,
                isGasPressed = false,
                isBrakePressed = false,
                isCreeping = false,
                steeringInput = 0f,
                frontWheelAngle = 0f,
                isSteeringTouched = false,
                hasArrived = false,
                accidentReport = null,
                impactFlashAlpha = 0f,
                useLiveGpsInDrive = false,
                engineRpm = 850,
                mapCenter = if (track != null) computeRouteMidpoint(track) else it.mapCenter,
                mapZoom = if (track != null) computeFitZoom(track) else 13.0f
            )
        }
    }

    fun resumeAfterAccident() {
        _uiState.update { state ->
            val track = state.routeTrack
            val safeLane = -3.2
            val clearedAgents = state.trafficAgents.map { agent ->
                val dz = agent.distanceAlongRoute - state.driverDistanceMeters
                val closeLong = dz in -7.0..12.0
                val closeLat = kotlin.math.abs(agent.laneOffsetMeters - safeLane) < 2.6
                if (closeLong && closeLat && track != null) {
                    val pushed = (agent.distanceAlongRoute + 24.0).coerceAtMost(track.totalDistanceMeters - 10.0)
                    val pose = TrafficSimulator.interpolateAlongTrack(track, pushed)
                    val pos = TrafficSimulator.offsetLatLng(pose.point, pose.bearingDeg, agent.laneOffsetMeters)
                    agent.copy(
                        distanceAlongRoute = pushed,
                        lat = pos.lat,
                        lng = pos.lng,
                        bearingDeg = if (agent.direction >= 0) pose.bearingDeg else (pose.bearingDeg + 180f) % 360f
                    )
                } else agent
            }
            state.copy(
                accidentReport = null,
                impactFlashAlpha = 0f,
                driverSpeedKmh = 0f,
                engineRpm = 850,
                gearMode = GearMode.DRIVE,
                manualGear = if (state.manualGear == ManualGear.NEUTRAL || state.manualGear == ManualGear.REVERSE) ManualGear.G1 else state.manualGear,
                turnSignal = TurnSignalMode.OFF,
                driverLaneOffsetMeters = safeLane,
                steeringInput = 0f,
                frontWheelAngle = 0f,
                isGasPressed = false,
                isBrakePressed = false,
                gasPedalLevel = 0f,
                brakePedalLevel = 0f,
                adasAlertLevel = AdasAlertLevel.NONE,
                adasAlertMessage = null,
                trafficAgents = clearedAgents
            )
        }
    }

    fun setGearMode(gear: GearMode) {
        _uiState.update { state ->
            state.copy(
                gearMode = gear,
                isAutoCruise = false,
                autopilotEnabled = if (gear != GearMode.DRIVE) false else state.autopilotEnabled,
                cruiseControlEnabled = if (gear != GearMode.DRIVE) false else state.cruiseControlEnabled,
                isDrivePaused = false
            )
        }
    }

    fun setManualGear(gear: ManualGear) {
        _uiState.update { state ->
            state.copy(
                manualGear = gear,
                isAutoCruise = false,
                autopilotEnabled = if (gear == ManualGear.NEUTRAL || gear == ManualGear.REVERSE) false else state.autopilotEnabled,
                cruiseControlEnabled = if (gear == ManualGear.NEUTRAL || gear == ManualGear.REVERSE) false else state.cruiseControlEnabled,
                isDrivePaused = false
            )
        }
    }

    fun setDriveSide(side: DriveSide) {
        _uiState.update { it.copy(driveSide = side) }
    }

    fun toggleSwapCockpitSides() {
        _uiState.update { it.copy(swapCockpitSides = !it.swapCockpitSides) }
    }

    fun setTransmissionType(type: TransmissionType) {
        _uiState.update { state ->
            val mappedManual = when (state.gearMode) {
                GearMode.REVERSE -> ManualGear.REVERSE
                GearMode.NEUTRAL, GearMode.PARK -> ManualGear.NEUTRAL
                GearMode.DRIVE -> when {
                    kotlin.math.abs(state.driverSpeedKmh) < 15f -> ManualGear.G1
                    kotlin.math.abs(state.driverSpeedKmh) < 35f -> ManualGear.G2
                    kotlin.math.abs(state.driverSpeedKmh) < 55f -> ManualGear.G3
                    else -> ManualGear.G4
                }
            }
            val mappedAuto = when (state.manualGear) {
                ManualGear.REVERSE -> GearMode.REVERSE
                ManualGear.NEUTRAL -> GearMode.NEUTRAL
                else -> GearMode.DRIVE
            }
            state.copy(
                transmissionType = type,
                manualGear = mappedManual,
                gearMode = mappedAuto
            )
        }
    }

    fun toggleCreepEnabled() {
        _uiState.update { it.copy(creepEnabled = !it.creepEnabled) }
    }

    fun setSteeringSensitivity(sensitivity: SteeringSensitivity) {
        _uiState.update { it.copy(steeringSensitivity = sensitivity) }
    }

    fun toggleSteeringAutoCenter() {
        _uiState.update { it.copy(steeringAutoCenter = !it.steeringAutoCenter) }
    }

    fun setSteeringWheelLock(lock: SteeringWheelLock) {
        _uiState.update { it.copy(steeringWheelLock = lock) }
    }

    fun setTurnSignal(mode: TurnSignalMode) {
        _uiState.update { state ->
            val next = if (state.turnSignal == mode) TurnSignalMode.OFF else mode
            state.copy(turnSignal = next)
        }
    }

    fun toggleRearCamera() {
        _uiState.update { it.copy(rearCameraManualOn = !it.rearCameraManualOn) }
    }

    fun toggleCruiseControl() {
        _uiState.update { state ->
            val enabling = !state.cruiseControlEnabled
            val currentAbs = kotlin.math.abs(state.driverSpeedKmh)
            val target = if (enabling) {
                currentAbs.coerceIn(30f, state.driverVehicleType.maxSpeedKmh)
            } else state.cruiseTargetSpeedKmh
            state.copy(
                cruiseControlEnabled = enabling,
                cruiseTargetSpeedKmh = target,
                autopilotEnabled = if (enabling) false else state.autopilotEnabled,
                isAutoCruise = false,
                gearMode = if (enabling) GearMode.DRIVE else state.gearMode,
                isDrivePaused = false
            )
        }
    }

    fun adjustCruiseSpeed(deltaKmh: Float) {
        _uiState.update { state ->
            val maxV = state.driverVehicleType.maxSpeedKmh
            val next = (state.cruiseTargetSpeedKmh + deltaKmh).coerceIn(25f, maxV)
            state.copy(cruiseTargetSpeedKmh = next)
        }
    }

    fun toggleAdas() {
        _uiState.update {
            val next = !it.adasEnabled
            it.copy(
                adasEnabled = next,
                adasAlertLevel = if (next) it.adasAlertLevel else AdasAlertLevel.NONE,
                adasAlertMessage = if (next) it.adasAlertMessage else null
            )
        }
    }

    fun toggleAdasLaneKeep() {
        _uiState.update { it.copy(adasLaneKeepEnabled = !it.adasLaneKeepEnabled) }
    }

    fun toggleAdasAutoBrake() {
        _uiState.update { it.copy(adasAutoBrakeEnabled = !it.adasAutoBrakeEnabled) }
    }

    fun toggleAutopilot() {
        _uiState.update { state ->
            val enabling = !state.autopilotEnabled
            state.copy(
                autopilotEnabled = enabling,
                isAutoCruise = enabling,
                cruiseControlEnabled = if (enabling) false else state.cruiseControlEnabled,
                adasEnabled = if (enabling) true else state.adasEnabled,
                gearMode = if (enabling) GearMode.DRIVE else state.gearMode,
                manualGear = if (enabling && (state.manualGear == ManualGear.NEUTRAL || state.manualGear == ManualGear.REVERSE)) {
                    ManualGear.G1
                } else state.manualGear,
                autopilotAction = if (enabling) "FSD Pilot • Steering & Speed Active" else "Standby",
                autoGasActive = false,
                autoBrakeActive = false,
                isDrivePaused = false
            )
        }
    }

    fun setTimeOfDay(tod: DrivingTimeOfDay) {
        _uiState.update {
            it.copy(
                timeOfDay = tod,
                headlightsOn = tod == DrivingTimeOfDay.NIGHT || it.headlightsOn
            )
        }
    }

    fun toggleHeadlights() {
        _uiState.update { it.copy(headlightsOn = !it.headlightsOn) }
    }

    fun pressHorn(pressed: Boolean) {
        if (pressed && !_uiState.value.isHornPressed) {
            soundAndVoice.playHorn(_uiState.value.voiceConfig.soundEffectsEnabled)
        }
        _uiState.update { it.copy(isHornPressed = pressed) }
    }

    fun updateVoiceConfig(transform: (VoiceConfig) -> VoiceConfig) {
        _uiState.update { state ->
            val updated = transform(state.voiceConfig)
            soundAndVoice.applyConfig(updated)
            state.copy(voiceConfig = updated)
        }
    }

    fun testVoice() {
        soundAndVoice.testVoice(_uiState.value.voiceConfig)
    }

    fun setGasPressed(pressed: Boolean) {
        setGasPedal(pressed, if (pressed) 0.85f else 0f)
    }

    fun setGasPedal(pressed: Boolean, level: Float = if (pressed) 0.85f else 0f) {
        val clamped = if (pressed) level.coerceIn(0.20f, 1f) else 0f
        _uiState.update { state ->
            state.copy(
                isGasPressed = pressed,
                gasTargetLevel = clamped,
                isAutoCruise = if (pressed) false else state.isAutoCruise,
                autopilotEnabled = if (pressed) false else state.autopilotEnabled,
                autoGasActive = false,
                autoBrakeActive = false,
                isDrivePaused = false
            )
        }
    }

    fun setBrakePressed(pressed: Boolean) {
        setBrakePedal(pressed, if (pressed) 0.85f else 0f)
    }

    fun setBrakePedal(pressed: Boolean, level: Float = if (pressed) 0.85f else 0f) {
        val clamped = if (pressed) level.coerceIn(0.20f, 1f) else 0f
        _uiState.update { state ->
            state.copy(
                isBrakePressed = pressed,
                brakeTargetLevel = clamped,
                isAutoCruise = if (pressed) false else state.isAutoCruise,
                autopilotEnabled = if (pressed) false else state.autopilotEnabled,
                cruiseControlEnabled = if (pressed) false else state.cruiseControlEnabled,
                autoGasActive = false,
                autoBrakeActive = false
            )
        }
    }

    fun setSteeringControl(input: Float, touched: Boolean) {
        _uiState.update { state ->
            val movedEnough = touched && kotlin.math.abs(input - state.steeringInput) > 0.04f
            state.copy(
                steeringInput = input.coerceIn(-1f, 1f),
                isSteeringTouched = touched,
                autopilotEnabled = if (movedEnough) false else state.autopilotEnabled,
                isAutoCruise = if (movedEnough) false else state.isAutoCruise
            )
        }
    }

    fun toggleAutoCruise() {
        toggleAutopilot()
    }

    fun toggleInsideCarView() {
        _uiState.update { it.copy(isInsideCarView = !it.isInsideCarView) }
    }

    fun toggleDrivePause() {
        _uiState.update { it.copy(isDrivePaused = !it.isDrivePaused) }
    }

    fun cycleSpeedMultiplier() {
        _uiState.update {
            val next = when (it.driveSpeedMultiplier) {
                1f -> 2f
                2f -> 4f
                else -> 1f
            }
            it.copy(driveSpeedMultiplier = next)
        }
    }

    fun toggleLiveGpsMode() {
        _uiState.update { it.copy(useLiveGpsInDrive = !it.useLiveGpsInDrive) }
    }

    fun recenterCamera() {
        val state = _uiState.value
        if (state.isDriving && state.driverPoint != null) {
            _uiState.update {
                it.copy(
                    followDriverCamera = true,
                    mapCenter = state.driverPoint,
                    mapZoom = 16.5f
                )
            }
        } else if (state.routeTrack != null) {
            _uiState.update {
                it.copy(
                    mapCenter = computeRouteMidpoint(state.routeTrack),
                    mapZoom = computeFitZoom(state.routeTrack)
                )
            }
        }
    }

    fun onCameraPanZoom(newCenter: LatLngPoint, newZoom: Float) {
        _uiState.update {
            it.copy(
                mapCenter = newCenter,
                mapZoom = newZoom,
                followDriverCamera = if (it.isDriving) false else it.followDriverCamera
            )
        }
    }

    fun setTrafficSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showTrafficSheet = visible) }
    }

    fun setMapEngine(mode: MapEngineMode) {
        _uiState.update { it.copy(mapEngine = mode) }
    }

    fun toggleRealTrafficLayer() {
        _uiState.update { it.copy(showRealTrafficLayer = !it.showRealTrafficLayer) }
    }

    fun toggleMixedTrafficSim() {
        _uiState.update { it.copy(showMixedTrafficSim = !it.showMixedTrafficSim) }
    }

    fun toggleCongestionOverlay() {
        _uiState.update { it.copy(showCongestionOverlay = !it.showCongestionOverlay) }
    }

    fun setDriverVehicleType(type: DriverVehicleType) {
        _uiState.update { it.copy(driverVehicleType = type) }
    }

    fun setTrafficDensity(density: TrafficDensity) {
        val track = _uiState.value.routeTrack
        _uiState.update { state ->
            val respawned = if (track != null) {
                TrafficSimulator.spawnTraffic(track, density, state.enabledTrafficTypes)
            } else emptyList()
            val congestion = if (track != null) {
                TrafficSimulator.computeSegmentCongestion(track, respawned)
            } else emptyList()
            state.copy(
                trafficDensity = density,
                trafficAgents = respawned,
                congestionBySegment = congestion
            )
        }
    }

    fun toggleTrafficEntityType(type: TrafficEntityType) {
        val current = _uiState.value.enabledTrafficTypes
        val updated = if (type in current && current.size > 1) current - type else current + type
        val track = _uiState.value.routeTrack
        _uiState.update { state ->
            val respawned = if (track != null) {
                TrafficSimulator.spawnTraffic(track, state.trafficDensity, updated)
            } else emptyList()
            val congestion = if (track != null) {
                TrafficSimulator.computeSegmentCongestion(track, respawned)
            } else emptyList()
            state.copy(
                enabledTrafficTypes = updated,
                trafficAgents = respawned,
                congestionBySegment = congestion
            )
        }
    }

    private fun startSimulationLoop() {
        simLoopJob?.cancel()
        simLoopJob = viewModelScope.launch {
            var tickCounter = 0
            val dt = 0.045f
            while (isActive) {
                delay(45L)
                val state = _uiState.value
                val track = state.routeTrack ?: continue

                val nextAgents = if (state.showMixedTrafficSim) {
                    TrafficSimulator.stepSimulation(state.trafficAgents, track, dt)
                } else state.trafficAgents

                tickCounter++
                val nextCongestion = if (tickCounter % 18 == 0) {
                    TrafficSimulator.computeSegmentCongestion(track, nextAgents)
                } else state.congestionBySegment

                if (state.isDriving && !state.isDrivePaused && !state.useLiveGpsInDrive) {
                    val simTimeSec = tickCounter * dt.toDouble()
                    val prevBlinkOn = state.blinkPhaseOn
                    val blinkOn = (tickCounter / 10) % 2 == 0
                    val nextFlashAlpha = (state.impactFlashAlpha - 1.6f * dt).coerceAtLeast(0f)

                    if (state.accidentReport != null) {
                        if (state.turnSignal != TurnSignalMode.OFF && blinkOn != prevBlinkOn) {
                            soundAndVoice.playIndicatorTick(state.voiceConfig.soundEffectsEnabled, blinkOn)
                        }
                        _uiState.update { cur ->
                            cur.copy(
                                trafficAgents = nextAgents,
                                congestionBySegment = nextCongestion,
                                simClockSeconds = simTimeSec,
                                blinkPhaseOn = blinkOn,
                                driverSpeedKmh = 0f,
                                engineRpm = 620,
                                gasPedalLevel = 0f,
                                brakePedalLevel = 0f,
                                impactFlashAlpha = nextFlashAlpha
                            )
                        }
                        continue
                    }

                    val hazard = TrafficSimulator.detectNearbyHazard(state.driverDistanceMeters, nextAgents)
                    val rearHazard = TrafficSimulator.detectRearClosest(
                        driverDistanceMeters = state.driverDistanceMeters,
                        driverLaneOffsetMeters = state.driverLaneOffsetMeters,
                        agents = nextAgents
                    )
                    val blindSpot = TrafficSimulator.detectBlindSpot(
                        driverDistanceMeters = state.driverDistanceMeters,
                        driverLaneOffsetMeters = state.driverLaneOffsetMeters,
                        agents = nextAgents
                    )

                    // Upcoming intersection & traffic light check (4m hysteresis prevents corner flicker)
                    val nextJunction = state.junctions.firstOrNull {
                        it.distanceMeters >= state.driverDistanceMeters - 4.0
                    }
                    val distToJunction = nextJunction?.let { it.distanceMeters - state.driverDistanceMeters }
                    val nextSigColor = nextJunction?.takeIf { it.hasTrafficLight }?.let { j ->
                        val cycleSec = ((simTimeSec + j.signalOffsetSec) % 27.0).toInt()
                        when {
                            cycleSec < 14 -> TrafficSignalColor.GREEN
                            cycleSec < 17 -> TrafficSignalColor.AMBER
                            else -> TrafficSignalColor.RED
                        }
                    }

                    // Dynamic Road Speed Limit (80 highway / 60 arterial / 50 city/turn)
                    val speedLimit = when {
                        distToJunction != null && distToJunction < 90.0 -> 50
                        track.totalDistanceMeters > 8000.0 -> 80
                        else -> 60
                    }

                    // Same-lane vehicle directly ahead (within 42m)
                    val blockedAhead = nextAgents.filter { agent ->
                        agent.direction == 1 &&
                            agent.type != TrafficEntityType.PEDESTRIAN &&
                            kotlin.math.abs(agent.laneOffsetMeters - state.driverLaneOffsetMeters) < 2.3 &&
                            (agent.distanceAlongRoute - state.driverDistanceMeters) in 2.5..42.0
                    }.minByOrNull { it.distanceAlongRoute - state.driverDistanceMeters }

                    // Real-car caster self-centering: stays put when parked, unwinds smoothly proportional to speed when rolling
                    val absCurSpeed = kotlin.math.abs(state.driverSpeedKmh)
                    var nextSteer = if (state.isSteeringTouched || !state.steeringAutoCenter || absCurSpeed < 0.8f) {
                        state.steeringInput
                    } else {
                        val casterReturnRate = ((absCurSpeed / 36f) * state.steeringSensitivity.multiplier).coerceIn(0.04f, 0.22f)
                        val decayed = state.steeringInput * (1f - casterReturnRate)
                        if (kotlin.math.abs(decayed) < 0.015f) 0f else decayed
                    }

                    var nextRackAngle = state.frontWheelAngle
                    var nextSpeedKmh: Float
                    var nextLaneOffset: Double
                    var creepingNow = false
                    var targetRpm = 850
                    var nextTurnSignal = state.turnSignal
                    var nextAutopilotAction = "Standby"
                    var adasLevel = AdasAlertLevel.NONE
                    var adasMsg: String? = null
                    var nextAutoGas = false
                    var nextAutoBrake = false
                    var nextManualGear = state.manualGear

                    // Progressive soft-touch pedal travel: ramps up smoothly from gentle ~20% instead of instant 100%
                    val nextGasLevel = if (state.isGasPressed) {
                        val target = state.gasTargetLevel.coerceIn(0.20f, 1f)
                        val cur = state.gasPedalLevel.coerceAtLeast(0.16f)
                        if (cur < target) (cur + 1.35f * dt).coerceAtMost(target)
                        else (cur - 2.6f * dt).coerceAtLeast(target)
                    } else {
                        (state.gasPedalLevel - 5.2f * dt).coerceAtLeast(0f)
                    }

                    val nextBrakeLevel = if (state.isBrakePressed) {
                        val target = state.brakeTargetLevel.coerceIn(0.20f, 1f)
                        val cur = state.brakePedalLevel.coerceAtLeast(0.16f)
                        if (cur < target) (cur + 1.60f * dt).coerceAtMost(target)
                        else (cur - 2.8f * dt).coerceAtLeast(target)
                    } else {
                        (state.brakePedalLevel - 5.5f * dt).coerceAtLeast(0f)
                    }

                    if (state.autopilotEnabled && !state.hasArrived) {
                        // AUTOPILOT SELF-DRIVING: follows road curvature, traffic, red lights, lane changes + auto-shifts & lights pedals!
                        val baseCruise = minOf(state.driverVehicleType.cruiseSpeedKmh, speedLimit.toFloat())
                        var targetLane = -3.2

                        // Road curvature lookahead so steering wheel visibly turns around corners & curves!
                        val poseNow = TrafficSimulator.interpolateAlongTrack(track, state.driverDistanceMeters)
                        val poseAhead = TrafficSimulator.interpolateAlongTrack(track, state.driverDistanceMeters + 24.0)
                        var curveDiff = poseAhead.bearingDeg - poseNow.bearingDeg
                        while (curveDiff > 180f) curveDiff -= 360f
                        while (curveDiff < -180f) curveDiff += 360f
                        val curveSteer = (curveDiff / 36f).coerceIn(-0.85f, 0.85f)

                        if (blockedAhead != null) {
                            val gap = blockedAhead.distanceAlongRoute - state.driverDistanceMeters
                            val fastLaneClear = TrafficSimulator.isLaneClearForOvertake(state.driverDistanceMeters, -2.0, nextAgents)
                            val midLaneClear = TrafficSimulator.isLaneClearForOvertake(state.driverDistanceMeters, -5.8, nextAgents)
                            if (gap < 32.0 && kotlin.math.abs(state.driverLaneOffsetMeters - (-2.0)) > 1.1 && fastLaneClear) {
                                targetLane = -2.0
                                nextTurnSignal = TurnSignalMode.RIGHT
                                nextAutopilotAction = "Overtaking ${blockedAhead.type.shortLabel} (Right)"
                            } else if (gap < 32.0 && kotlin.math.abs(state.driverLaneOffsetMeters - (-5.8)) > 1.1 && midLaneClear) {
                                targetLane = -5.8
                                nextTurnSignal = TurnSignalMode.LEFT
                                nextAutopilotAction = "Passing ${blockedAhead.type.shortLabel} (Left)"
                            } else {
                                nextAutopilotAction = "Following ${blockedAhead.type.shortLabel} (${gap.toInt()}m)"
                            }
                        } else if (nextJunction != null && distToJunction != null && distToJunction in 2.0..85.0 &&
                            (nextJunction.maneuverType == ManeuverType.LEFT || nextJunction.maneuverType == ManeuverType.SLIGHT_LEFT ||
                                nextJunction.maneuverType == ManeuverType.RIGHT || nextJunction.maneuverType == ManeuverType.SLIGHT_RIGHT ||
                                nextJunction.maneuverType == ManeuverType.UTURN)
                        ) {
                            nextTurnSignal = when (nextJunction.maneuverType) {
                                ManeuverType.LEFT, ManeuverType.SLIGHT_LEFT, ManeuverType.UTURN -> TurnSignalMode.LEFT
                                else -> TurnSignalMode.RIGHT
                            }
                            nextAutopilotAction = "Turning ${nextJunction.maneuverType.name.replace('_', ' ')} (${distToJunction.toInt()}m)"
                        } else {
                            if (kotlin.math.abs(state.driverLaneOffsetMeters - (-3.2)) > 0.6) {
                                targetLane = -3.2
                                nextTurnSignal = if (state.driverLaneOffsetMeters < -3.2) TurnSignalMode.RIGHT else TurnSignalMode.LEFT
                                nextAutopilotAction = "Returning to Cruise Lane"
                            } else {
                                nextTurnSignal = TurnSignalMode.OFF
                                nextAutopilotAction = "Autopilot • ${baseCruise.toInt()} km/h"
                            }
                        }

                        val laneError = targetLane - state.driverLaneOffsetMeters
                        val laneSteer = (laneError * 0.42).toFloat().coerceIn(-0.65f, 0.65f)
                        val desiredWheelSteer = (curveSteer + laneSteer).coerceIn(-0.95f, 0.95f)
                        nextSteer = state.steeringInput + (desiredWheelSteer - state.steeringInput) * 0.25f
                        nextRackAngle = state.frontWheelAngle + (nextSteer - state.frontWheelAngle) * 0.28f
                        nextLaneOffset = (state.driverLaneOffsetMeters + laneError * 0.10).coerceIn(-8.8, -1.6)

                        val redStopNeeded = nextSigColor == TrafficSignalColor.RED &&
                            distToJunction != null && distToJunction in 3.0..32.0
                        val amberSlowNeeded = nextSigColor == TrafficSignalColor.AMBER &&
                            distToJunction != null && distToJunction in 6.0..34.0
                        val curveSlowCap = if (kotlin.math.abs(curveDiff) > 20f) 28f else baseCruise

                        val distRemaining = (track.totalDistanceMeters - state.driverDistanceMeters).coerceAtLeast(0.0)
                        val desiredSpeed = when {
                            redStopNeeded || amberSlowNeeded -> {
                                nextAutopilotAction = "Stopping for ${nextSigColor?.label} Signal (${distToJunction?.toInt()}m)"
                                0f
                            }
                            distRemaining < 35.0 -> 14f
                            blockedAhead != null && (blockedAhead.distanceAlongRoute - state.driverDistanceMeters) < 22.0 ->
                                (blockedAhead.currentSpeedKmh - 2f).coerceAtLeast(0f)
                            blockedAhead != null ->
                                minOf(curveSlowCap, blockedAhead.currentSpeedKmh + 6f)
                            else -> curveSlowCap
                        }

                        val speedGap = desiredSpeed - state.driverSpeedKmh
                        val stepDelta = when {
                            speedGap > 1.5f -> {
                                nextAutoGas = true
                                9.5f * dt
                            }
                            speedGap < -2.0f -> {
                                nextAutoBrake = true
                                -26f * dt
                            }
                            else -> speedGap * 0.18f
                        }
                        nextSpeedKmh = (state.driverSpeedKmh + stepDelta).coerceIn(0f, state.driverVehicleType.maxSpeedKmh)
                        targetRpm = (1150 + (kotlin.math.abs(nextSpeedKmh) * 46f).toInt()).coerceIn(850, 5800)

                        // Auto-shift H-gate manual gear indicator cleanly when in Manual mode
                        if (state.transmissionType == TransmissionType.MANUAL) {
                            nextManualGear = when {
                                nextSpeedKmh < 20f -> ManualGear.G1
                                nextSpeedKmh < 38f -> ManualGear.G2
                                nextSpeedKmh < 58f -> ManualGear.G3
                                nextSpeedKmh < 82f -> ManualGear.G4
                                else -> ManualGear.G5
                            }
                        }
                    } else if (state.cruiseControlEnabled && !state.hasArrived && state.driverSpeedKmh >= 0f) {
                        // CRUISE CONTROL (+ ACC slowdown if ADAS active)
                        val maxAllowed = state.cruiseTargetSpeedKmh
                        val accSpeed = if (state.adasEnabled && blockedAhead != null) {
                            val gap = blockedAhead.distanceAlongRoute - state.driverDistanceMeters
                            if (gap < 28.0) {
                                adasLevel = AdasAlertLevel.CAUTION
                                adasMsg = "ACC Slowing • ${blockedAhead.type.shortLabel} ${gap.toInt()}m"
                                minOf(maxAllowed, blockedAhead.currentSpeedKmh + 2f)
                            } else maxAllowed
                        } else maxAllowed

                        if (accSpeed > state.driverSpeedKmh + 1.2f) {
                            nextAutoGas = true
                        } else if (accSpeed < state.driverSpeedKmh - 2.0f) {
                            nextAutoBrake = true
                        }
                        val accelStep = if (accSpeed > state.driverSpeedKmh) 7.2f * dt else -12f * dt
                        nextSpeedKmh = if (kotlin.math.abs(accSpeed - state.driverSpeedKmh) < 0.6f) {
                            accSpeed
                        } else {
                            state.driverSpeedKmh + accelStep
                        }
                        targetRpm = (1200 + (nextSpeedKmh * 44f).toInt()).coerceIn(900, 5600)

                        nextRackAngle = state.frontWheelAngle + (nextSteer - state.frontWheelAngle) * 0.22f
                        val fwdMs = nextSpeedKmh / 3.6
                        val maxSteerRad = (0.34 * state.steeringSensitivity.multiplier) / (1.0 + (kotlin.math.abs(nextSpeedKmh) / 48.0))
                        val lateralDelta = fwdMs * kotlin.math.sin(nextRackAngle * maxSteerRad) * dt
                        nextLaneOffset = (state.driverLaneOffsetMeters + lateralDelta).coerceIn(-9.5, 5.5)
                    } else {
                        // MANUAL / AUTOMATIC PEDAL DRIVING (with Soft-Touch Modulation)
                        val maxForward = state.driverVehicleType.maxSpeedKmh
                        val maxReverse = -24f
                        var v = state.driverSpeedKmh
                        val effGas = nextGasLevel.coerceIn(0f, 1f)
                        val effBrake = nextBrakeLevel.coerceIn(0f, 1f)
                        val gasCurve = effGas * (0.34f + 0.66f * effGas)
                        val brakeCurve = effBrake * (0.32f + 0.68f * effBrake)

                        if (state.isBrakePressed) {
                            val brakeDecel = 40f * brakeCurve * dt
                            v = when {
                                v > brakeDecel -> v - brakeDecel
                                v < -brakeDecel -> v + brakeDecel
                                else -> 0f
                            }
                            targetRpm = (850 + (kotlin.math.abs(v) * 26f).toInt()).coerceIn(850, 3200)
                        } else if (state.transmissionType == TransmissionType.AUTOMATIC) {
                            when (state.gearMode) {
                                GearMode.PARK -> {
                                    v = 0f
                                    targetRpm = if (state.isGasPressed) (1100 + (2300 * effGas).toInt()) else 820
                                }
                                GearMode.NEUTRAL -> {
                                    val drag = 4.5f * dt
                                    v = when {
                                        v > drag -> v - drag
                                        v < -drag -> v + drag
                                        else -> 0f
                                    }
                                    targetRpm = if (state.isGasPressed) (1200 + (3400 * effGas).toInt()) else 850
                                }
                                GearMode.DRIVE -> {
                                    if (state.isGasPressed) {
                                        val baseAccel = when {
                                            v < 18f -> 11.5f
                                            v < 42f -> 8.2f
                                            v < 72f -> 5.4f
                                            else -> 3.2f
                                        } * (maxForward / 110f)
                                        val throttleCap = maxForward * (0.38f + 0.62f * effGas)
                                        if (v < throttleCap) {
                                            v = (v + baseAccel * gasCurve * dt).coerceAtMost(throttleCap)
                                        } else {
                                            v = (v - 2.2f * dt).coerceAtLeast(throttleCap)
                                        }
                                        val gearBandMax = when {
                                            v < 18f -> 18f
                                            v < 38f -> 38f
                                            v < 62f -> 62f
                                            v < 86f -> 86f
                                            else -> maxForward
                                        }
                                        val bandRatio = (v / gearBandMax).coerceIn(0.22f, 1f)
                                        targetRpm = (1050 + (bandRatio * (1800f + 2600f * effGas)).toInt()).coerceIn(950, 6200)
                                    } else if (state.creepEnabled) {
                                        val creepTarget = 7.5f
                                        if (v < creepTarget) {
                                            v = (v + 6.5f * dt).coerceAtMost(creepTarget)
                                            creepingNow = true
                                        } else {
                                            v = (v - 4.2f * dt).coerceAtLeast(creepTarget)
                                            if (v <= creepTarget + 0.6f) creepingNow = true
                                        }
                                        targetRpm = if (creepingNow) 1050 else (900 + (v * 35f).toInt())
                                    } else {
                                        v = (v - 4.5f * dt).coerceAtLeast(0f)
                                        targetRpm = (850 + (v * 35f).toInt()).coerceIn(850, 4800)
                                    }
                                }
                                GearMode.REVERSE -> {
                                    if (state.isGasPressed) {
                                        val revCap = maxReverse * (0.35f + 0.65f * effGas)
                                        if (v > revCap) {
                                            v = (v - 7.8f * gasCurve * dt).coerceAtLeast(revCap)
                                        } else {
                                            v = (v + 2.5f * dt).coerceAtMost(revCap)
                                        }
                                        targetRpm = (1050 + (kotlin.math.abs(v) * (90f + 60f * effGas)).toInt()).coerceIn(980, 5200)
                                    } else if (state.creepEnabled) {
                                        val revCreep = -5.5f
                                        if (v > revCreep) {
                                            v = (v - 5.2f * dt).coerceAtLeast(revCreep)
                                            creepingNow = true
                                        } else {
                                            v = (v + 4.5f * dt).coerceAtMost(revCreep)
                                            if (v >= revCreep - 0.5f) creepingNow = true
                                        }
                                        targetRpm = 1020
                                    } else {
                                        v = (v + 5.0f * dt).coerceAtMost(0f)
                                        targetRpm = 880
                                    }
                                }
                            }
                        } else {
                            val mg = state.manualGear
                            when (mg) {
                                ManualGear.NEUTRAL -> {
                                    val drag = 4.2f * dt
                                    v = when {
                                        v > drag -> v - drag
                                        v < -drag -> v + drag
                                        else -> 0f
                                    }
                                    targetRpm = if (state.isGasPressed) (1150 + (3700 * effGas).toInt()) else 850
                                }
                                ManualGear.REVERSE -> {
                                    if (state.isGasPressed) {
                                        val revCap = -mg.maxSpeedKmh * (0.35f + 0.65f * effGas)
                                        v = if (v > revCap) {
                                            (v - mg.accelRate * gasCurve * dt).coerceAtLeast(revCap)
                                        } else {
                                            (v + 2.5f * dt).coerceAtMost(revCap)
                                        }
                                        targetRpm = (1050 + (kotlin.math.abs(v) * (100f + 75f * effGas)).toInt()).coerceIn(950, 5800)
                                    } else if (state.creepEnabled) {
                                        val revCreep = -4.5f
                                        v = if (v > revCreep) (v - 4.8f * dt).coerceAtLeast(revCreep) else (v + 4.0f * dt).coerceAtMost(revCreep)
                                        creepingNow = true
                                        targetRpm = 980
                                    } else {
                                        v = (v + 5.0f * dt).coerceAtMost(0f)
                                        targetRpm = 880
                                    }
                                }
                                else -> {
                                    val gearCap = minOf(mg.maxSpeedKmh, maxForward)
                                    val softGearCap = gearCap * (0.40f + 0.60f * effGas)
                                    if (state.isGasPressed) {
                                        val lugFactor = if (v < mg.minSweetKmh) 0.55f else 1.0f
                                        if (v < softGearCap) {
                                            v = (v + mg.accelRate * lugFactor * gasCurve * dt).coerceAtMost(softGearCap)
                                        } else {
                                            v = (v - 2.0f * dt).coerceAtLeast(softGearCap)
                                        }
                                        val ratio = (v / gearCap).coerceIn(0.18f, 1.0f)
                                        targetRpm = (1050 + (ratio * (2400f + 2700f * effGas)).toInt()).coerceIn(900, 6400)
                                    } else if (state.creepEnabled && mg == ManualGear.G1) {
                                        val creep1 = 6.5f
                                        if (v < creep1) {
                                            v = (v + 5.5f * dt).coerceAtMost(creep1)
                                            creepingNow = true
                                        } else {
                                            v = (v - 5.2f * dt).coerceAtLeast(creep1)
                                            if (v <= creep1 + 0.5f) creepingNow = true
                                        }
                                        targetRpm = 1020
                                    } else {
                                        val engBrake = (7.2f - mg.gearNumber * 0.8f).coerceAtLeast(3.2f)
                                        v = (v - engBrake * dt).coerceAtLeast(0f)
                                        val ratio = (v / gearCap).coerceIn(0f, 1f)
                                        targetRpm = (850 + (ratio * 4200f).toInt()).coerceIn(850, 5800)
                                    }
                                }
                            }
                        }

                        // Physical car-to-car gentle bumper cushion ONLY when creeping slowly without throttle
                        if (!state.isGasPressed && blockedAhead != null &&
                            (blockedAhead.distanceAlongRoute - state.driverDistanceMeters) in 5.2..10.5 &&
                            v in 0.5f..15f && v > blockedAhead.currentSpeedKmh + 1.5f
                        ) {
                            v = (blockedAhead.currentSpeedKmh + 0.5f).coerceAtLeast(0f)
                            creepingNow = false
                        }

                        nextSpeedKmh = v
                        // Hydraulic steering rack lag + speed-sensitive Ackermann lateral physics
                        nextRackAngle = state.frontWheelAngle + (nextSteer - state.frontWheelAngle) * 0.22f
                        val fwdMs = v / 3.6
                        val maxSteerRad = (0.38 * state.steeringSensitivity.multiplier) / (1.0 + (kotlin.math.abs(v) / 45.0))
                        val lateralDelta = fwdMs * kotlin.math.sin(nextRackAngle * maxSteerRad) * dt
                        nextLaneOffset = (state.driverLaneOffsetMeters + lateralDelta).coerceIn(-9.6, 5.6)
                    }

                    // ADAS Active Monitoring (FCW, AEB when not actively flooring gas, Red Light, Overspeed, Lane Keep Assist)
                    if (state.adasEnabled && !state.autopilotEnabled) {
                        if (blockedAhead != null) {
                            val gap = blockedAhead.distanceAlongRoute - state.driverDistanceMeters
                            val relSpeed = nextSpeedKmh - blockedAhead.currentSpeedKmh
                            if (gap < 16.0 && relSpeed > 10f) {
                                adasLevel = AdasAlertLevel.CRITICAL_AEB
                                adasMsg = if (state.adasAutoBrakeEnabled && !state.isGasPressed) {
                                    "AEB BRAKE • ${blockedAhead.type.shortLabel} ${gap.toInt()}m"
                                } else {
                                    "BRAKE NOW • ${blockedAhead.type.shortLabel} ${gap.toInt()}m"
                                }
                                if (state.adasAutoBrakeEnabled && !state.isGasPressed) {
                                    nextAutoBrake = true
                                    nextSpeedKmh = (nextSpeedKmh - 42f * dt).coerceAtLeast(blockedAhead.currentSpeedKmh.coerceAtLeast(0f))
                                    creepingNow = false
                                }
                            } else if (gap < 28.0 && relSpeed > 6f) {
                                adasLevel = AdasAlertLevel.CAUTION
                                adasMsg = "FCW • ${blockedAhead.type.shortLabel} ahead (${gap.toInt()}m)"
                            }
                        }

                        // Red Signal Warning
                        if (nextSigColor == TrafficSignalColor.RED && distToJunction != null && distToJunction in 3.0..38.0 && nextSpeedKmh > 12f) {
                            adasLevel = AdasAlertLevel.CRITICAL_AEB
                            adasMsg = "RED SIGNAL AHEAD (${distToJunction.toInt()}m)"
                        } else if (nextSpeedKmh > speedLimit + 8f) {
                            adasLevel = if (adasLevel == AdasAlertLevel.CRITICAL_AEB) adasLevel else AdasAlertLevel.CAUTION
                            adasMsg = adasMsg ?: "OVERSPEED • Limit $speedLimit km/h"
                        }

                        // Lane Keep / Lane Departure Warning
                        if (nextLaneOffset > -0.8 && nextTurnSignal != TurnSignalMode.RIGHT && nextSpeedKmh > 10f) {
                            adasLevel = if (adasLevel == AdasAlertLevel.CRITICAL_AEB) adasLevel else AdasAlertLevel.CAUTION
                            adasMsg = adasMsg ?: "LDW • Crossing Center Median"
                            if (state.adasLaneKeepEnabled && !state.isSteeringTouched) {
                                nextLaneOffset = (nextLaneOffset - 2.2 * dt).coerceAtLeast(-2.6)
                            }
                        } else if (nextLaneOffset < -8.2 && nextTurnSignal != TurnSignalMode.LEFT && nextSpeedKmh > 10f) {
                            adasLevel = if (adasLevel == AdasAlertLevel.CRITICAL_AEB) adasLevel else AdasAlertLevel.CAUTION
                            adasMsg = adasMsg ?: "LDW • Road Shoulder Drift"
                            if (state.adasLaneKeepEnabled && !state.isSteeringTouched) {
                                nextLaneOffset = (nextLaneOffset + 2.2 * dt).coerceAtMost(-7.0)
                            }
                        }
                    }

                    val smoothRpm = (state.engineRpm + (targetRpm - state.engineRpm) * 0.22f).toInt().coerceIn(800, 6500)
                    val speedMs = (nextSpeedKmh / 3.6) * dt * state.driveSpeedMultiplier
                    val nextDist = (state.driverDistanceMeters + speedMs).coerceIn(0.0, track.totalDistanceMeters)
                    val arrived = nextDist >= track.totalDistanceMeters - 8.0 && nextSpeedKmh >= 0f

                    // Collision / Accident Detection (vehicles, oncoming traffic, pedestrians & roadside barriers)
                    var detectedAccident: AccidentReport? = null
                    if (!arrived && !state.autopilotEnabled && kotlin.math.abs(nextSpeedKmh) > 8f) {
                        val hitAgent = nextAgents.firstOrNull { agent ->
                            val dz = agent.distanceAlongRoute - nextDist
                            val longHit = if (nextSpeedKmh >= 0f) {
                                val frontReach = when (agent.type) {
                                    TrafficEntityType.TRUCK, TrafficEntityType.BUS -> 5.4
                                    TrafficEntityType.PEDESTRIAN -> 3.0
                                    else -> 4.4
                                }
                                dz in -1.2..frontReach
                            } else {
                                dz in -4.4..1.2
                            }
                            if (!longHit) return@firstOrNull false
                            val latWidth = when (agent.type) {
                                TrafficEntityType.TRUCK, TrafficEntityType.BUS -> 2.35
                                TrafficEntityType.PEDESTRIAN -> 1.30
                                TrafficEntityType.BIKE, TrafficEntityType.BIKE_CARGO -> 1.50
                                else -> 1.95
                            }
                            if (kotlin.math.abs(agent.laneOffsetMeters - nextLaneOffset) >= latWidth) return@firstOrNull false
                            val agentSignedSpeed = agent.currentSpeedKmh * agent.direction
                            val closingSpeed = kotlin.math.abs(nextSpeedKmh - agentSignedSpeed)
                            closingSpeed > 11f || agent.direction < 0 || agent.type == TrafficEntityType.PEDESTRIAN
                        }
                        if (hitAgent != null) {
                            val impactSpeed = kotlin.math.abs(nextSpeedKmh).toInt().coerceAtLeast(12)
                            detectedAccident = AccidentReport(
                                title = "ACCIDENTED! Hit ${hitAgent.type.displayName}",
                                details = "Impact at $impactSpeed km/h • Auto-hazard lights ON",
                                impactSpeedKmh = impactSpeed,
                                entityName = hitAgent.type.displayName
                            )
                        } else if ((nextLaneOffset <= -9.35 || nextLaneOffset >= 5.35) && kotlin.math.abs(nextSpeedKmh) > 30f) {
                            val impactSpeed = kotlin.math.abs(nextSpeedKmh).toInt()
                            detectedAccident = AccidentReport(
                                title = "ACCIDENTED! Roadside Crash",
                                details = "Off-road barrier impact at $impactSpeed km/h",
                                impactSpeedKmh = impactSpeed,
                                entityName = "Roadside Barrier"
                            )
                        }
                    }

                    if (detectedAccident != null) {
                        soundAndVoice.playCrashImpactSound(state.voiceConfig.soundEffectsEnabled)
                        soundAndVoice.speakAccidentAlert(
                            entityName = detectedAccident.entityName,
                            speedKmh = detectedAccident.impactSpeedKmh,
                            config = state.voiceConfig
                        )
                        val poseCrash = TrafficSimulator.interpolateSmoothPose(track, nextDist)
                        val crashPos = TrafficSimulator.offsetLatLng(poseCrash.point, poseCrash.bearingDeg, nextLaneOffset)
                        _uiState.update { cur ->
                            cur.copy(
                                trafficAgents = nextAgents,
                                congestionBySegment = nextCongestion,
                                simClockSeconds = simTimeSec,
                                driverDistanceMeters = nextDist,
                                driverLaneOffsetMeters = nextLaneOffset,
                                driverPoint = crashPos,
                                driverSpeedKmh = 0f,
                                engineRpm = 620,
                                gearMode = GearMode.PARK,
                                manualGear = ManualGear.NEUTRAL,
                                isGasPressed = false,
                                isBrakePressed = false,
                                gasPedalLevel = 0f,
                                brakePedalLevel = 0f,
                                autoGasActive = false,
                                autoBrakeActive = false,
                                isCreeping = false,
                                autopilotEnabled = false,
                                cruiseControlEnabled = false,
                                isAutoCruise = false,
                                turnSignal = TurnSignalMode.HAZARD,
                                blinkPhaseOn = true,
                                adasAlertLevel = AdasAlertLevel.CRITICAL_AEB,
                                adasAlertMessage = detectedAccident.title,
                                accidentReport = detectedAccident,
                                accidentCount = cur.accidentCount + 1,
                                impactFlashAlpha = 1f,
                                mapCenter = if (cur.followDriverCamera) crashPos else cur.mapCenter
                            )
                        }
                        continue
                    }

                    if (arrived && state.autopilotEnabled) {
                        nextTurnSignal = TurnSignalMode.HAZARD
                        nextAutoBrake = true
                        nextAutoGas = false
                        nextAutopilotAction = "Arrived • Parked with Hazards"
                    }
                    val pose = TrafficSimulator.interpolateSmoothPose(track, nextDist)
                    val offsetPos = TrafficSimulator.offsetLatLng(pose.point, pose.bearingDeg, nextLaneOffset)
                    val targetVisualBearing = (pose.bearingDeg + nextRackAngle * 14f + 360f) % 360f
                    val bearingStep = TrafficSimulator.normalizeAngleDelta(state.driverBearingDeg, targetVisualBearing)
                    val visualBearing = (state.driverBearingDeg + bearingStep * 0.28f + 360f) % 360f

                    val nextStep = track.steps.firstOrNull { it.cumulativeStartMeters > nextDist + 10.0 }
                        ?: track.steps.lastOrNull()
                    val distToNext = if (nextStep != null) {
                        (nextStep.cumulativeStartMeters - nextDist).coerceAtLeast(0.0)
                    } else 0.0

                    // Audio & Voice Triggers
                    if (nextTurnSignal != TurnSignalMode.OFF && blinkOn != prevBlinkOn) {
                        soundAndVoice.playIndicatorTick(state.voiceConfig.soundEffectsEnabled, blinkOn)
                    }
                    if (adasLevel == AdasAlertLevel.CRITICAL_AEB && tickCounter % 16 == 0) {
                        soundAndVoice.playAebWarningBeep(state.voiceConfig.soundEffectsEnabled)
                        adasMsg?.let { soundAndVoice.speakHazardAlert(it, state.voiceConfig) }
                    }
                    val isReversing = if (state.transmissionType == TransmissionType.MANUAL) {
                        nextManualGear == ManualGear.REVERSE
                    } else state.gearMode == GearMode.REVERSE
                    if (isReversing && rearHazard != null && rearHazard.distanceAheadMeters <= 12) {
                        val beepEvery = if (rearHazard.distanceAheadMeters <= 5) 6 else 14
                        if (tickCounter % beepEvery == 0) {
                            soundAndVoice.playReverseBeep(state.voiceConfig.soundEffectsEnabled)
                        }
                    }
                    if (arrived) {
                        soundAndVoice.speakTurnPrompt(
                            stepKey = "arrive_${track.totalDistanceMeters.toInt()}",
                            maneuver = ManeuverType.ARRIVE,
                            roadName = state.toPlace.name,
                            distanceMeters = 0,
                            config = state.voiceConfig
                        )
                    } else if (nextStep != null && distToNext <= state.voiceConfig.announceDistanceMeters) {
                        soundAndVoice.speakTurnPrompt(
                            stepKey = "step_${nextStep.startPointIndex}_${nextStep.maneuverType.name}",
                            maneuver = nextStep.maneuverType,
                            roadName = nextStep.roadName,
                            distanceMeters = distToNext.toInt().coerceAtLeast(10),
                            config = state.voiceConfig
                        )
                    }

                    _uiState.update { cur ->
                        cur.copy(
                            trafficAgents = nextAgents,
                            congestionBySegment = nextCongestion,
                            simClockSeconds = simTimeSec,
                            steeringInput = nextSteer,
                            frontWheelAngle = nextRackAngle,
                            driverLaneOffsetMeters = nextLaneOffset,
                            driverDistanceMeters = nextDist,
                            driverPoint = offsetPos,
                            driverBearingDeg = visualBearing,
                            driverSpeedKmh = if (arrived && state.autopilotEnabled) 0f else nextSpeedKmh,
                            engineRpm = smoothRpm,
                            manualGear = nextManualGear,
                            gasPedalLevel = nextGasLevel,
                            brakePedalLevel = nextBrakeLevel,
                            autoGasActive = nextAutoGas,
                            autoBrakeActive = nextAutoBrake,
                            isCreeping = creepingNow,
                            turnSignal = nextTurnSignal,
                            blinkPhaseOn = blinkOn,
                            blindSpotStatus = blindSpot,
                            adasAlertLevel = adasLevel,
                            adasAlertMessage = adasMsg,
                            impactFlashAlpha = nextFlashAlpha,
                            autopilotAction = nextAutopilotAction,
                            upcomingSignalColor = nextSigColor,
                            upcomingSignalDistanceMeters = distToJunction?.toInt()?.coerceAtLeast(0),
                            currentSpeedLimitKmh = speedLimit,
                            rearHazard = rearHazard,
                            currentStep = nextStep,
                            distanceToNextStepMeters = distToNext,
                            nearbyHazard = hazard,
                            hasArrived = arrived,
                            mapCenter = if (cur.followDriverCamera) offsetPos else cur.mapCenter
                        )
                    }
                } else {
                    val blinkOn = (tickCounter / 10) % 2 == 0
                    _uiState.update { cur ->
                        cur.copy(
                            trafficAgents = nextAgents,
                            congestionBySegment = nextCongestion,
                            simClockSeconds = tickCounter * dt.toDouble(),
                            blinkPhaseOn = blinkOn
                        )
                    }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundAndVoice.release()
    }

    private fun computeRouteMidpoint(track: RouteTrack): LatLngPoint {
        if (track.points.isEmpty()) return LatLngPoint(24.86, 67.03)
        var minLat = Double.MAX_VALUE
        var maxLat = -Double.MAX_VALUE
        var minLng = Double.MAX_VALUE
        var maxLng = -Double.MAX_VALUE
        track.points.forEach {
            if (it.lat < minLat) minLat = it.lat
            if (it.lat > maxLat) maxLat = it.lat
            if (it.lng < minLng) minLng = it.lng
            if (it.lng > maxLng) maxLng = it.lng
        }
        return LatLngPoint((minLat + maxLat) / 2.0, (minLng + maxLng) / 2.0)
    }

    private fun computeFitZoom(track: RouteTrack): Float {
        val distKm = track.totalDistanceMeters / 1000.0
        return when {
            distKm < 1.5 -> 15.0f
            distKm < 4.0 -> 13.8f
            distKm < 9.0 -> 12.8f
            distKm < 20.0 -> 11.7f
            distKm < 50.0 -> 10.5f
            else -> 9.2f
        }
    }
}
