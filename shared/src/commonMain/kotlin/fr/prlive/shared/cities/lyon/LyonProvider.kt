package fr.prlive.shared.cities.lyon

import fr.prlive.shared.cities.ParkProvider
import fr.prlive.shared.cities.withLiveData
import fr.prlive.shared.cities.ServerApi
import fr.prlive.shared.model.ParkRelay
import fr.prlive.shared.util.nowMs
import fr.prlive.shared.util.resultNonCancellation
import io.ktor.client.HttpClient
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.jsonObject
import kotlin.time.Duration.Companion.hours

/** Lyon P+R from the Grand Lyon open data, with live counts from the self-hosted [server]. */
internal class LyonProvider(private val client: HttpClient, private val server: ServerApi) : ParkProvider {
    private val listMutex = Mutex()
    private var cachedList: List<ParkRelay>? = null
    private var cachedListAtMs = 0L

    override suspend fun parks(): List<ParkRelay> {
        val live = resultNonCancellation { lyonLiveCounts(server.get("/v1/lyon/parks").jsonObject, nowMs()) }
        return withLiveData(live) { counts -> parkList().map { park -> park.copy(available = counts?.get(park.id)) } }
    }

    private suspend fun parkList(): List<ParkRelay> = listMutex.withLock {
        val now = nowMs()
        cachedList?.takeIf { now - cachedListAtMs < LIST_TTL.inWholeMilliseconds }
            ?: lyonParks(client.grandLyonLayer("tclparcrelaisst")).also { cachedList = it; cachedListAtMs = now }
    }

    private companion object {
        val LIST_TTL = 6.hours
    }
}
