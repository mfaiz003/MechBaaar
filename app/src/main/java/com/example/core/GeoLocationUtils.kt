package com.example.core

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class IndianCityHub(
    val city: String,
    val district: String,
    val state: String,
    val pincode: String,
    val lat: Double,
    val lng: Double
)

data class SearchLocation(
    val label: String,
    val city: String,
    val district: String,
    val state: String,
    val pincode: String,
    val approxLat: Double,
    val approxLng: Double,
    val geohash: String,
    val fromGps: Boolean = false
)

object GeoLocationUtils {
    private const val BASE32 = "0123456789bcdefghjkmnpqrstuvwxyz"
    private const val EARTH_RADIUS_KM = 6371.0

    /**
     * Rounds coordinates to 2 decimal places (~1.1 km granularity) so exact GPS coordinates
     * are never persisted or exposed to other users.
     */
    fun roundApproxCoord(value: Double): Double = round(value * 100.0) / 100.0

    fun encodeGeohash(lat: Double, lng: Double, precision: Int = 5): String {
        val safePrecision = precision.coerceIn(1, 9)
        var latMin = -90.0
        var latMax = 90.0
        var lngMin = -180.0
        var lngMax = 180.0
        var isEven = true
        var bit = 0
        var ch = 0
        val hash = StringBuilder()

        while (hash.length < safePrecision) {
            if (isEven) {
                val mid = (lngMin + lngMax) / 2.0
                if (lng >= mid) {
                    ch = ch or (1 shl (4 - bit))
                    lngMin = mid
                } else {
                    lngMax = mid
                }
            } else {
                val mid = (latMin + latMax) / 2.0
                if (lat >= mid) {
                    ch = ch or (1 shl (4 - bit))
                    latMin = mid
                } else {
                    latMax = mid
                }
            }
            isEven = !isEven
            if (bit < 4) {
                bit++
            } else {
                hash.append(BASE32[ch])
                bit = 0
                ch = 0
            }
        }
        return hash.toString()
    }

    /**
     * Computes center + 8 surrounding geohash prefixes for coarse bounding lookup before exact Haversine filtering.
     */
    fun geohashSearchPrefixes(lat: Double, lng: Double, radiusKm: Int): Set<String> {
        if (radiusKm >= 9999) return emptySet()
        val precision = when {
            radiusKm <= 10 -> 5
            radiusKm <= 25 -> 4
            else -> 3
        }
        val degDeltaLat = (radiusKm / 111.0).coerceAtLeast(0.05)
        val degDeltaLng = (radiusKm / (111.0 * cos(lat * PI / 180.0).coerceAtLeast(0.2))).coerceAtLeast(0.05)
        val prefixes = mutableSetOf<String>()
        for (dLat in listOf(-degDeltaLat, 0.0, degDeltaLat)) {
            for (dLng in listOf(-degDeltaLng, 0.0, degDeltaLng)) {
                val pLat = (lat + dLat).coerceIn(-89.9, 89.9)
                val pLng = (lng + dLng).coerceIn(-179.9, 179.9)
                prefixes.add(encodeGeohash(pLat, pLng, precision))
            }
        }
        return prefixes
    }

    /**
     * Haversine great-circle distance in kilometers between two approximate points.
     */
    fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        if ((lat1 == 0.0 && lng1 == 0.0) || (lat2 == 0.0 && lng2 == 0.0)) return Double.MAX_VALUE
        val dLat = (lat2 - lat1) * PI / 180.0
        val dLng = (lng2 - lng1) * PI / 180.0
        val rLat1 = lat1 * PI / 180.0
        val rLat2 = lat2 * PI / 180.0
        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(rLat1) * cos(rLat2) * sin(dLng / 2.0) * sin(dLng / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return EARTH_RADIUS_KM * c
    }

    /**
     * Privacy-preserving approximate distance badge (never exposes exact street-level proximity).
     */
    fun formatApproxDistance(km: Double): String {
        if (km == Double.MAX_VALUE || km.isNaN() || km < 0.0) return "India"
        return when {
            km < 1.5 -> "< 2 km away"
            km < 25.0 -> "~${(km * 10.0).roundToInt() / 10.0} km"
            else -> "~${km.roundToInt()} km"
        }
    }

    val radiusOptionsKm: List<Int> = listOf(5, 10, 15, 20, 25, 9999)

    val indianCityHubs: List<IndianCityHub> = listOf(
        IndianCityHub("New Delhi", "Central Delhi", "Delhi", "110005", 28.65, 77.19),
        IndianCityHub("Mumbai", "Mumbai City", "Maharashtra", "400007", 18.96, 72.82),
        IndianCityHub("Bengaluru", "Bengaluru Urban", "Karnataka", "560002", 12.97, 77.58),
        IndianCityHub("Hyderabad", "Hyderabad", "Telangana", "500095", 17.39, 78.48),
        IndianCityHub("Chennai", "Chennai", "Tamil Nadu", "600002", 13.07, 80.27),
        IndianCityHub("Kolkata", "Kolkata", "West Bengal", "700072", 22.57, 88.35),
        IndianCityHub("Pune", "Pune", "Maharashtra", "411002", 18.52, 73.86),
        IndianCityHub("Ahmedabad", "Ahmedabad", "Gujarat", "380001", 23.03, 72.58),
        IndianCityHub("Jaipur", "Jaipur", "Rajasthan", "302001", 26.92, 75.81),
        IndianCityHub("Lucknow", "Lucknow", "Uttar Pradesh", "226001", 26.85, 80.95),
        IndianCityHub("Surat", "Surat", "Gujarat", "395003", 21.20, 72.83),
        IndianCityHub("Patna", "Patna", "Bihar", "800001", 25.61, 85.14),
        IndianCityHub("Indore", "Indore", "Madhya Pradesh", "452001", 22.72, 75.86),
        IndianCityHub("Bhopal", "Bhopal", "Madhya Pradesh", "462001", 23.26, 77.41),
        IndianCityHub("Nagpur", "Nagpur", "Maharashtra", "440001", 21.15, 79.09),
        IndianCityHub("Ludhiana", "Ludhiana", "Punjab", "141001", 30.90, 75.86),
        IndianCityHub("Chandigarh", "Chandigarh", "Chandigarh", "160017", 30.74, 76.78),
        IndianCityHub("Kochi", "Ernakulam", "Kerala", "682011", 9.97, 76.28),
        IndianCityHub("Coimbatore", "Coimbatore", "Tamil Nadu", "641001", 11.01, 76.96),
        IndianCityHub("Guwahati", "Kamrup Metro", "Assam", "781001", 26.18, 91.74),
        IndianCityHub("Bhubaneswar", "Khordha", "Odisha", "751001", 20.27, 85.84),
        IndianCityHub("Ranchi", "Ranchi", "Jharkhand", "834001", 23.36, 85.33),
        IndianCityHub("Kanpur", "Kanpur Nagar", "Uttar Pradesh", "208001", 26.47, 80.35),
        IndianCityHub("Varanasi", "Varanasi", "Uttar Pradesh", "221001", 25.32, 83.00),
        IndianCityHub("Agra", "Agra", "Uttar Pradesh", "282001", 27.18, 78.02),
        IndianCityHub("Amritsar", "Amritsar", "Punjab", "143001", 31.63, 74.87),
        IndianCityHub("Visakhapatnam", "Visakhapatnam", "Andhra Pradesh", "530001", 17.71, 83.30),
        IndianCityHub("Vijayawada", "NTR", "Andhra Pradesh", "520001", 16.51, 80.64),
        IndianCityHub("Madurai", "Madurai", "Tamil Nadu", "625001", 9.92, 78.12),
        IndianCityHub("Noida", "Gautam Buddha Nagar", "Uttar Pradesh", "201301", 28.58, 77.33),
        IndianCityHub("Gurugram", "Gurugram", "Haryana", "122001", 28.46, 77.03),
        IndianCityHub("Vadodara", "Vadodara", "Gujarat", "390001", 22.31, 73.19),
        IndianCityHub("Rajkot", "Rajkot", "Gujarat", "360001", 22.30, 70.80),
        IndianCityHub("Thiruvananthapuram", "Thiruvananthapuram", "Kerala", "695001", 8.49, 76.95),
        IndianCityHub("Dehradun", "Dehradun", "Uttarakhand", "248001", 30.32, 78.03),
        IndianCityHub("Srinagar", "Srinagar", "Jammu & Kashmir", "190001", 34.08, 74.80)
    )

    fun resolveApproxLocation(city: String, state: String, pincode: String): Pair<Double, Double> {
        val cleanPin = pincode.trim()
        val cleanCity = city.trim().lowercase()
        val exactPin = indianCityHubs.firstOrNull { it.pincode == cleanPin }
        if (exactPin != null) return roundApproxCoord(exactPin.lat) to roundApproxCoord(exactPin.lng)

        val cityMatch = indianCityHubs.firstOrNull { it.city.lowercase() == cleanCity || it.district.lowercase() == cleanCity }
        if (cityMatch != null) return roundApproxCoord(cityMatch.lat) to roundApproxCoord(cityMatch.lng)

        val pinPrefix3 = cleanPin.take(3)
        val prefixMatch = indianCityHubs.firstOrNull { it.pincode.startsWith(pinPrefix3) && pinPrefix3.length == 3 }
        if (prefixMatch != null) return roundApproxCoord(prefixMatch.lat) to roundApproxCoord(prefixMatch.lng)

        val stateMatch = indianCityHubs.firstOrNull { it.state.equals(state.trim(), ignoreCase = true) }
        if (stateMatch != null) return roundApproxCoord(stateMatch.lat) to roundApproxCoord(stateMatch.lng)

        // Fallback by Indian postal circle first digit
        val circleCoords = when (cleanPin.firstOrNull()) {
            '1' -> 28.65 to 77.19
            '2' -> 26.85 to 80.95
            '3' -> 23.03 to 72.58
            '4' -> 19.08 to 72.88
            '5' -> 15.80 to 78.04
            '6' -> 11.13 to 78.66
            '7' -> 22.57 to 88.35
            '8' -> 25.61 to 85.14
            else -> 22.72 to 75.86
        }
        return roundApproxCoord(circleCoords.first) to roundApproxCoord(circleCoords.second)
    }

    fun nearestHubForCoordinates(lat: Double, lng: Double): IndianCityHub {
        return indianCityHubs.minByOrNull { distanceKm(lat, lng, it.lat, it.lng) } ?: indianCityHubs.first()
    }

    fun buildSearchLocation(hub: IndianCityHub, fromGps: Boolean = false): SearchLocation {
        val approxLat = roundApproxCoord(hub.lat)
        val approxLng = roundApproxCoord(hub.lng)
        return SearchLocation(
            label = "${hub.city}, ${hub.state}",
            city = hub.city,
            district = hub.district,
            state = hub.state,
            pincode = hub.pincode,
            approxLat = approxLat,
            approxLng = approxLng,
            geohash = encodeGeohash(approxLat, approxLng, 5),
            fromGps = fromGps
        )
    }

    fun buildSearchLocationFromCoords(rawLat: Double, rawLng: Double): SearchLocation {
        val approxLat = roundApproxCoord(rawLat)
        val approxLng = roundApproxCoord(rawLng)
        val nearest = nearestHubForCoordinates(approxLat, approxLng)
        return SearchLocation(
            label = "Near ${nearest.city} (${nearest.pincode})",
            city = nearest.city,
            district = nearest.district,
            state = nearest.state,
            pincode = nearest.pincode,
            approxLat = approxLat,
            approxLng = approxLng,
            geohash = encodeGeohash(approxLat, approxLng, 5),
            fromGps = true
        )
    }
}
