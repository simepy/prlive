package fr.prlive.ui.platform

import fr.prlive.shared.geo.GeoPoint
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import platform.CoreLocation.CLAuthorizationStatus
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLLocationAccuracyHundredMeters
import platform.Foundation.NSError
import platform.darwin.NSObject

/** Location via CoreLocation. Must be created and used on the main thread. */
@OptIn(ExperimentalForeignApi::class)
class IosLocationProvider : LocationProvider {

    private val manager = CLLocationManager()
    private var pendingAuthorization: CompletableDeferred<Boolean>? = null
    private var pendingLocation: CompletableDeferred<GeoPoint?>? = null

    private val delegate = object : NSObject(), CLLocationManagerDelegateProtocol {
        override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
            val status = manager.authorizationStatus
            if (status != kCLAuthorizationStatusNotDetermined) {
                pendingAuthorization?.complete(isAuthorized(status))
                pendingAuthorization = null
            }
        }

        override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
            val point = (didUpdateLocations.lastOrNull() as? CLLocation)
                ?.coordinate
                ?.useContents { GeoPoint(latitude, longitude) }
            pendingLocation?.complete(point)
            pendingLocation = null
        }

        override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
            pendingLocation?.complete(null)
            pendingLocation = null
        }
    }

    init {
        manager.delegate = delegate
        manager.desiredAccuracy = kCLLocationAccuracyHundredMeters
    }

    override fun hasPermission(): Boolean = isAuthorized(manager.authorizationStatus)

    override suspend fun requestPermission(): Boolean {
        val status = manager.authorizationStatus
        if (status != kCLAuthorizationStatusNotDetermined) return isAuthorized(status)
        val request = pendingAuthorization ?: CompletableDeferred<Boolean>().also { pendingAuthorization = it }
        manager.requestWhenInUseAuthorization()
        return request.await()
    }

    override suspend fun currentLocation(): GeoPoint? {
        if (!hasPermission()) return null
        val request = pendingLocation ?: CompletableDeferred<GeoPoint?>().also { pendingLocation = it }
        manager.requestLocation()
        return withTimeoutOrNull(TIMEOUT_MS) { request.await() } ?: lastKnown()
    }

    private fun lastKnown(): GeoPoint? = manager.location?.coordinate?.useContents { GeoPoint(latitude, longitude) }

    private fun isAuthorized(status: CLAuthorizationStatus) =
        status == kCLAuthorizationStatusAuthorizedWhenInUse || status == kCLAuthorizationStatusAuthorizedAlways

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
