package fr.prlive.ui.platform

import fr.prlive.shared.data.ParkRelayRepository
import fr.prlive.shared.geo.GeoPoint
import fr.prlive.shared.model.ParkRelay
import fr.prlive.shared.storage.LocalStore

/** Platform dependencies needed by the shared UI. */
class PlatformServices(
    val localStore: LocalStore,
    val repository: ParkRelayRepository,
    val location: LocationProvider,
    val maps: MapsLauncher,
    /** Called when car park data or favorites change, so home-screen widgets can refresh. */
    val onDataChanged: () -> Unit,
)

interface LocationProvider {
    fun hasPermission(): Boolean

    /** Asks the user for permission when needed; returns true if granted. */
    suspend fun requestPermission(): Boolean

    /** Current position, or null if unavailable. */
    suspend fun currentLocation(): GeoPoint?
}

enum class MapApp { Apple, Google, Waze, Other }

interface MapsLauncher {
    /** Navigation apps available on this device, preferred first. */
    fun availableApps(): List<MapApp>

    fun openDirections(app: MapApp, park: ParkRelay)
}
