package com.wildlife.feasibility

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat

/** Where the phone is, only when the user allows it. Nothing here asks for the permission or follows the phone. */
object PhoneLocation {
    val PERMISSIONS = arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
    private val PROVIDERS = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)

    fun isAllowed(context: Context): Boolean =
        PERMISSIONS.any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

    /** The last one that the phone knows, without looking for a new one. */
    @Suppress("MissingPermission")
    fun last(context: Context): Location? {
        if (!isAllowed(context)) return null
        val manager = context.locations
        return PROVIDERS
            .filter { manager.isOn(it) }
            .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
    }

    /** Looks for it once. It gives null when there is none. */
    @Suppress("MissingPermission")
    fun read(context: Context, onLocation: (Location?) -> Unit) {
        val manager = context.locations
        val provider = PROVIDERS.firstOrNull { manager.isOn(it) } ?: return onLocation(null)
        LocationManagerCompat.getCurrentLocation(
            manager, provider, null as CancellationSignal?, ContextCompat.getMainExecutor(context), onLocation,
        )
    }

    private val Context.locations get() = getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private fun LocationManager.isOn(provider: String) = runCatching { isProviderEnabled(provider) }.getOrDefault(false)
}
