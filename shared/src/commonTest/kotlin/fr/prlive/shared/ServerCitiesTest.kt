package fr.prlive.shared

import fr.prlive.shared.cities.isoToEpochMs
import fr.prlive.shared.cities.localToEpochMs
import fr.prlive.shared.cities.lyon.lyonLiveCounts
import fr.prlive.shared.cities.lyon.lyonParks
import fr.prlive.shared.cities.madridParks
import fr.prlive.shared.cities.pragueParks
import fr.prlive.shared.cities.switzerlandParks
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ServerCitiesTest {

    private fun json(text: String): JsonObject = Json.parseToJsonElement(text).jsonObject

    private val now = isoToEpochMs("2026-11-24T12:00:00Z")!!

    @Test
    fun lyonReadsTheOpenListAndFreshLiveCounts() {
        val parks = lyonParks(
            json(
                """{"features":[{"geometry":{"type":"MultiPoint","coordinates":[[4.8055883,45.78166099]]},
                "properties":{"id":"VAI1","nom":"Vaise 1","capacite":497}}]}""",
            ),
        )
        assertEquals("Vaise 1", parks.single().name)
        assertEquals(45.78166099, parks.single().latitude)
        assertEquals(497, parks.single().total)

        val live = lyonLiveCounts(
            json(
                """{"features":[
                  {"properties":{"id":"VAI1","nb_tot_place_dispo":123,"last_update":"2026-11-24T12:59:00+01:00"}},
                  {"properties":{"id":"VAI2","nb_tot_place_dispo":40,"last_update":"2026-11-20T08:00:00+01:00"}}]}""",
            ),
            now,
        )
        assertEquals(mapOf("VAI1" to 123), live)
    }

    @Test
    fun madridKeepsParkAndRideWithFreshCounts() {
        val parks = madridParks(
            json(
                """{"code":"00","data":[
                  {"id":76,"name":"Pitis","freeParking":212,"parkingSpaces":461,"lastUpd":"2026-11-24T12:58:30.120000","geometry":{"type":"Point","coordinates":[-3.72649,40.49512]}},
                  {"id":80,"name":"Wanda Metropolitano","freeParking":2480,"lastUpd":"1900-01-01T00:00:00","geometry":{"type":"Point","coordinates":[-3.59962,40.43617]}},
                  {"id":9,"name":"Paseo de Recoletos","freeParking":50,"parkingSpaces":281,"lastUpd":"2026-11-24T12:58:30","geometry":{"type":"Point","coordinates":[-3.69,40.42]}}]}""",
            ),
            now,
        )
        assertEquals(listOf("Pitis", "Wanda Metropolitano"), parks.map { it.name })
        assertEquals(listOf(212, null), parks.map { it.available })
        assertEquals(listOf(461, 3027), parks.map { it.total })
        assertEquals(40.49512, parks.first().latitude)
    }

    @Test
    fun pragueJoinsCarParksWithMeasurements() {
        val parks = pragueParks(
            json(
                """{"features":[
                  {"geometry":{"type":"Point","coordinates":[14.2902,50.0533]},"properties":{"id":"a","name":"P+R Zličín 1","capacity":81,
                   "centroid":{"type":"Point","coordinates":[14.2902,50.0533]},"address":{"address_locality":"Praha"}}},
                  {"geometry":{"type":"Point","coordinates":[14.5085,50.0279]},"properties":{"id":"b","name":"P+R Opatov","capacity":220}}]}""",
            ),
            Json.parseToJsonElement(
                """[{"parking_id":"a","free_spot_number":12,"total_spot_number":80,"last_updated":"2026-11-24T11:58:00Z"}]""",
            ).jsonArray.map { it.jsonObject },
            now,
        )
        assertEquals(listOf("Zličín 1", "Opatov"), parks.map { it.name })
        assertEquals(listOf(12, null), parks.map { it.available })
        assertEquals(80, parks.first().total)
        assertEquals("Praha", parks.first().city)
        assertNull(parks[1].city)
    }

    @Test
    fun parsesLocalTimesWithATSeparator() {
        assertEquals(isoToEpochMs("2026-11-24T11:58:30Z"), localToEpochMs("2026-11-24T12:58:30.120000", TimeZone.of("Europe/Madrid")))
    }

    @Test
    fun switzerlandKeepsTheCantonAndEstimatesFreeSpacesFromOccupancy() {
        val parks = switzerlandParks(
            json(
                """{"parks":[
                  {"id":"a","name":"Zürich Seebach","city":"Zürich Seebach","canton":"ZH","lat":47.4188,"lon":8.544,"capacity":14,"occupancy":0.5556,"level":"MEDIUM"},
                  {"id":"b","name":"Bern Wankdorf","city":"Bern Wankdorf","canton":"BE","lat":46.9677,"lon":7.4643,"capacity":120,"occupancy":0.2,"level":"LOW"},
                  {"id":"c","name":"Seefeldstrasse Nord","city":"Zürich Tiefenbrunnen","canton":"ZH","lat":47.35,"lon":8.56,"capacity":0,"occupancy":1.0,"level":"HIGH"}]}""",
            ),
            canton = "ZH",
        )
        assertEquals(listOf("a", "c"), parks.map { it.id })
        assertEquals(listOf(6, null), parks.map { it.available })
        assertEquals(14, parks.first().total)
        assertTrue(parks.all { it.isEstimate })
    }
}
