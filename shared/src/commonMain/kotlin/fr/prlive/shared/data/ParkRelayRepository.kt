package fr.prlive.shared.data

import fr.prlive.shared.ServerConfig
import fr.prlive.shared.cities.CityProviders
import fr.prlive.shared.cities.LiveCountsUnavailable
import fr.prlive.shared.model.City
import fr.prlive.shared.model.ParkLines
import fr.prlive.shared.model.ParkRelay
import fr.prlive.shared.model.ParkSnapshot
import fr.prlive.shared.storage.LocalStore
import fr.prlive.shared.util.catchingNonCancellation
import fr.prlive.shared.util.nowMs
import io.ktor.client.HttpClient
import kotlinx.coroutines.flow.StateFlow
import kotlin.concurrent.Volatile

/**
 * Loads a city's Park-and-Ride car parks with their live availability and the lines serving them,
 * and stores the last result per city.
 * With [loadLines] false, lines come only from storage (used where memory is tight, like the iOS widget).
 * Data that needs a server comes from the address in [local], or the build's default without it.
 */
class ParkRelayRepository internal constructor(
    private val local: LocalStore?,
    loadLines: Boolean,
    private val client: HttpClient,
) {
    constructor(local: LocalStore? = null, loadLines: Boolean = true) : this(local, loadLines, defaultHttpClient())

    @Volatile
    private var providers = CityProviders(client, serverUrl())
    private val lines = TransitLinesLoader(local, loadLines) { providers.lines }

    /** Lines of a city whose download completed after its last refresh. */
    val parkLines: StateFlow<ParkLines?> = lines.updates

    /** Last stored snapshot of [city], if any. */
    fun cached(city: City): ParkSnapshot? = local?.snapshot(city)

    /**
     * Fetches fresh availability for every car park of [city], adds their lines, and stores the result.
     * Fails when the live counts can't be loaded and a stored snapshot exists, so that one stays shown.
     */
    suspend fun refresh(city: City): ParkSnapshot {
        val parks = try {
            currentProviders().forCity(city).parks()
        } catch (e: LiveCountsUnavailable) {
            if (cached(city) != null) throw e
            e.parks
        }
        val parkLines = lines.linesFor(city, parks)
        val merged = if (parkLines == null) parks else parks.map { it.withLines(parkLines) }
        return ParkSnapshot(merged, nowMs()).also { local?.saveSnapshot(city, it) }
    }

    private fun serverUrl(): String = local?.serverUrl ?: ServerConfig.URL

    /** Providers for the current server address, rebuilt when it changes. */
    private suspend fun currentProviders(): CityProviders {
        val url = serverUrl()
        if (url == providers.serverUrl) return providers
        providers = CityProviders(client, url)
        lines.serverChanged()
        return providers
    }
}

/** Adds the lines serving this car park. */
fun ParkRelay.withLines(lines: ParkLines): ParkRelay = copy(lines = lines.byPark[id] ?: this.lines)

/** Returns the stored snapshot of [city] when younger than [maxAgeMs], otherwise refreshes (falling back to the stored one). */
suspend fun ParkRelayRepository.latest(city: City, maxAgeMs: Long): ParkSnapshot? {
    val cached = cached(city)
    if (cached != null && nowMs() - cached.fetchedAtEpochMs < maxAgeMs) return cached
    return catchingNonCancellation { refresh(city) } ?: cached
}
