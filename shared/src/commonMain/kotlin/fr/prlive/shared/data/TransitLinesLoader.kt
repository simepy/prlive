package fr.prlive.shared.data

import fr.prlive.shared.model.City
import fr.prlive.shared.model.ParkLines
import fr.prlive.shared.model.ParkRelay
import fr.prlive.shared.storage.LocalStore
import fr.prlive.shared.util.catchingNonCancellation
import fr.prlive.shared.util.nowMs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Lines serving each car park, per city, kept in memory and storage. They are downloaded again in the background
 * when missing, older than a week or missing a car park; a refresh waits for a download at most [WAIT].
 * With [download] false, only stored lines are used (where memory is tight, like the iOS widget).
 * [source] gives the current download function, or null without a server.
 */
internal class TransitLinesLoader(
    private val local: LocalStore?,
    private val download: Boolean,
    private val source: () -> (suspend (City, List<ParkRelay>) -> ParkLines)?,
) {
    private val mutex = Mutex()
    private val cached = mutableMapOf<City, ParkLines>()
    private val downloads = mutableMapOf<City, Deferred<ParkLines?>>()
    private val lastFailureMs = mutableMapOf<City, Long>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _updates = MutableStateFlow<ParkLines?>(null)

    /** Lines of a city whose download just completed. */
    val updates: StateFlow<ParkLines?> = _updates.asStateFlow()

    suspend fun linesFor(city: City, parks: List<ParkRelay>): ParkLines? {
        val source = source()
        val (stored, pending) = mutex.withLock {
            val stored = cached[city] ?: local?.parkLines(city)?.takeIf { it.cityId == city.id }?.also { cached[city] = it }
            val upToDate = stored != null &&
                stored.version == VERSION &&
                nowMs() - stored.fetchedAtEpochMs < TTL.inWholeMilliseconds &&
                parks.all { it.id in stored.byPark }
            val retryAllowed = nowMs() - (lastFailureMs[city] ?: 0L) > RETRY_DELAY.inWholeMilliseconds
            val pending = if (upToDate || !download || source == null) {
                null
            } else {
                downloads[city]?.takeIf { it.isActive }
                    ?: if (retryAllowed) scope.async { load(city, parks, source) }.also { downloads[city] = it } else null
            }
            stored to pending
        }
        return pending?.let { withTimeoutOrNull(WAIT) { it.await() } } ?: stored
    }

    /** Allows new downloads right away after the server address changed. */
    suspend fun serverChanged() = mutex.withLock { lastFailureMs.clear() }

    private suspend fun load(city: City, parks: List<ParkRelay>, source: suspend (City, List<ParkRelay>) -> ParkLines): ParkLines? {
        val loaded = withTimeoutOrNull(TIMEOUT) { catchingNonCancellation { source(city, parks) } }
            ?.copy(fetchedAtEpochMs = nowMs(), version = VERSION, cityId = city.id)
        mutex.withLock {
            if (loaded == null) {
                lastFailureMs[city] = nowMs()
            } else {
                cached[city] = loaded
                local?.saveParkLines(city, loaded)
            }
        }
        if (loaded != null) _updates.value = loaded
        return loaded
    }

    private companion object {
        /** Version of the matching rules; stored lines with another version are downloaded again. */
        const val VERSION = 5
        val TTL = 7.days
        val TIMEOUT = 6.minutes
        val WAIT = 2.seconds
        val RETRY_DELAY = 10.minutes
    }
}
