package fr.prlive.shared.widget

import fr.prlive.shared.data.ParkRelayRepository
import fr.prlive.shared.data.latest
import fr.prlive.shared.data.widgetParks
import fr.prlive.shared.model.AvailabilityLevel
import fr.prlive.shared.model.ParkSnapshot
import fr.prlive.shared.storage.LocalStore
import fr.prlive.shared.storage.UserDefaultsStore
import fr.prlive.shared.util.catchingNonCancellation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** A car park as shown by the iOS widget. [available] and [total] are -1 when unknown; [available] is -1 when closed. */
data class WidgetPark(
    val id: String,
    val name: String,
    val available: Int,
    val total: Int,
    val level: AvailabilityLevel,
    val isFavorite: Boolean,
    val isClosed: Boolean,
    val isEstimate: Boolean,
)

data class WidgetContent(
    val parks: List<WidgetPark>,
    /** Time of the data, in milliseconds since 1970; 0 when there is no data. */
    val fetchedAtEpochMs: Long,
    val hasFavorites: Boolean,
)

/** Loads widget content for the iOS widget extension (Swift-friendly callback API). */
class WidgetDataSource {

    private val local = LocalStore(UserDefaultsStore())
    private val repository = ParkRelayRepository(local = local, loadLines = false)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Fresh data of the selected city, or data younger than one minute; falls back to the last stored data. */
    fun load(limit: Int, completion: (WidgetContent) -> Unit) {
        scope.launch {
            val city = local.reloadCity()
            completion(content(city?.let { repository.latest(it, maxAgeMs = 60_000) }, limit))
        }
    }

    /** Forces a network refresh of the selected city (used by the widget's refresh button). */
    fun refresh(completion: () -> Unit) {
        scope.launch {
            local.reloadCity()?.let { city -> catchingNonCancellation { repository.refresh(city) } }
            completion()
        }
    }

    /** Last stored data only, without network access. */
    fun cached(limit: Int): WidgetContent = content(local.reloadCity()?.let { repository.cached(it) }, limit)

    private fun content(snapshot: ParkSnapshot?, limit: Int): WidgetContent {
        val favorites = local.reloadFavorites()
        val parks = snapshot?.parks.orEmpty()
        return WidgetContent(
            parks = widgetParks(parks, favorites, local.lastLocation, limit).map { park ->
                WidgetPark(
                    id = park.id,
                    name = park.name,
                    available = park.available?.takeUnless { park.isClosed } ?: -1,
                    total = park.total ?: -1,
                    level = park.level,
                    isFavorite = park.id in favorites,
                    isClosed = park.isClosed,
                    isEstimate = park.isEstimate,
                )
            },
            fetchedAtEpochMs = snapshot?.fetchedAtEpochMs ?: 0,
            hasFavorites = favorites.isNotEmpty(),
        )
    }
}
