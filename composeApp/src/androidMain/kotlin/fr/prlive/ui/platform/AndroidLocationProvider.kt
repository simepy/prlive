package fr.prlive.ui.platform

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import fr.prlive.shared.geo.GeoPoint
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Location via the platform LocationManager (no Google Play services needed).
 * App-scoped; call [attach] from each activity's onCreate so permission requests can be shown.
 */
class AndroidLocationProvider(context: Context) : LocationProvider {

    private val context = context.applicationContext
    private var pendingRequest: CompletableDeferred<Boolean>? = null
    private var permissionLauncher: ActivityResultLauncher<Array<String>>? = null

    private val locationManager: LocationManager
        get() = context.getSystemService(LocationManager::class.java)

    fun attach(activity: ComponentActivity) {
        val launcher = activity.registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            pendingRequest?.complete(result.values.any { it })
            pendingRequest = null
        }
        permissionLauncher = launcher
        activity.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                if (permissionLauncher === launcher) permissionLauncher = null
            }
        })
    }

    override fun hasPermission(): Boolean = PERMISSIONS.any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    override suspend fun requestPermission(): Boolean {
        if (hasPermission()) return true
        val launcher = permissionLauncher ?: return false
        val request = pendingRequest ?: CompletableDeferred<Boolean>().also { pendingRequest = it }
        launcher.launch(PERMISSIONS)
        return request.await()
    }

    @SuppressLint("MissingPermission")
    override suspend fun currentLocation(): GeoPoint? {
        if (!hasPermission()) return null
        val manager = locationManager
        val provider = bestProvider(manager)
        val location = provider?.let { withTimeoutOrNull(TIMEOUT_MS) { requestSingleUpdate(manager, it) } }
            ?: lastKnownLocation(manager)
        return location?.let { GeoPoint(it.latitude, it.longitude) }
    }

    private fun bestProvider(manager: LocationManager): String? {
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
        }
        val available = manager.getProviders(true)
        return candidates.firstOrNull { it in available }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleUpdate(manager: LocationManager, provider: String): Location? =
        suspendCancellableCoroutine { continuation ->
            val cancellation = CancellationSignal()
            continuation.invokeOnCancellation { cancellation.cancel() }
            LocationManagerCompat.getCurrentLocation(
                manager,
                provider,
                cancellation,
                ContextCompat.getMainExecutor(context),
            ) { location -> if (continuation.isActive) continuation.resume(location) }
        }

    @SuppressLint("MissingPermission")
    private fun lastKnownLocation(manager: LocationManager): Location? =
        manager.getProviders(true)
            .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }

    private companion object {
        val PERMISSIONS = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        const val TIMEOUT_MS = 10_000L
    }
}
