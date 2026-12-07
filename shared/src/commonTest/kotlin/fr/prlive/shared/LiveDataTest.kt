package fr.prlive.shared

import fr.prlive.shared.cities.LiveCountsUnavailable
import fr.prlive.shared.cities.withLiveData
import fr.prlive.shared.data.isSourceLimitReached
import fr.prlive.shared.data.prliveDefaults
import fr.prlive.shared.model.ParkRelay
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LiveDataTest {

    private val park = ParkRelay(id = "VAI1", name = "Vaise 1", latitude = 45.78, longitude = 4.80, capacity = 497)

    @Test
    fun loadedLiveDataIsUsed() {
        val parks = withLiveData(Result.success(mapOf("VAI1" to 123))) { counts -> listOf(park.copy(available = counts?.get(park.id))) }
        assertEquals(123, parks.single().available)
    }

    @Test
    fun failedLiveDataThrowsWithTheCarParksWithoutCounts() {
        val error = assertFailsWith<LiveCountsUnavailable> {
            withLiveData(Result.failure<Map<String, Int>>(IllegalStateException("server unreachable"))) { counts ->
                listOf(park.copy(available = counts?.get(park.id)))
            }
        }
        assertEquals(listOf(park), error.parks)
        assertEquals("server unreachable", error.cause?.message)
    }

    @Test
    fun tooManyRequestsMeansTheSourceLimitIsReached() = runTest {
        val error = assertNotNull(failureFor(HttpStatusCode.TooManyRequests))
        assertTrue(error.isSourceLimitReached())
        assertTrue(LiveCountsUnavailable(listOf(park), error).isSourceLimitReached())
    }

    @Test
    fun otherFailuresAreNotTheSourceLimit() = runTest {
        assertFalse(assertNotNull(failureFor(HttpStatusCode.ServiceUnavailable)).isSourceLimitReached())
        assertFalse(IllegalStateException("server unreachable").isSourceLimitReached())
    }

    private suspend fun failureFor(status: HttpStatusCode): Throwable? {
        val client = HttpClient(MockEngine { respond("""{"error":"limit"}""", status) }) { prliveDefaults() }
        return runCatching { client.get("https://example.org/records") }.exceptionOrNull()
    }
}
