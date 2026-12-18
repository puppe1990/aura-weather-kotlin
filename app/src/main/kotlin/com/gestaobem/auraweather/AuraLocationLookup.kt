package com.gestaobem.auraweather

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.gestaobem.aura.CitySearchResult
import com.gestaobem.aura.ReverseGeocodeResult
import com.gestaobem.aura.UiStrings
import java.util.Locale
import java.util.concurrent.ExecutorService

class AuraLocationLookup(
  private val activity: Activity,
  private val repository: WeatherRepository,
  private val executor: ExecutorService,
  private val mainHandler: Handler,
  private val strings: () -> UiStrings,
  private val onLocated: (CitySearchResult) -> Unit,
) {
  fun start() {
    if (hasLocationPermission()) locateNow() else requestLocationPermission()
  }

  fun onPermissionResult(
    requestCode: Int,
    grantResults: IntArray,
  ) {
    if (requestCode != REQUEST_CODE) return
    if (grantResults.any { it == PackageManager.PERMISSION_GRANTED }) locateNow() else showLocationError()
  }

  private fun hasLocationPermission(): Boolean =
    activity.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
      activity.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

  private fun requestLocationPermission() {
    activity.requestPermissions(
      arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION),
      REQUEST_CODE,
    )
  }

  private fun locateNow() {
    val manager = activity.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val lastKnown = bestLastKnownLocation(manager)
    if (lastKnown != null) {
      finishLocationLookup(lastKnown)
      return
    }
    val provider = enabledProvider(manager) ?: return showLocationError()
    SingleLocationWaiter(manager, mainHandler, ::finishLocationLookup, ::showLocationError).arm(provider)
  }

  private fun bestLastKnownLocation(manager: LocationManager): Location? {
    var best: Location? = null
    for (provider in LAST_KNOWN_PROVIDERS) {
      val candidate = lastKnownFrom(manager, provider) ?: continue
      if (best == null || candidate.time > best.time) best = candidate
    }
    return best
  }

  private fun lastKnownFrom(
    manager: LocationManager,
    provider: String,
  ): Location? =
    try {
      manager.getLastKnownLocation(provider)
    } catch (_: Exception) {
      null
    }

  private fun enabledProvider(manager: LocationManager): String? =
    when {
      manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
      manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
      else -> null
    }

  private fun finishLocationLookup(location: Location) {
    executor.execute {
      val reverse = repository.reverseGeocode(location.latitude, location.longitude)
      mainHandler.post { onLocated(buildSelection(location, reverse)) }
    }
  }

  private fun buildSelection(
    location: Location,
    reverse: ReverseGeocodeResult?,
  ): CitySearchResult =
    CitySearchResult(
      id = String.format(Locale.US, "geo-%.4f-%.4f", location.latitude, location.longitude),
      name = reverse?.name ?: strings().myLocation,
      countryCode = reverse?.countryCode ?: "--",
      admin1 = reverse?.admin1,
      latitude = location.latitude,
      longitude = location.longitude,
    )

  private fun showLocationError() {
    Toast.makeText(activity, strings().myLocationError, Toast.LENGTH_SHORT).show()
  }

  companion object {
    const val REQUEST_CODE = 4107
    private val LAST_KNOWN_PROVIDERS =
      listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER)
  }
}

private class SingleLocationWaiter(
  private val manager: LocationManager,
  private val mainHandler: Handler,
  private val onFound: (Location) -> Unit,
  private val onTimeout: () -> Unit,
) : LocationListener {
  private var handled = false

  fun arm(provider: String) {
    try {
      manager.requestSingleUpdate(provider, this, Looper.getMainLooper())
    } catch (_: Exception) {
      onTimeout()
      return
    }
    mainHandler.postDelayed({ timeoutIfPending() }, 8000L)
  }

  private fun timeoutIfPending() {
    if (handled) return
    handled = true
    runCatching { manager.removeUpdates(this) }
    onTimeout()
  }

  override fun onLocationChanged(location: Location) {
    if (handled) return
    handled = true
    manager.removeUpdates(this)
    onFound(location)
  }

  override fun onStatusChanged(
    provider: String?,
    status: Int,
    extras: Bundle?,
  ) = Unit

  override fun onProviderEnabled(provider: String) = Unit

  override fun onProviderDisabled(provider: String) = Unit
}
