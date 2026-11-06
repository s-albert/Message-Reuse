package at.salbert.messagereuse

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings

/** One foreground lookup per explicit share; never stores coordinates. */
class GeoShare(private val activity: Activity, private val ready: (Message, String) -> Unit) {
    private val manager = activity.getSystemService(Activity.LOCATION_SERVICE) as LocationManager
    private val handler = Handler(Looper.getMainLooper())
    private var pending: Message? = null
    private var listener: LocationListener? = null
    private var progress: AlertDialog? = null
    private val timeout = Runnable { fail("No current location was found. Check location settings and try sharing again.") }
    private val coarse = Manifest.permission.ACCESS_COARSE_LOCATION
    private val fine = Manifest.permission.ACCESS_FINE_LOCATION

    private fun granted(permission: String) = Build.VERSION.SDK_INT < 23 ||
        activity.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    fun share(message: Message) {
        cancel()
        pending = message
        if (granted(coarse) || granted(fine)) locate()
        else if (Build.VERSION.SDK_INT >= 23) {
            if (activity.shouldShowRequestPermissionRationale(coarse)) {
                AlertDialog.Builder(activity).setTitle("Share your location")
                    .setMessage("#GEO needs location permission to insert your current position as a Google Maps link.")
                    .setPositiveButton("Continue") { _, _ -> requestPermission() }
                    .setNegativeButton("Cancel") { _, _ -> cancel() }
                    .setOnCancelListener { cancel() }.show()
            } else requestPermission()
        }
    }

    private fun requestPermission() {
        if (Build.VERSION.SDK_INT >= 23) activity.requestPermissions(arrayOf(fine, coarse), REQUEST)
    }

    fun permissionResult() {
        if (pending == null) return
        if (granted(coarse) || granted(fine)) locate()
        else {
            pending = null
            val dialog = AlertDialog.Builder(activity).setTitle("Location permission needed")
                .setMessage("The message was not shared. Allow location access to use #GEO, or remove #GEO from the message.")
                .setNegativeButton("Cancel", null)
            if (Build.VERSION.SDK_INT >= 23 && !activity.shouldShowRequestPermissionRationale(coarse)) {
                dialog.setPositiveButton("Settings") { _, _ ->
                    activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + activity.packageName)))
                }
            }
            dialog.show()
        }
    }

    @Suppress("MissingPermission")
    private fun locate() {
        try {
            val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
                .filter { (it != LocationManager.GPS_PROVIDER || granted(fine)) && manager.isProviderEnabled(it) }
            if (providers.isEmpty()) {
                fail("Turn on device location, then try sharing again.")
                return
            }
            val callback = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    // Ignore stale fixes delivered by a provider.
                    if (android.os.SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos > 60_000_000_000L) return
                    val message = pending ?: return
                    cancel()
                    ready(message, MessageFormatter.mapsLink(location.latitude, location.longitude))
                }
                override fun onProviderDisabled(provider: String) {}
                override fun onProviderEnabled(provider: String) {}
                @Deprecated("Legacy location callback")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            }
            listener = callback
            progress = AlertDialog.Builder(activity).setTitle("Getting current location")
                .setMessage("Your location will be included in the shared message.")
                .setNegativeButton("Cancel") { _, _ -> cancel() }
                .setOnCancelListener { cancel() }.show()
            providers.forEach { manager.requestLocationUpdates(it, 0L, 0f, callback, Looper.getMainLooper()) }
            handler.postDelayed(timeout, 30_000)
        } catch (_: SecurityException) {
            fail("Location permission is unavailable. Try sharing again.")
        } catch (_: IllegalArgumentException) {
            fail("Location is unavailable on this device.")
        }
    }

    private fun fail(message: String) {
        cancel()
        AlertDialog.Builder(activity).setTitle("Unable to get location")
            .setMessage(message).setPositiveButton("OK", null).show()
    }

    fun stop() {
        // Permission prompts may stop the activity; keep their pending message.
        if (listener != null) cancel()
    }

    @android.annotation.SuppressLint("MissingPermission") // Revocation is handled below.
    fun cancel() {
        handler.removeCallbacks(timeout)
        listener?.let { try { manager.removeUpdates(it) } catch (_: SecurityException) {} }
        listener = null
        pending = null
        progress?.dismiss()
        progress = null
    }

    companion object { const val REQUEST = 401 }
}
