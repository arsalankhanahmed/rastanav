package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Geocoder
import android.util.LruCache
import com.example.BuildConfig
import com.example.model.JunctionFeature
import com.example.model.LatLngPoint
import com.example.model.ManeuverType
import com.example.model.PlaceSuggestion
import com.example.model.RoadBuilding
import com.example.model.RoutePreset
import com.example.model.RouteStep
import com.example.model.RouteTrack
import com.example.simulation.TrafficSimulator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

object SampleRoutes {
    val presets: List<RoutePreset> = listOf(
        RoutePreset(
            title = "Saddar → Clifton Beach",
            subtitle = "Karachi • Shahrah-e-Faisal & Clifton Rd",
            from = PlaceSuggestion(
                id = "khi_saddar",
                name = "Empress Market, Saddar",
                subtitle = "Karachi, Sindh",
                point = LatLngPoint(24.8622, 67.0285)
            ),
            to = PlaceSuggestion(
                id = "khi_clifton",
                name = "Sea View, Clifton Block 4",
                subtitle = "Karachi, Sindh",
                point = LatLngPoint(24.7937, 67.0308)
            )
        ),
        RoutePreset(
            title = "Anarkali → Liberty Market",
            subtitle = "Lahore • Mall Rd & Main Blvd Gulberg",
            from = PlaceSuggestion(
                id = "lhr_anarkali",
                name = "Anarkali Bazaar",
                subtitle = "Lahore, Punjab",
                point = LatLngPoint(31.5698, 74.3106)
            ),
            to = PlaceSuggestion(
                id = "lhr_liberty",
                name = "Liberty Chowk, Gulberg III",
                subtitle = "Lahore, Punjab",
                point = LatLngPoint(31.5117, 74.3435)
            )
        ),
        RoutePreset(
            title = "Blue Area → F-10 Markaz",
            subtitle = "Islamabad • Jinnah Ave & Margalla Rd",
            from = PlaceSuggestion(
                id = "isb_blue",
                name = "Centaurus Mall, Blue Area",
                subtitle = "Islamabad",
                point = LatLngPoint(33.7077, 73.0498)
            ),
            to = PlaceSuggestion(
                id = "isb_f10",
                name = "F-10 Markaz",
                subtitle = "Islamabad",
                point = LatLngPoint(33.6967, 73.0128)
            )
        ),
        RoutePreset(
            title = "Shahrah-e-Faisal → Gulshan",
            subtitle = "Karachi • Nursery to NIPA Chowrangi",
            from = PlaceSuggestion(
                id = "khi_nursery",
                name = "Nursery Flyover",
                subtitle = "Shahrah-e-Faisal, Karachi",
                point = LatLngPoint(24.8615, 67.0644)
            ),
            to = PlaceSuggestion(
                id = "khi_nipa",
                name = "NIPA Chowrangi, Gulshan",
                subtitle = "Karachi, Sindh",
                point = LatLngPoint(24.9177, 67.0971)
            )
        )
    )

    val knownPlaces: List<PlaceSuggestion> = listOf(
        presets[0].from,
        presets[0].to,
        presets[1].from,
        presets[1].to,
        presets[2].from,
        presets[2].to,
        presets[3].from,
        presets[3].to,
        PlaceSuggestion("khi_nazimabad", "Nazimabad No. 7", "Karachi, Sindh", LatLngPoint(24.9145, 67.0332)),
        PlaceSuggestion("khi_dha", "DHA Phase 6 Bukhari Commercial", "Karachi, Sindh", LatLngPoint(24.7995, 67.0680)),
        PlaceSuggestion("khi_jinnah_airport", "Jinnah International Airport", "Karachi, Sindh", LatLngPoint(24.9065, 67.1608)),
        PlaceSuggestion("khi_tariq_road", "Tariq Road, PECHS", "Karachi, Sindh", LatLngPoint(24.8719, 67.0598)),
        PlaceSuggestion("khi_bahadurabad", "Bahadurabad Chowrangi", "Karachi, Sindh", LatLngPoint(24.8825, 67.0694)),
        PlaceSuggestion("khi_johar", "Gulistan-e-Johar Block 13", "Karachi, Sindh", LatLngPoint(24.9204, 67.1293)),
        PlaceSuggestion("khi_teen_talwar", "Teen Talwar, Clifton", "Karachi, Sindh", LatLngPoint(24.8358, 67.0324)),
        PlaceSuggestion("khi_luckyone", "LuckyOne Mall, FB Area", "Karachi, Sindh", LatLngPoint(24.9325, 67.0873)),
        PlaceSuggestion("khi_dolmen_clifton", "Dolmen Mall Clifton", "Karachi, Sindh", LatLngPoint(24.8024, 67.0298)),
        PlaceSuggestion("khi_korangi", "Korangi Crossing", "Karachi, Sindh", LatLngPoint(24.8315, 67.1264)),
        PlaceSuggestion("khi_north_naz", "Five Star Chowrangi, North Nazimabad", "Karachi, Sindh", LatLngPoint(24.9412, 67.0439)),
        PlaceSuggestion("khi_bahria", "Bahria Town Karachi Gate", "Karachi, Sindh", LatLngPoint(25.0046, 67.3113)),
        PlaceSuggestion("lhr_dha", "DHA Phase 5", "Lahore, Punjab", LatLngPoint(31.4622, 74.4071)),
        PlaceSuggestion("lhr_johar", "Emporium Mall, Johar Town", "Lahore, Punjab", LatLngPoint(31.4673, 74.2660)),
        PlaceSuggestion("lhr_airport", "Allama Iqbal International Airport", "Lahore, Punjab", LatLngPoint(31.5216, 74.4036)),
        PlaceSuggestion("lhr_model_town", "Model Town Park", "Lahore, Punjab", LatLngPoint(31.4836, 74.3257)),
        PlaceSuggestion("lhr_bahria", "Bahria Town Lahore", "Lahore, Punjab", LatLngPoint(31.3679, 74.1815)),
        PlaceSuggestion("isb_f6", "F-6 Super Market", "Islamabad", LatLngPoint(33.7302, 73.0764)),
        PlaceSuggestion("isb_f7", "Jinnah Super, F-7 Markaz", "Islamabad", LatLngPoint(33.7215, 73.0561)),
        PlaceSuggestion("isb_airport", "Islamabad International Airport", "Islamabad", LatLngPoint(33.5490, 72.8260)),
        PlaceSuggestion("rwp_saddar", "Saddar, Rawalpindi", "Rawalpindi, Punjab", LatLngPoint(33.5973, 73.0479)),
        PlaceSuggestion("rwp_bahria", "Bahria Town Phase 7", "Rawalpindi, Punjab", LatLngPoint(33.4926, 73.1128))
    )
}

class MapRepository(
    private val appContext: Context? = null
) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val tileMemoryCache = object : LruCache<String, Bitmap>(160) {}

    fun hasValidGoogleMapsKey(): Boolean {
        val key = BuildConfig.MAPS_API_KEY
        return key.isNotBlank() && key != "MY_GOOGLE_MAPS_API_KEY"
    }

    suspend fun fetchMapTile(z: Int, x: Int, y: Int): Bitmap? = withContext(Dispatchers.IO) {
        val cacheKey = "$z/$x/$y"
        tileMemoryCache.get(cacheKey)?.let { return@withContext it }

        val urls = listOf(
            "https://basemaps.cartocdn.com/rastertiles/voyager/$z/$x/$y@2x.png",
            "https://tile.openstreetmap.org/$z/$x/$y.png"
        )

        for (url in urls) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "RastaNav-Android/1.0")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val bytes = response.body?.bytes()
                        if (bytes != null && bytes.isNotEmpty()) {
                            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            if (bmp != null) {
                                tileMemoryCache.put(cacheKey, bmp)
                                return@withContext bmp
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Try fallback tile provider
            }
        }
        null
    }

    suspend fun searchPlaces(query: String, nearPoint: LatLngPoint? = null): List<PlaceSuggestion> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        val sortedKnown = if (nearPoint != null) {
            SampleRoutes.knownPlaces.sortedBy {
                TrafficSimulator.haversineMeters(nearPoint, it.point)
            }
        } else {
            SampleRoutes.knownPlaces
        }

        if (trimmed.length < 2) {
            if (nearPoint == null) return@withContext sortedKnown
            val nearbyReal = mutableListOf<PlaceSuggestion>()
            try {
                val url = "https://photon.komoot.io/reverse?lat=${nearPoint.lat}&lon=${nearPoint.lng}&limit=10"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "RastaNav-Android/1.0 (contact@rastanav.app)")
                    .build()
                client.newCall(req).execute().use { response ->
                    if (response.isSuccessful) {
                        val json = JSONObject(response.body?.string().orEmpty())
                        val features = json.optJSONArray("features")
                        if (features != null) {
                            for (i in 0 until features.length()) {
                                val feat = features.optJSONObject(i) ?: continue
                                val geom = feat.optJSONObject("geometry") ?: continue
                                val coords = geom.optJSONArray("coordinates") ?: continue
                                if (coords.length() < 2) continue
                                val lon = coords.optDouble(0, Double.NaN)
                                val lat = coords.optDouble(1, Double.NaN)
                                if (lat.isNaN() || lon.isNaN()) continue
                                val props = feat.optJSONObject("properties") ?: continue
                                val name = props.optString("name").ifBlank { props.optString("street") }
                                if (name.isBlank()) continue
                                val sub = listOfNotNull(
                                    props.optString("district").takeIf { it.isNotBlank() && it != name },
                                    props.optString("city").takeIf { it.isNotBlank() && it != name },
                                    props.optString("country").takeIf { it.isNotBlank() }
                                ).distinct().joinToString(", ")
                                nearbyReal.add(
                                    PlaceSuggestion(
                                        id = "near_${props.optString("osm_id", i.toString())}_$i",
                                        name = name,
                                        subtitle = sub.ifBlank { "Nearby • ${"%.4f".format(lat)}, ${"%.4f".format(lon)}" },
                                        point = LatLngPoint(lat, lon)
                                    )
                                )
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Fall back to sortedKnown gracefully
            }
            return@withContext (nearbyReal + sortedKnown).distinctBy {
                "${it.name.lowercase()}_${"%.3f".format(it.point.lat)}_${"%.3f".format(it.point.lng)}"
            }.take(24)
        }

        val localMatches = sortedKnown.filter {
            it.name.contains(trimmed, ignoreCase = true) ||
                it.subtitle.contains(trimmed, ignoreCase = true)
        }

        // Check direct "lat, lng" coordinate input
        val coordMatch = Regex("""^\s*(-?\d+(?:\.\d+)?)\s*[, ]\s*(-?\d+(?:\.\d+)?)\s*$""").find(trimmed)
        if (coordMatch != null) {
            val cLat = coordMatch.groupValues[1].toDoubleOrNull()
            val cLng = coordMatch.groupValues[2].toDoubleOrNull()
            if (cLat != null && cLng != null && cLat in -90.0..90.0 && cLng in -180.0..180.0) {
                val pt = LatLngPoint(cLat, cLng)
                val label = reverseGeocodeShort(pt) ?: "Custom Coordinates"
                return@withContext listOf(
                    PlaceSuggestion(
                        id = "coord_${cLat}_${cLng}",
                        name = label,
                        subtitle = "${"%.5f".format(cLat)}, ${"%.5f".format(cLng)}",
                        point = pt
                    )
                ) + localMatches
            }
        }

        val encoded = URLEncoder.encode(trimmed, "UTF-8")

        val photonJob = async {
            val list = mutableListOf<PlaceSuggestion>()
            try {
                val biasParams = if (nearPoint != null) "&lat=${nearPoint.lat}&lon=${nearPoint.lng}" else ""
                val photonUrl = "https://photon.komoot.io/api/?q=$encoded&limit=15$biasParams"
                val req = Request.Builder()
                    .url(photonUrl)
                    .header("User-Agent", "RastaNav-Android/1.0 (contact@rastanav.app)")
                    .build()
                client.newCall(req).execute().use { response ->
                    if (response.isSuccessful) {
                        val json = JSONObject(response.body?.string().orEmpty())
                        val features = json.optJSONArray("features")
                        if (features != null) {
                            for (i in 0 until features.length()) {
                                val feat = features.optJSONObject(i) ?: continue
                                val geom = feat.optJSONObject("geometry") ?: continue
                                val coords = geom.optJSONArray("coordinates") ?: continue
                                if (coords.length() < 2) continue
                                val lon = coords.optDouble(0, Double.NaN)
                                val lat = coords.optDouble(1, Double.NaN)
                                if (lat.isNaN() || lon.isNaN()) continue
                                val props = feat.optJSONObject("properties") ?: continue
                                val name = props.optString("name").ifBlank {
                                    props.optString("street")
                                }.ifBlank {
                                    props.optString("city")
                                }
                                if (name.isBlank()) continue
                                val subParts = listOfNotNull(
                                    props.optString("street").takeIf { it.isNotBlank() && it != name },
                                    props.optString("district").takeIf { it.isNotBlank() && it != name },
                                    props.optString("city").takeIf { it.isNotBlank() && it != name },
                                    props.optString("state").takeIf { it.isNotBlank() },
                                    props.optString("country").takeIf { it.isNotBlank() }
                                ).distinct()
                                val osmId = props.optString("osm_id", i.toString())
                                list.add(
                                    PlaceSuggestion(
                                        id = "ph_${osmId}_$i",
                                        name = name,
                                        subtitle = subParts.joinToString(", ").ifBlank {
                                            "${"%.4f".format(lat)}, ${"%.4f".format(lon)}"
                                        },
                                        point = LatLngPoint(lat, lon)
                                    )
                                )
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Ignore Photon error
            }
            list
        }

        val nominatimJob = async {
            val list = mutableListOf<PlaceSuggestion>()
            try {
                val nomUrl = "https://nominatim.openstreetmap.org/search?format=json&q=$encoded&limit=12&addressdetails=1"
                val request = Request.Builder()
                    .url(nomUrl)
                    .header("User-Agent", "RastaNav-Android/1.0 (contact@rastanav.app)")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string().orEmpty()
                        val array = JSONArray(body)
                        for (i in 0 until array.length()) {
                            val item = array.getJSONObject(i)
                            val displayName = item.optString("display_name")
                            val lat = item.optDouble("lat", Double.NaN)
                            val lon = item.optDouble("lon", Double.NaN)
                            if (!lat.isNaN() && !lon.isNaN() && displayName.isNotBlank()) {
                                val parts = displayName.split(",").map { it.trim() }
                                val title = parts.firstOrNull().orEmpty().ifBlank { displayName }
                                val sub = parts.drop(1).take(3).joinToString(", ")
                                list.add(
                                    PlaceSuggestion(
                                        id = "nom_${item.optString("place_id", i.toString())}",
                                        name = title,
                                        subtitle = sub.ifBlank { "${"%.4f".format(lat)}, ${"%.4f".format(lon)}" },
                                        point = LatLngPoint(lat, lon)
                                    )
                                )
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Ignore Nominatim error
            }
            list
        }

        val androidGeoJob = async {
            val list = mutableListOf<PlaceSuggestion>()
            val ctx = appContext
            if (ctx != null && Geocoder.isPresent()) {
                try {
                    val geocoder = Geocoder(ctx, Locale.getDefault())
                    @Suppress("DEPRECATION")
                    val addrs = geocoder.getFromLocationName(trimmed, 8).orEmpty()
                    addrs.forEachIndexed { idx, a ->
                        val title = a.featureName?.takeIf { it.isNotBlank() }
                            ?: a.thoroughfare?.takeIf { it.isNotBlank() }
                            ?: a.locality?.takeIf { it.isNotBlank() }
                            ?: trimmed
                        val sub = listOfNotNull(
                            a.subLocality?.takeIf { it.isNotBlank() && it != title },
                            a.locality?.takeIf { it.isNotBlank() && it != title },
                            a.adminArea?.takeIf { it.isNotBlank() },
                            a.countryName?.takeIf { it.isNotBlank() }
                        ).distinct().joinToString(", ")
                        list.add(
                            PlaceSuggestion(
                                id = "geo_${idx}_${a.latitude}_${a.longitude}",
                                name = title,
                                subtitle = sub.ifBlank { "${"%.4f".format(a.latitude)}, ${"%.4f".format(a.longitude)}" },
                                point = LatLngPoint(a.latitude, a.longitude)
                            )
                        )
                    }
                } catch (_: Exception) {
                    // Ignore native geocoder error
                }
            }
            list
        }

        val googleGeoJob = async {
            val list = mutableListOf<PlaceSuggestion>()
            if (hasValidGoogleMapsKey()) {
                try {
                    val gUrl = "https://maps.googleapis.com/maps/api/geocode/json?address=$encoded&key=${BuildConfig.MAPS_API_KEY}"
                    val req = Request.Builder().url(gUrl).build()
                    client.newCall(req).execute().use { response ->
                        if (response.isSuccessful) {
                            val json = JSONObject(response.body?.string().orEmpty())
                            val results = json.optJSONArray("results")
                            if (results != null) {
                                for (i in 0 until results.length()) {
                                    val r = results.optJSONObject(i) ?: continue
                                    val formatted = r.optString("formatted_address")
                                    val loc = r.optJSONObject("geometry")?.optJSONObject("location") ?: continue
                                    val lat = loc.optDouble("lat", Double.NaN)
                                    val lng = loc.optDouble("lng", Double.NaN)
                                    if (!lat.isNaN() && !lng.isNaN() && formatted.isNotBlank()) {
                                        val parts = formatted.split(",").map { it.trim() }
                                        list.add(
                                            PlaceSuggestion(
                                                id = "ggeo_${r.optString("place_id", i.toString())}",
                                                name = parts.firstOrNull().orEmpty().ifBlank { formatted },
                                                subtitle = parts.drop(1).joinToString(", "),
                                                point = LatLngPoint(lat, lng)
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                } catch (_: Exception) {
                    // Ignore Google geocode error
                }
            }
            list
        }

        val allBatches = awaitAll(photonJob, nominatimJob, androidGeoJob, googleGeoJob)
        val combined = (allBatches.flatten() + localMatches).distinctBy {
            "${it.name.lowercase()}_${"%.3f".format(it.point.lat)}_${"%.3f".format(it.point.lng)}"
        }
        combined.ifEmpty { localMatches }.take(28)
    }

    suspend fun fetchOriginalRoute(
        from: LatLngPoint,
        to: LatLngPoint,
        preferGoogleDirections: Boolean
    ): RouteTrack = withContext(Dispatchers.IO) {
        if (preferGoogleDirections && hasValidGoogleMapsKey()) {
            fetchGoogleDirectionsRoute(from, to)?.let { return@withContext it }
        }
        fetchOsrmRoute(from, to)?.let { return@withContext it }
        buildOfflineFallbackRoute(from, to)
    }

    private fun fetchGoogleDirectionsRoute(from: LatLngPoint, to: LatLngPoint): RouteTrack? {
        return try {
            val url = "https://maps.googleapis.com/maps/api/directions/json" +
                "?origin=${from.lat},${from.lng}" +
                "&destination=${to.lat},${to.lng}" +
                "&mode=driving&departure_time=now" +
                "&key=${BuildConfig.MAPS_API_KEY}"
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val json = JSONObject(response.body?.string().orEmpty())
                if (json.optString("status") != "OK") return null
                val route = json.getJSONArray("routes").getJSONObject(0)
                val leg = route.getJSONArray("legs").getJSONObject(0)

                val encodedOverview = route.getJSONObject("overview_polyline").getString("points")
                val points = decodeGooglePolyline(encodedOverview)
                if (points.size < 2) return null

                val cumDistances = TrafficSimulator.buildCumulativeDistances(points)
                val totalDistance = leg.getJSONObject("distance").optDouble("value", cumDistances.last())
                val trafficDurationObj = leg.optJSONObject("duration_in_traffic")
                val durationSec = trafficDurationObj?.optDouble("value")
                    ?: leg.getJSONObject("duration").optDouble("value", totalDistance / 9.0)

                val stepsJson = leg.getJSONArray("steps")
                val steps = mutableListOf<RouteStep>()
                var runningDist = 0.0
                for (i in 0 until stepsJson.length()) {
                    val s = stepsJson.getJSONObject(i)
                    val rawHtml = s.optString("html_instructions", "Continue on route")
                    val cleanInst = rawHtml.replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").trim()
                    val stepDist = s.getJSONObject("distance").optDouble("value", 100.0)
                    val maneuverStr = s.optString("maneuver", "")
                    val startLoc = s.getJSONObject("start_location")
                    val startPt = LatLngPoint(startLoc.getDouble("lat"), startLoc.getDouble("lng"))
                    val idx = findNearestPointIndex(points, startPt)
                    steps.add(
                        RouteStep(
                            instruction = cleanInst.ifBlank { "Continue straight" },
                            roadName = extractRoadNameFromInstruction(cleanInst),
                            maneuverType = mapGoogleManeuver(maneuverStr),
                            distanceMeters = stepDist,
                            startPointIndex = idx,
                            cumulativeStartMeters = runningDist
                        )
                    )
                    runningDist += stepDist
                }
                steps.add(
                    RouteStep(
                        instruction = "Arrive at destination",
                        roadName = "Destination",
                        maneuverType = ManeuverType.ARRIVE,
                        distanceMeters = 0.0,
                        startPointIndex = points.lastIndex,
                        cumulativeStartMeters = cumDistances.last()
                    )
                )

                RouteTrack(
                    points = points,
                    cumulativeDistancesMeters = cumDistances,
                    totalDistanceMeters = cumDistances.last(),
                    estimatedDurationSeconds = durationSec,
                    steps = steps,
                    sourceLabel = if (trafficDurationObj != null) "Google Live Traffic Route" else "Google Directions Route",
                    hasLiveTrafficDuration = trafficDurationObj != null
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchOsrmRoute(from: LatLngPoint, to: LatLngPoint): RouteTrack? {
        return try {
            val url = "https://router.project-osrm.org/route/v1/driving/" +
                "${from.lng},${from.lat};${to.lng},${to.lat}" +
                "?overview=full&geometries=geojson&steps=true"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "RastaNav-Android/1.0")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val json = JSONObject(response.body?.string().orEmpty())
                if (json.optString("code") != "Ok") return null
                val route = json.getJSONArray("routes").getJSONObject(0)
                val coords = route.getJSONObject("geometry").getJSONArray("coordinates")
                val points = ArrayList<LatLngPoint>(coords.length())
                for (i in 0 until coords.length()) {
                    val pair = coords.getJSONArray(i)
                    points.add(LatLngPoint(pair.getDouble(1), pair.getDouble(0)))
                }
                if (points.size < 2) return null

                val cumDistances = TrafficSimulator.buildCumulativeDistances(points)
                val durationSec = route.optDouble("duration", cumDistances.last() / 8.5)
                val steps = mutableListOf<RouteStep>()

                val legs = route.optJSONArray("legs")
                if (legs != null && legs.length() > 0) {
                    val stepsArr = legs.getJSONObject(0).optJSONArray("steps")
                    if (stepsArr != null) {
                        var runningDist = 0.0
                        for (i in 0 until stepsArr.length()) {
                            val st = stepsArr.getJSONObject(i)
                            val road = st.optString("name", "").ifBlank { "Main Road" }
                            val dist = st.optDouble("distance", 0.0)
                            val maneuver = st.optJSONObject("maneuver")
                            val type = maneuver?.optString("type", "") ?: ""
                            val modifier = maneuver?.optString("modifier", "") ?: ""
                            val loc = maneuver?.optJSONArray("location")
                            val idx = if (loc != null && loc.length() >= 2) {
                                findNearestPointIndex(points, LatLngPoint(loc.getDouble(1), loc.getDouble(0)))
                            } else 0
                            val mType = mapOsrmManeuver(type, modifier)
                            val instr = buildReadableInstruction(type, modifier, road)
                            steps.add(
                                RouteStep(
                                    instruction = instr,
                                    roadName = road,
                                    maneuverType = mType,
                                    distanceMeters = dist,
                                    startPointIndex = idx,
                                    cumulativeStartMeters = runningDist
                                )
                            )
                            runningDist += dist
                        }
                    }
                }

                if (steps.isEmpty()) {
                    steps.add(
                        RouteStep(
                            instruction = "Follow highlighted road track",
                            roadName = "Primary Route",
                            maneuverType = ManeuverType.STRAIGHT,
                            distanceMeters = cumDistances.last(),
                            startPointIndex = 0,
                            cumulativeStartMeters = 0.0
                        )
                    )
                }

                RouteTrack(
                    points = points,
                    cumulativeDistancesMeters = cumDistances,
                    totalDistanceMeters = cumDistances.last(),
                    estimatedDurationSeconds = durationSec,
                    steps = steps,
                    sourceLabel = "Original Road Track (OSRM)",
                    hasLiveTrafficDuration = false
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun buildOfflineFallbackRoute(from: LatLngPoint, to: LatLngPoint): RouteTrack {
        val points = mutableListOf<LatLngPoint>()
        val segments = 36
        val midLat = (from.lat + to.lat) / 2.0
        val midLng = (from.lng + to.lng) / 2.0
        val offsetLat = (to.lng - from.lng) * 0.14
        val offsetLng = (from.lat - to.lat) * 0.14
        val corner1 = LatLngPoint(
            from.lat + (midLat - from.lat) * 0.65 + offsetLat,
            from.lng + (midLng - from.lng) * 0.35 + offsetLng
        )
        val corner2 = LatLngPoint(
            midLat + (to.lat - midLat) * 0.45 - offsetLat * 0.5,
            midLng + (to.lng - midLng) * 0.65 - offsetLng * 0.5
        )
        val anchors = listOf(from, corner1, corner2, to)
        for (a in 0 until anchors.lastIndex) {
            val p1 = anchors[a]
            val p2 = anchors[a + 1]
            val subCount = segments / (anchors.size - 1)
            for (i in 0 until subCount) {
                val t = i.toDouble() / subCount
                points.add(LatLngPoint(p1.lat + (p2.lat - p1.lat) * t, p1.lng + (p2.lng - p1.lng) * t))
            }
        }
        points.add(to)

        val cumDistances = TrafficSimulator.buildCumulativeDistances(points)
        val totalDist = cumDistances.last()
        val steps = listOf(
            RouteStep("Head onto Main Boulevard", "Main Boulevard", ManeuverType.STRAIGHT, totalDist * 0.35, 0, 0.0),
            RouteStep("Turn towards Link Avenue", "Link Avenue", ManeuverType.SLIGHT_RIGHT, totalDist * 0.35, points.size / 3, totalDist * 0.35),
            RouteStep("Continue onto Destination Rd", "Destination Road", ManeuverType.SLIGHT_LEFT, totalDist * 0.30, (points.size * 2) / 3, totalDist * 0.70),
            RouteStep("Arrive at destination", "Destination", ManeuverType.ARRIVE, 0.0, points.lastIndex, totalDist)
        )
        return RouteTrack(
            points = points,
            cumulativeDistancesMeters = cumDistances,
            totalDistanceMeters = totalDist,
            estimatedDurationSeconds = totalDist / 8.5,
            steps = steps,
            sourceLabel = "Offline Estimated Road Track",
            hasLiveTrafficDuration = false
        )
    }

    private fun decodeGooglePolyline(encoded: String): List<LatLngPoint> {
        val poly = ArrayList<LatLngPoint>()
        var index = 0
        val len = encoded.length
        var lat = 0
        var lng = 0
        while (index < len) {
            var b: Int
            var shift = 0
            var result = 0
            do {
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlat = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
            lat += dlat

            shift = 0
            result = 0
            do {
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlng = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
            lng += dlng

            poly.add(LatLngPoint(lat / 1E5, lng / 1E5))
        }
        return poly
    }

    private fun findNearestPointIndex(points: List<LatLngPoint>, target: LatLngPoint): Int {
        var bestIdx = 0
        var bestScore = Double.MAX_VALUE
        for (i in points.indices) {
            val d = abs(points[i].lat - target.lat) + abs(points[i].lng - target.lng)
            if (d < bestScore) {
                bestScore = d
                bestIdx = i
            }
        }
        return bestIdx
    }

    private fun mapGoogleManeuver(maneuver: String): ManeuverType = when {
        maneuver.contains("roundabout") -> ManeuverType.ROUNDABOUT
        maneuver.contains("uturn") -> ManeuverType.UTURN
        maneuver.contains("slight-left") || maneuver.contains("keep-left") -> ManeuverType.SLIGHT_LEFT
        maneuver.contains("slight-right") || maneuver.contains("keep-right") -> ManeuverType.SLIGHT_RIGHT
        maneuver.contains("left") -> ManeuverType.LEFT
        maneuver.contains("right") -> ManeuverType.RIGHT
        else -> ManeuverType.STRAIGHT
    }

    private fun mapOsrmManeuver(type: String, modifier: String): ManeuverType = when {
        type == "arrive" -> ManeuverType.ARRIVE
        type == "roundabout" || type == "rotary" -> ManeuverType.ROUNDABOUT
        modifier.contains("uturn") -> ManeuverType.UTURN
        modifier.contains("slight left") -> ManeuverType.SLIGHT_LEFT
        modifier.contains("slight right") -> ManeuverType.SLIGHT_RIGHT
        modifier.contains("left") -> ManeuverType.LEFT
        modifier.contains("right") -> ManeuverType.RIGHT
        else -> ManeuverType.STRAIGHT
    }

    private fun buildReadableInstruction(type: String, modifier: String, road: String): String = when (type) {
        "depart" -> "Start on $road"
        "arrive" -> "Arrive at destination"
        "roundabout", "rotary" -> "Enter roundabout onto $road"
        "turn", "end of road", "fork", "on ramp", "off ramp" -> {
            val dir = modifier.replaceFirstChar { it.uppercase() }.ifBlank { "Turn" }
            "$dir onto $road"
        }
        "continue", "new name" -> "Continue onto $road"
        else -> "Follow $road"
    }

    private fun extractRoadNameFromInstruction(inst: String): String {
        val markers = listOf(" onto ", " on ", " toward ", " towards ")
        for (m in markers) {
            val idx = inst.indexOf(m, ignoreCase = true)
            if (idx >= 0) {
                return inst.substring(idx + m.length).take(36).trim()
            }
        }
        return inst.take(28)
    }

    fun buildRouteJunctions(track: RouteTrack): List<JunctionFeature> {
        val result = mutableListOf<JunctionFeature>()
        track.steps.forEachIndexed { idx, step ->
            if (step.maneuverType != ManeuverType.STRAIGHT && step.maneuverType != ManeuverType.ARRIVE) {
                val dist = step.cumulativeStartMeters
                if (dist > 30.0 && result.none { abs(it.distanceMeters - dist) < 45.0 }) {
                    result.add(
                        JunctionFeature(
                            distanceMeters = dist,
                            maneuverType = step.maneuverType,
                            roadName = step.roadName.ifBlank { step.instruction.take(24) },
                            hasTrafficLight = step.maneuverType != ManeuverType.ROUNDABOUT,
                            signalOffsetSec = (idx * 9) % 27
                        )
                    )
                }
            }
        }

        // Also inspect sharp bends in polyline in case steps are sparse
        val pts = track.points
        val cum = track.cumulativeDistancesMeters
        for (i in 1 until pts.lastIndex) {
            val b1 = TrafficSimulator.bearingDegrees(pts[i - 1], pts[i])
            val b2 = TrafficSimulator.bearingDegrees(pts[i], pts[i + 1])
            var diff = b2 - b1
            while (diff > 180f) diff -= 360f
            while (diff < -180f) diff += 360f
            val dist = cum[i]
            if (abs(diff) > 35f && dist > 35.0 && result.none { abs(it.distanceMeters - dist) < 55.0 }) {
                val m = when {
                    abs(diff) > 135f -> ManeuverType.UTURN
                    diff < 0f -> ManeuverType.LEFT
                    else -> ManeuverType.RIGHT
                }
                result.add(
                    JunctionFeature(
                        distanceMeters = dist,
                        maneuverType = m,
                        roadName = "Connecting Avenue",
                        hasTrafficLight = abs(diff) > 55f,
                        signalOffsetSec = (i * 7) % 27
                    )
                )
            }
        }
        return result.sortedBy { it.distanceMeters }
    }

    suspend fun fetchBuildingsNearRoute(
        track: RouteTrack,
        junctions: List<JunctionFeature>
    ): List<RoadBuilding> = withContext(Dispatchers.IO) {
        val buildings = mutableListOf<RoadBuilding>()
        val rng = Random(track.totalDistanceMeters.toInt())

        // 1. Best-effort real OpenStreetMap building names/locations near first few turn junctions
        val queryJunctions = junctions.take(4)
        if (queryJunctions.isNotEmpty()) {
            try {
                val aroundClauses = queryJunctions.joinToString("") { j ->
                    val pose = TrafficSimulator.interpolateAlongTrack(track, j.distanceMeters)
                    "way[\"building\"](around:75,${pose.point.lat},${pose.point.lng});"
                }
                val overpassQuery = "[out:json][timeout:4];($aroundClauses);out center 24;"
                val url = "https://overpass-api.de/api/interpreter?data=${URLEncoder.encode(overpassQuery, "UTF-8")}"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "RastaNav-Android/1.0")
                    .build()
                client.newCall(request).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val json = JSONObject(resp.body?.string().orEmpty())
                        val elems = json.optJSONArray("elements") ?: JSONArray()
                        for (i in 0 until minOf(elems.length(), 20)) {
                            val el = elems.optJSONObject(i) ?: continue
                            val center = el.optJSONObject("center") ?: continue
                            val lat = center.optDouble("lat", Double.NaN)
                            val lng = center.optDouble("lon", Double.NaN)
                            if (lat.isNaN() || lng.isNaN()) continue
                            val tags = el.optJSONObject("tags")
                            val bName = tags?.optString("name").orEmpty()
                                .ifBlank { tags?.optString("building")?.replaceFirstChar { c -> c.uppercase() }.orEmpty() }
                                .ifBlank { "City Block" }
                            val levels = tags?.optString("building:levels")?.toIntOrNull()?.coerceIn(1, 8) ?: rng.nextInt(2, 5)

                            // Project onto closest junction distance & lateral side
                            val bPt = LatLngPoint(lat, lng)
                            var bestJDist = queryJunctions.first().distanceMeters
                            var bestMeters = Double.MAX_VALUE
                            for (j in queryJunctions) {
                                val p = TrafficSimulator.interpolateAlongTrack(track, j.distanceMeters).point
                                val d = TrafficSimulator.haversineMeters(p, bPt)
                                if (d < bestMeters) {
                                    bestMeters = d
                                    bestJDist = j.distanceMeters
                                }
                            }
                            if (bestMeters < 95.0) {
                                val jPose = TrafficSimulator.interpolateAlongTrack(track, bestJDist)
                                val cosLat = cos(Math.toRadians(jPose.point.lat)).coerceAtLeast(0.2)
                                val northM = (lat - jPose.point.lat) * 111320.0
                                val eastM = (lng - jPose.point.lng) * 111320.0 * cosLat
                                val hRad = Math.toRadians(jPose.bearingDeg.toDouble())
                                val forwardM = northM * cos(hRad) + eastM * sin(hRad)
                                val rightM = -northM * sin(hRad) + eastM * cos(hRad)
                                // Keep off the road asphalt
                                val safeLat = if (abs(rightM) < 12.5 && forwardM < 8.0) {
                                    if (rightM >= 0) 17.5 else -17.5
                                } else rightM

                                buildings.add(
                                    RoadBuilding(
                                        id = "osm_${el.optLong("id", i.toLong())}",
                                        name = bName.take(22),
                                        distanceAlongRoute = (bestJDist + forwardM).coerceAtLeast(25.0),
                                        lateralOffsetMeters = safeLat,
                                        widthMeters = rng.nextInt(12, 22).toFloat(),
                                        depthMeters = rng.nextInt(10, 18).toFloat(),
                                        floors = levels,
                                        colorIndex = i % 5,
                                        isCornerLandmark = abs(forwardM) < 28.0
                                    )
                                )
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Offline or Overpass rate-limit fallback handled seamlessly below
            }
        }

        // 2. Guaranteed T-Junction & Corner Buildings right ahead of every turn!
        val landmarkNames = listOf(
            "City Trade Plaza", "Corner Mart", "Al-Noor Arcade",
            "Metro Center", "Fuel & Service", "Crescent Tower", "Bazaar Block"
        )
        junctions.forEachIndexed { idx, j ->
            // Place a prominent T-junction / end-of-road building block directly past the turn intersection
            val aheadStopDist = j.distanceMeters + 22.0
            val frontLatOffset = when (j.maneuverType) {
                ManeuverType.LEFT, ManeuverType.SLIGHT_LEFT -> 4.0 // blocks going straight/right so you turn left
                ManeuverType.RIGHT, ManeuverType.SLIGHT_RIGHT -> -4.0 // blocks going straight/left so you turn right
                ManeuverType.ROUNDABOUT -> 0.0
                else -> 0.0
            }
            if (j.maneuverType != ManeuverType.ROUNDABOUT) {
                buildings.add(
                    RoadBuilding(
                        id = "turn_block_$idx",
                        name = landmarkNames[idx % landmarkNames.size],
                        distanceAlongRoute = aheadStopDist,
                        lateralOffsetMeters = frontLatOffset,
                        widthMeters = 24f,
                        depthMeters = 14f,
                        floors = rng.nextInt(3, 6),
                        colorIndex = idx % 5,
                        isCornerLandmark = true
                    )
                )
            }
            // Also flank left & right corners of the junction
            buildings.add(
                RoadBuilding(
                    id = "corner_l_$idx",
                    name = "Corner Shops",
                    distanceAlongRoute = j.distanceMeters - 4.0,
                    lateralOffsetMeters = -22.0,
                    widthMeters = 14f,
                    depthMeters = 14f,
                    floors = rng.nextInt(2, 4),
                    colorIndex = (idx + 1) % 5,
                    isCornerLandmark = true
                )
            )
            buildings.add(
                RoadBuilding(
                    id = "corner_r_$idx",
                    name = "Plaza Block",
                    distanceAlongRoute = j.distanceMeters - 4.0,
                    lateralOffsetMeters = 22.0,
                    widthMeters = 14f,
                    depthMeters = 14f,
                    floors = rng.nextInt(2, 4),
                    colorIndex = (idx + 3) % 5,
                    isCornerLandmark = true
                )
            )
        }

        // 3. Periodic urban street buildings along long straight stretches
        var d = 95.0
        var blockIdx = 0
        while (d < track.totalDistanceMeters - 60.0 && blockIdx < 45) {
            if (junctions.none { abs(it.distanceMeters - d) < 35.0 }) {
                val side = if (blockIdx % 2 == 0) -21.5 else 21.5
                buildings.add(
                    RoadBuilding(
                        id = "street_b_$blockIdx",
                        name = landmarkNames[(blockIdx + 2) % landmarkNames.size],
                        distanceAlongRoute = d,
                        lateralOffsetMeters = side,
                        widthMeters = 13f,
                        depthMeters = 13f,
                        floors = rng.nextInt(2, 5),
                        colorIndex = blockIdx % 5,
                        isCornerLandmark = false
                    )
                )
            }
            d += 95.0
            blockIdx++
        }

        buildings
    }

    suspend fun reverseGeocodeShort(point: LatLngPoint): String? = withContext(Dispatchers.IO) {
        try {
            val url = "https://nominatim.openstreetmap.org/reverse?format=json&lat=${point.lat}&lon=${point.lng}&zoom=16&addressdetails=1"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "RastaNav-Android/1.0 (contact@rastanav.app)")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val json = JSONObject(response.body?.string().orEmpty())
                val addr = json.optJSONObject("address")
                val hood = addr?.optString("suburb")?.takeIf { it.isNotBlank() }
                    ?: addr?.optString("neighbourhood")?.takeIf { it.isNotBlank() }
                    ?: addr?.optString("road")?.takeIf { it.isNotBlank() }
                val city = addr?.optString("city")?.takeIf { it.isNotBlank() }
                    ?: addr?.optString("town")?.takeIf { it.isNotBlank() }
                    ?: addr?.optString("state")?.takeIf { it.isNotBlank() }
                val shortParts = listOfNotNull(hood, city).distinct()
                if (shortParts.isNotEmpty()) {
                    shortParts.joinToString(", ")
                } else {
                    json.optString("display_name")
                        .split(",")
                        .take(2)
                        .joinToString(", ")
                        .trim()
                        .takeIf { it.isNotBlank() }
                }
            }
        } catch (_: Exception) {
            null
        }
    }
}
