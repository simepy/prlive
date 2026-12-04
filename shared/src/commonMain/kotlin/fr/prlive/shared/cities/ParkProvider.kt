package fr.prlive.shared.cities

import fr.prlive.shared.model.ParkRelay

/** Source of a city's Park-and-Ride car parks with their live availability. */
internal fun interface ParkProvider {
    suspend fun parks(): List<ParkRelay>
}

/** The live counts could not be loaded; [parks] are the car parks without them. */
internal class LiveCountsUnavailable(val parks: List<ParkRelay>, cause: Throwable) :
    Exception("Live counts unavailable", cause)

/**
 * Car parks built by [build] with the live data of [live]. When [live] failed, throws [LiveCountsUnavailable]
 * with the car parks built without it.
 */
internal inline fun <T> withLiveData(live: Result<T>, build: (T?) -> List<ParkRelay>): List<ParkRelay> {
    val error = live.exceptionOrNull() ?: return build(live.getOrNull())
    throw LiveCountsUnavailable(build(null), error)
}
