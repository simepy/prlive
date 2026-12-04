package fr.prlive.shared

import fr.prlive.shared.cities.LiveCountsUnavailable
import fr.prlive.shared.cities.withLiveData
import fr.prlive.shared.model.ParkRelay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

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
}
