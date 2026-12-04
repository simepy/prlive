package fr.prlive.shared

import fr.prlive.shared.cities.cleanName
import fr.prlive.shared.data.sortParks
import fr.prlive.shared.data.widgetParks
import fr.prlive.shared.geo.GeoPoint
import fr.prlive.shared.geo.distanceTo
import fr.prlive.shared.model.AvailabilityLevel
import fr.prlive.shared.model.ParkRelay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ParkSortingTest {

    private val vaise = park("vaise", "Vaise 1", 45.7817, 4.8056, available = 360, total = 507)
    private val soie = park("soie", "Vaulx en Velin La Soie", 45.7604, 4.9222, available = 5, total = 470)
    private val gorge = park("gorge", "Gorge de Loup", 45.7663, 4.8050, available = null, total = 680)

    @Test
    fun favoritesFirstThenLiveDataThenByName() {
        val sorted = sortParks(listOf(gorge, vaise, soie), favorites = setOf("soie"), from = null)
        assertEquals(listOf("soie", "vaise", "gorge"), sorted.map { it.id })
    }

    @Test
    fun sortsByDistanceWhenLocationKnown() {
        val nearLaSoie = GeoPoint(45.7610, 4.9200)
        val sorted = sortParks(listOf(vaise, gorge, soie), favorites = emptySet(), from = nearLaSoie)
        assertEquals("soie", sorted.first().id)
    }

    @Test
    fun widgetSkipsNonFavoritesWithoutRealtime() {
        val result = widgetParks(listOf(vaise, soie, gorge), favorites = emptySet(), from = null, limit = 5)
        assertEquals(listOf("vaise", "soie"), result.map { it.id }.sortedDescending())
    }

    @Test
    fun availabilityLevels() {
        assertEquals(AvailabilityLevel.High, vaise.level)
        assertEquals(AvailabilityLevel.Low, soie.level)
        assertEquals(AvailabilityLevel.Unknown, gorge.level)
        assertEquals(AvailabilityLevel.Full, AvailabilityLevel.of(0, 100))
    }

    @Test
    fun cleansNames() {
        assertEquals("Vaise 1", cleanName("Parc Relais TCL Vaise 1"))
        assertEquals("Porte de Lyon", cleanName("Parking relais Porte de Lyon"))
    }

    @Test
    fun distanceIsReasonable() {
        val d = GeoPoint(45.7640, 4.8357).distanceTo(GeoPoint(45.7578, 4.8320))
        assertTrue(d in 700.0..800.0, "was $d")
    }

    private fun park(id: String, name: String, lat: Double, lon: Double, available: Int?, total: Int?) =
        ParkRelay(id = id, name = name, latitude = lat, longitude = lon, capacity = total, available = available, totalPlaces = total)
}
