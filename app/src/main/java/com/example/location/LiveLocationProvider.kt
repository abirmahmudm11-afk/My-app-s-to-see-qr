package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import java.util.Locale
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class LiveLocationContext(
  val latitude: Double,
  val longitude: Double,
  val locality: String,
  val adminArea: String,
  val countryName: String,
  val summaryText: String,
  val updatedAtMs: Long = System.currentTimeMillis(),
)

object LiveLocationProvider {

  fun hasLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
      PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
      PackageManager.PERMISSION_GRANTED
    return fine || coarse
  }

  @SuppressLint("MissingPermission")
  suspend fun fetchCurrentLocation(context: Context): Result<LiveLocationContext> = withContext(Dispatchers.IO) {
    if (!hasLocationPermission(context)) {
      return@withContext Result.failure(SecurityException("Location permission is not granted."))
    }
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
      ?: return@withContext Result.failure(IllegalStateException("Location service unavailable."))

    val location = resolveBestLocation(context, manager)
      ?: return@withContext Result.failure(IllegalStateException("Turn on device GPS or network location to detect your area."))

    val address = reverseGeocode(context, location.latitude, location.longitude)
    val locality = listOfNotNull(
      address?.subLocality?.takeIf { it.isNotBlank() },
      address?.locality?.takeIf { it.isNotBlank() },
      address?.subAdminArea?.takeIf { it.isNotBlank() },
    ).distinct().take(2).joinToString(", ")

    val adminArea = address?.adminArea.orEmpty()
    val countryName = address?.countryName.orEmpty()
    val summary = listOf(locality, adminArea, countryName)
      .filter { it.isNotBlank() }
      .distinct()
      .joinToString(", ")
      .ifBlank {
        String.format(Locale.US, "Lat %.4f, Lon %.4f", location.latitude, location.longitude)
      }

    Result.success(
      LiveLocationContext(
        latitude = location.latitude,
        longitude = location.longitude,
        locality = locality,
        adminArea = adminArea,
        countryName = countryName,
        summaryText = summary.take(150),
        updatedAtMs = System.currentTimeMillis(),
      ),
    )
  }

  @SuppressLint("MissingPermission")
  private suspend fun resolveBestLocation(context: Context, manager: LocationManager): Location? {
    val providers = listOf(
      LocationManager.GPS_PROVIDER,
      LocationManager.NETWORK_PROVIDER,
      LocationManager.PASSIVE_PROVIDER,
    )
    val recentThresholdMs = System.currentTimeMillis() - 10 * 60 * 1000L
    val cached = providers.mapNotNull { provider ->
      runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
    }.maxByOrNull { it.time }

    if (cached != null && cached.time >= recentThresholdMs) {
      return cached
    }

    val activeProvider = providers.firstOrNull { provider ->
      provider != LocationManager.PASSIVE_PROVIDER &&
        runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false)
    }

    if (activeProvider != null) {
      val fresh = withTimeoutOrNull(6_000L) {
        requestSingleLocation(context, manager, activeProvider)
      }
      if (fresh != null) return fresh
    }

    return cached
  }

  @SuppressLint("MissingPermission")
  private suspend fun requestSingleLocation(
    context: Context,
    manager: LocationManager,
    provider: String,
  ): Location? = suspendCancellableCoroutine { cont ->
    val signal = CancellationSignal()
    cont.invokeOnCancellation { signal.cancel() }
    runCatching {
      LocationManagerCompat.getCurrentLocation(
        manager,
        provider,
        signal,
        ContextCompat.getMainExecutor(context),
      ) { location ->
        if (cont.isActive) cont.resume(location)
      }
    }.onFailure {
      if (cont.isActive) cont.resume(null)
    }
  }

  private suspend fun reverseGeocode(context: Context, lat: Double, lon: Double): Address? {
    if (!Geocoder.isPresent()) return null
    return runCatching {
      val geocoder = Geocoder(context, Locale.getDefault())
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        withTimeoutOrNull(3_500L) {
          suspendCancellableCoroutine { cont ->
            geocoder.getFromLocation(lat, lon, 1, object : Geocoder.GeocodeListener {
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
        geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
      }
    }.getOrNull()
  }
}
