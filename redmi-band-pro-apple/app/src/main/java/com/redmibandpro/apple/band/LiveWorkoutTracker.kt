package com.redmibandpro.apple.band

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class GpsPoint(
    val timeMs: Long,
    val lat: Double,
    val lon: Double,
    val altitudeM: Double? = null,
    val speedMs: Float? = null,
    val bearingDeg: Float? = null,
    val accuracyM: Float? = null,
)

data class LiveWorkoutState(
    val active: Boolean = false,
    val paused: Boolean = false,
    val sport: Int? = null,
    val mainSport: Int? = null,
    val startedAtMs: Long? = null,
    val endedAtMs: Long? = null,
    val heartRate: Int? = null,
    val calories: Int? = null,
    val steps: Int? = null,
    val bandDistanceM: Int? = null,
    val route: List<GpsPoint> = emptyList(),
    val routeDistanceM: Double = 0.0,
    val currentSpeedMs: Float? = null,
    val gpsAccuracyM: Float? = null,
    val gpsActive: Boolean = false,
    val gpsError: String? = null,
    val coachEnabled: Boolean = true,
    val coachMessage: String? = null,
    val status: String = "Waiting for band workout",
) {
    val distanceM: Int get() = bandDistanceM ?: routeDistanceM.toInt()
    val durationS: Int
        get() = startedAtMs?.let { ((endedAtMs ?: System.currentTimeMillis()) - it) / 1000 }.orZero()
    val paceSPerKm: Int?
        get() {
            val speed = currentSpeedMs?.takeIf { it > 0.5f } ?: return null
            return (1000.0 / speed).toInt()
        }

    private fun Long?.orZero(): Int = this?.coerceAtLeast(0)?.toInt() ?: 0
}

/** Straight-line GPS distance in metres. */
fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6_371_000.0
    val p1 = Math.toRadians(lat1)
    val p2 = Math.toRadians(lat2)
    val dp = Math.toRadians(lat2 - lat1)
    val dl = Math.toRadians(lon2 - lon1)
    val a = sin(dp / 2) * sin(dp / 2) + cos(p1) * cos(p2) * sin(dl / 2) * sin(dl / 2)
    return 2 * r * atan2(sqrt(a), sqrt(1 - a))
}

/**
 * Streams phone GNSS fixes while the band runs an outdoor workout. The band has no GPS; it asks
 * the phone for locations over the health channel. Callers must hold a location permission.
 */
class LiveWorkoutLocationTracker(
    private val context: Context,
    private val onFix: (GpsPoint) -> Unit,
    private val onStatus: (Boolean, String?) -> Unit,
) {
    private val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    private var listening = false

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            onFix(location.toPoint())
        }

        @Deprecated("Deprecated in Android")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        override fun onProviderEnabled(provider: String) = Unit
        override fun onProviderDisabled(provider: String) = Unit
    }

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        if (!hasPermission()) {
            onStatus(false, "Location permission needed")
            return false
        }
        val lm = manager ?: run {
            onStatus(false, "Location service unavailable")
            return false
        }
        if (listening) return true
        val providers = buildList {
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) add(LocationManager.GPS_PROVIDER)
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) add(LocationManager.NETWORK_PROVIDER)
        }
        if (providers.isEmpty()) {
            onStatus(false, "Turn on phone location (GPS)")
            return false
        }
        return try {
            // Seed with a recent cached fix so the route starts at once.
            providers.forEach { provider ->
                lm.getLastKnownLocation(provider)?.takeIf { System.currentTimeMillis() - it.time < 120_000 }?.let { onFix(it.toPoint()) }
            }
            providers.forEach { provider ->
                lm.requestLocationUpdates(provider, 1_500L, 1f, listener, Looper.getMainLooper())
            }
            listening = true
            onStatus(true, null)
            true
        } catch (e: SecurityException) {
            onStatus(false, "Location permission needed")
            false
        } catch (e: Exception) {
            onStatus(false, "GPS start failed: ${e.message ?: e.javaClass.simpleName}")
            false
        }
    }

    fun stop() {
        if (!listening) return
        listening = false
        runCatching { manager?.removeUpdates(listener) }
        onStatus(false, null)
    }

    private fun Location.toPoint(): GpsPoint = GpsPoint(
        timeMs = time,
        lat = latitude,
        lon = longitude,
        altitudeM = if (hasAltitude()) altitude else null,
        speedMs = if (hasSpeed()) speed else null,
        bearingDeg = if (hasBearing()) bearing else null,
        accuracyM = if (hasAccuracy()) accuracy else null,
    )
}
