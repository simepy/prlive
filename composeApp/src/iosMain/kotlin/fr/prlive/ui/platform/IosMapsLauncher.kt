package fr.prlive.ui.platform

import fr.prlive.shared.model.ParkRelay
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreLocation.CLLocationCoordinate2DMake
import platform.Foundation.NSURL
import platform.MapKit.MKLaunchOptionsDirectionsModeDriving
import platform.MapKit.MKLaunchOptionsDirectionsModeKey
import platform.MapKit.MKMapItem
import platform.MapKit.MKPlacemark
import platform.UIKit.UIApplication

/** Opens driving directions in Apple Maps, Google Maps or Waze. */
class IosMapsLauncher : MapsLauncher {

    override fun availableApps(): List<MapApp> = buildList {
        add(MapApp.Apple)
        if (canOpen("comgooglemaps://")) add(MapApp.Google)
        if (canOpen("waze://")) add(MapApp.Waze)
    }

    @OptIn(ExperimentalForeignApi::class)
    override fun openDirections(app: MapApp, park: ParkRelay) {
        val lat = park.latitude
        val lon = park.longitude
        when (app) {
            MapApp.Google -> open("comgooglemaps://?daddr=$lat,$lon&directionsmode=driving")
            MapApp.Waze -> open("waze://?ll=$lat,$lon&navigate=yes")
            MapApp.Apple, MapApp.Other -> {
                @Suppress("DEPRECATION")
                val item = MKMapItem(placemark = MKPlacemark(coordinate = CLLocationCoordinate2DMake(lat, lon)))
                item.name = "P+R ${park.name}"
                item.openInMapsWithLaunchOptions(mapOf(MKLaunchOptionsDirectionsModeKey to MKLaunchOptionsDirectionsModeDriving))
            }
        }
    }

    private fun canOpen(url: String): Boolean =
        NSURL.URLWithString(url)?.let { UIApplication.sharedApplication.canOpenURL(it) } ?: false

    private fun open(url: String) {
        val nsUrl = NSURL.URLWithString(url) ?: return
        UIApplication.sharedApplication.openURL(nsUrl, options = emptyMap<Any?, Any>(), completionHandler = null)
    }
}
