package com.nicnil.golfscorecard

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.content.ContextCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

data class LocationFix(val position: LatLng, val accuracyMeters: Float?)

sealed interface LocationStatus {
    /** Appen saknar tillstånd att läsa platsen. */
    data object NoPermission : LocationStatus

    /** Endast ungefärlig plats är tillåten — för grov för avståndsmätning. */
    data object ApproximateOnly : LocationStatus

    /** Platstjänster är avstängda i telefonen. */
    data object Disabled : LocationStatus

    data object Searching : LocationStatus

    data class Active(val fix: LocationFix) : LocationStatus
}

private fun Context.hasPermission(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

/** Fix som är äldre än så här visas inte (t.ex. senast kända position från igår). */
private const val MAX_LAST_KNOWN_AGE_MILLIS = 60_000L

/**
 * Följer telefonens position så länge composablen visas och appen är i förgrunden.
 * [permissionVersion] ska ändras när användaren har svarat på en tillståndsfråga, så att läget läses om.
 */
@Composable
fun rememberLocationStatus(permissionVersion: Int): LocationStatus {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var status by remember { mutableStateOf<LocationStatus>(LocationStatus.Searching) }

    DisposableEffect(lifecycleOwner, permissionVersion) {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        var listener: LocationListenerCompat? = null

        fun onLocation(location: Location) {
            status = LocationStatus.Active(
                LocationFix(
                    position = LatLng(location.latitude, location.longitude),
                    accuracyMeters = if (location.hasAccuracy()) location.accuracy else null
                )
            )
        }

        fun stop() {
            listener?.let { LocationManagerCompat.removeUpdates(locationManager, it) }
            listener = null
        }

        @SuppressLint("MissingPermission") // Kontrolleras precis innan.
        fun start() {
            stop()
            when {
                !context.hasPermission(Manifest.permission.ACCESS_FINE_LOCATION) -> {
                    status = if (context.hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)) {
                        LocationStatus.ApproximateOnly
                    } else {
                        LocationStatus.NoPermission
                    }
                    return
                }
                !LocationManagerCompat.isLocationEnabled(locationManager) -> {
                    status = LocationStatus.Disabled
                    return
                }
            }
            val provider = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                locationManager.hasProvider(LocationManager.FUSED_PROVIDER)
            ) {
                LocationManager.FUSED_PROVIDER
            } else {
                LocationManager.GPS_PROVIDER
            }
            val lastKnown = runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
            val lastKnownAge = lastKnown?.let {
                (SystemClock.elapsedRealtimeNanos() - it.elapsedRealtimeNanos) / 1_000_000
            }
            if (lastKnown != null && lastKnownAge != null && lastKnownAge < MAX_LAST_KNOWN_AGE_MILLIS) {
                onLocation(lastKnown)
            } else {
                status = LocationStatus.Searching
            }
            val newListener = object : LocationListenerCompat {
                override fun onLocationChanged(location: Location) = onLocation(location)
                override fun onProviderDisabled(provider: String) {
                    status = LocationStatus.Disabled
                }
                override fun onProviderEnabled(provider: String) {
                    if (status == LocationStatus.Disabled) status = LocationStatus.Searching
                }
            }
            val request = LocationRequestCompat.Builder(1_000L)
                .setQuality(LocationRequestCompat.QUALITY_HIGH_ACCURACY)
                .setMinUpdateIntervalMillis(500L)
                .build()
            LocationManagerCompat.requestLocationUpdates(
                locationManager,
                provider,
                request,
                ContextCompat.getMainExecutor(context),
                newListener
            )
            listener = newListener
        }

        // GPS bara när vyn syns: starta vid ON_RESUME, stoppa vid ON_PAUSE.
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> start()
                Lifecycle.Event.ON_PAUSE -> stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) start()

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            stop()
        }
    }
    return status
}
