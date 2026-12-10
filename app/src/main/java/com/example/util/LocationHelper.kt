package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.model.BaruaSagarGeo
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class DetectedLocationResult(
    val latitude: Double,
    val longitude: Double,
    val street: String,
    val landmark: String,
    val pinCode: String,
    val isWithinBoundary: Boolean,
    val sourceNote: String,
    val houseNumber: String = ""
)

class LocationHelper(private val context: Context) {

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun detectCurrentLocation(): DetectedLocationResult {
        if (!hasLocationPermission()) {
            return defaultBaruaSagarLocation("Location permission not granted — centered on Barua Sagar")
        }

        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val location = suspendCancellableCoroutine<android.location.Location?> { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }
            fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        cont.resume(loc)
                    } else {
                        fusedClient.lastLocation
                            .addOnSuccessListener { last -> cont.resume(last) }
                            .addOnFailureListener { cont.resume(null) }
                    }
                }
                .addOnFailureListener {
                    cont.resume(null)
                }
        }

        if (location == null) {
            return defaultBaruaSagarLocation("GPS fix unavailable — pinned to Barua Sagar center")
        }

        return reverseGeocode(
            lat = location.latitude,
            lng = location.longitude,
            sourceNote = "Detected via device GPS"
        )
    }

    suspend fun reverseGeocode(
        lat: Double,
        lng: Double,
        sourceNote: String = "Selected on Barua Sagar map"
    ): DetectedLocationResult = withContext(Dispatchers.IO) {
        val geocoded: Address? = runCatching {
            if (!Geocoder.isPresent()) return@runCatching null
            val geocoder = Geocoder(context, Locale("en", "IN"))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(lat, lng, 1) { list ->
                        cont.resume(list.firstOrNull())
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
            }
        }.getOrNull()

        val inferredPin = geocoded?.postalCode?.takeIf { it.length == 6 }
            ?: if (BaruaSagarGeo.distanceKmFromCenter(lat, lng) <= BaruaSagarGeo.DELIVERY_RADIUS_KM) {
                BaruaSagarGeo.DEFAULT_PIN
            } else {
                "284001"
            }

        val inferredStreet = listOfNotNull(
            geocoded?.thoroughfare,
            geocoded?.subLocality,
            geocoded?.locality
        ).filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
            .ifBlank { inferBaruaSagarZoneName(lat, lng) }

        val landmark = geocoded?.featureName
            ?.takeIf { it.isNotBlank() && !it.all { ch -> ch.isDigit() } && !it.contains("+") && it != geocoded.subThoroughfare }
            ?: ""

        val within = BaruaSagarGeo.isWithinBaruaSagar(lat, lng, inferredPin)

        DetectedLocationResult(
            latitude = lat,
            longitude = lng,
            street = inferredStreet,
            landmark = landmark,
            pinCode = inferredPin,
            isWithinBoundary = within,
            sourceNote = sourceNote,
            houseNumber = geocoded?.subThoroughfare.orEmpty()
        )
    }

    private fun defaultBaruaSagarLocation(note: String): DetectedLocationResult {
        return DetectedLocationResult(
            latitude = BaruaSagarGeo.CENTER_LAT,
            longitude = BaruaSagarGeo.CENTER_LNG,
            street = "Main Bazar, Barua Sagar",
            landmark = "Near Barua Sagar Fort Road",
            pinCode = BaruaSagarGeo.DEFAULT_PIN,
            isWithinBoundary = true,
            sourceNote = note
        )
    }

    private fun inferBaruaSagarZoneName(lat: Double, lng: Double): String {
        return when {
            BaruaSagarGeo.distanceKmFromCenter(lat, lng) > BaruaSagarGeo.DELIVERY_RADIUS_KM ->
                "Outside Barua Sagar Municipal Limit, Jhansi"
            lat >= 25.3810 && lng < 78.7360 -> "Fort Road, Civil Ward, Barua Sagar"
            lat < 25.3755 && lng >= 78.7380 -> "Barua Sagar Tal Road, Barua Sagar"
            lat >= 25.3815 && lng >= 78.7400 -> "NH-39 Jhansi Highway, Barua Sagar"
            else -> "Main Bazar, Bus Stand Road, Barua Sagar"
        }
    }

    private fun inferNearbyLandmark(lat: Double, lng: Double): String {
        return when {
            lat >= 25.3810 && lng < 78.7360 -> "Barua Sagar Fort Gate"
            lat < 25.3755 && lng >= 78.7380 -> "Barua Sagar Tal Lakefront"
            lat >= 25.3815 && lng >= 78.7400 -> "Jhansi-Khajuraho Highway"
            else -> "Bus Stand Chowk"
        }
    }
}
