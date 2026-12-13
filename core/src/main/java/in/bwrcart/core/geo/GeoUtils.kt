package `in`.bwrcart.core.geo

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import `in`.bwrcart.core.model.BoundaryPointDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class RealGeocodedAddress(
    val latitude: Double,
    val longitude: Double,
    val houseNumber: String,
    val street: String,
    val landmark: String,
    val pinCode: String,
    val hasGpsFix: Boolean
)

data class IstOperatingStatus(
    val isOpenNow: Boolean,
    val currentIstTime: String,
    val summaryText: String
)

object GeoUtils {
    const val BARUA_SAGAR_LAT = 25.3778
    const val BARUA_SAGAR_LNG = 78.7364
    const val DEFAULT_SUPPORT_PHONE = "9118572113"

    /**
     * Straight-line Haversine distance in kilometers.
     * Note: Never labeled as road distance unless fetched from a real routing provider.
     */
    fun straightLineDistanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusKm * c
    }

    fun formatStraightLineDistance(lat1: Double, lng1: Double, lat2: Double, lng2: Double): String {
        if (!lat1.isFinite() || !lng1.isFinite() || !lat2.isFinite() || !lng2.isFinite()) return "Distance unavailable"
        val km = straightLineDistanceKm(lat1, lng1, lat2, lng2)
        return String.format(Locale.US, "%.1f km (direct)", km)
    }

    /**
     * Ray-casting point-in-polygon check matching the Supabase in_delivery_area RPC.
     */
    fun isPointInPolygon(lat: Double, lng: Double, polygon: List<BoundaryPointDto>): Boolean {
        if (polygon.size < 3) return false
        var inside = false
        var j = polygon.lastIndex
        for (i in polygon.indices) {
            val yi = polygon[i].lat
            val xi = polygon[i].lng
            val yj = polygon[j].lat
            val xj = polygon[j].lng
            val denom = (yj - yi)
            val intersects = ((yi > lat) != (yj > lat)) &&
                (denom != 0.0) &&
                (lng < (xj - xi) * (lat - yi) / denom + xi)
            if (intersects) inside = !inside
            j = i
        }
        return inside
    }

    fun istOperatingStatus(openHour: Int = 6, closeHour: Int = 22): IstOperatingStatus {
        val ist = TimeZone.getTimeZone("Asia/Kolkata")
        val cal = Calendar.getInstance(ist)
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val isOpen = hour24 in openHour until closeHour
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val formatted = String.format(Locale.US, "%d:%02d %s IST", hour12, minute, amPm)
        val summary = if (isOpen) {
            "Open now • ${formatHour(openHour)} – ${formatHour(closeHour)} IST"
        } else {
            "Closed ($formatted) • Hours ${formatHour(openHour)} – ${formatHour(closeHour)} IST"
        }
        return IstOperatingStatus(isOpen, formatted, summary)
    }

    private fun formatHour(hour24: Int): String = when {
        hour24 == 0 -> "12 AM"
        hour24 < 12 -> "$hour24 AM"
        hour24 == 12 -> "12 PM"
        else -> "${hour24 - 12} PM"
    }

    fun parseIsoMillis(iso: String?): Long? {
        if (iso.isNullOrBlank()) return null
        // SimpleDateFormat treats all fractional digits as milliseconds, including microseconds.
        val normalized = iso.replace(Regex("""[.](\d+)(?=Z|[+-])""")) {
            "." + it.groupValues[1].take(3).padEnd(3, '0')
        }
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(normalized)?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    fun formatLocalTimestamp(iso: String?): String {
        val millis = parseIsoMillis(iso) ?: return iso.orEmpty()
        return SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(millis))
    }

    fun isLocationStale(updatedAtIso: String?, maxAgeMillis: Long = 5 * 60 * 1000L): Boolean {
        val millis = parseIsoMillis(updatedAtIso) ?: return true
        return (System.currentTimeMillis() - millis) > maxAgeMillis
    }
}

class RealLocationHelper(private val context: Context) {

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentGpsLocation(): Location? {
        if (!hasLocationPermission()) return null
        val fused = LocationServices.getFusedLocationProviderClient(context)
        return withTimeoutOrNull(15_000) { suspendCancellableCoroutine { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }
            fused.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                .addOnSuccessListener { loc ->
                    if (loc != null) cont.resume(loc)
                    else {
                        fused.lastLocation
                            .addOnSuccessListener { last ->
                                cont.resume(last?.takeIf {
                                    android.os.SystemClock.elapsedRealtimeNanos() - it.elapsedRealtimeNanos < 60_000_000_000L
                                })
                            }
                            .addOnFailureListener { cont.resume(null) }
                    }
                }
                .addOnFailureListener { cont.resume(null) }
        } }
    }

    /**
     * Reverse geocodes coordinates using Android Geocoder.
     * STRICTLY NEVER invents missing house numbers, landmarks, or PIN codes.
     */
    suspend fun reverseGeocodeExact(lat: Double, lng: Double, hasGpsFix: Boolean): RealGeocodedAddress =
        withContext(Dispatchers.IO) {
            val address: Address? = runCatching {
                if (!Geocoder.isPresent()) return@runCatching null
                val geocoder = Geocoder(context, Locale("en", "IN"))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    withTimeoutOrNull(8_000) {
                        suspendCancellableCoroutine<Address?> { cont ->
                            geocoder.getFromLocation(lat, lng, 1, object : Geocoder.GeocodeListener {
                                override fun onGeocode(addresses: MutableList<Address>) {
                                    if (cont.isActive) cont.resume(addresses.firstOrNull())
                                }
                                override fun onError(errorMessage: String?) {
                                    if (cont.isActive) cont.resume(null)
                                }
                            })
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
                }
            }.getOrNull()

            val house = address?.subThoroughfare?.trim().orEmpty()
            val line = address?.getAddressLine(0).orEmpty()
            val pin = address?.postalCode?.trim()?.takeIf { it.matches(Regex("[0-9]{6}")) }
                ?: Regex("""\b[1-9][0-9]{5}\b""").find(line)?.value.orEmpty()
            val parts = line.split(',').map { it.trim() }
                .filterNot { it == house || it.contains("+") || it.equals("India", true) }
                .map { if (pin.isBlank()) it else it.replace(pin, "").trim() }
                .filter(String::isNotBlank)
            val street = parts.ifEmpty {
                listOfNotNull(address?.thoroughfare, address?.subLocality, address?.locality,
                    address?.subAdminArea, address?.adminArea).filter(String::isNotBlank)
            }.distinct().joinToString(", ")
            val landmark = address?.featureName?.trim()
                ?.takeIf { it.isNotBlank() && it != house && !street.contains(it) && !it.all(Char::isDigit) }
                .orEmpty()

            RealGeocodedAddress(
                latitude = lat,
                longitude = lng,
                houseNumber = house,
                street = street,
                landmark = landmark,
                pinCode = pin,
                hasGpsFix = hasGpsFix
            )
        }
}

class NetworkStatusMonitor(private val context: Context) {
    fun observeOnline(): Flow<Boolean> = callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        fun isOnlineNow(): Boolean {
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
        trySend(isOnlineNow())
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { trySend(true) }
            override fun onLost(network: Network) { trySend(isOnlineNow()) }
            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                trySend(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            }
        }
        val req = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching { cm.registerNetworkCallback(req, callback) }
        awaitClose { runCatching { cm.unregisterNetworkCallback(callback) } }
    }.distinctUntilChanged()
}
