package fr.prlive.ui.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import fr.prlive.shared.model.ParkRelay

/** Opens turn-by-turn directions in Google Maps, Waze or the default maps app. */
class AndroidMapsLauncher(context: Context) : MapsLauncher {

    private val context = context.applicationContext

    override fun availableApps(): List<MapApp> {
        val apps = buildList {
            if (isInstalled(GOOGLE_MAPS)) add(MapApp.Google)
            if (isInstalled(WAZE)) add(MapApp.Waze)
        }
        return apps.ifEmpty { listOf(MapApp.Other) }
    }

    override fun openDirections(app: MapApp, park: ParkRelay) {
        val lat = park.latitude
        val lon = park.longitude
        val intent = when (app) {
            MapApp.Google -> Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$lat,$lon&mode=d")).setPackage(GOOGLE_MAPS)
            MapApp.Waze -> Intent(Intent.ACTION_VIEW, Uri.parse("https://waze.com/ul?ll=$lat,$lon&navigate=yes")).setPackage(WAZE)
            MapApp.Apple, MapApp.Other -> Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lon?q=$lat,$lon(${Uri.encode(park.name)})"))
        }
        val fallback = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lon&travelmode=driving"),
        )
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            runCatching { context.startActivity(fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    private fun isInstalled(packageName: String): Boolean = try {
        val pm = context.packageManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(packageName, 0)
        }
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    private companion object {
        const val GOOGLE_MAPS = "com.google.android.apps.maps"
        const val WAZE = "com.waze"
    }
}
