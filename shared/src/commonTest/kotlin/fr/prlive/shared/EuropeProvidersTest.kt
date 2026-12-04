package fr.prlive.shared

import fr.prlive.shared.cities.amsterdamParks
import fr.prlive.shared.cities.hamburgParks
import fr.prlive.shared.cities.helsinkiParks
import fr.prlive.shared.cities.isoToEpochMs
import fr.prlive.shared.cities.leipzigParks
import fr.prlive.shared.cities.localToEpochMs
import fr.prlive.shared.cities.luxembourgParks
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EuropeProvidersTest {

    private fun json(text: String): JsonObject = Json.parseToJsonElement(text).jsonObject

    private val now = isoToEpochMs("2026-11-23T12:15:00Z")!!

    @Test
    fun parsesLocalAndIsoTimes() {
        val berlin = TimeZone.of("Europe/Berlin")
        assertEquals(isoToEpochMs("2026-11-23T10:50:30Z"), localToEpochMs("2026-11-23  11:50:30", berlin))
        assertEquals(isoToEpochMs("2026-11-23T11:50:00Z"), localToEpochMs("23.11.2026 12:50:00", berlin))
        assertEquals(isoToEpochMs("2026-11-23T11:52:41Z"), isoToEpochMs("2026-11-23T13:52:41.000+02:00"))
    }

    @Test
    fun amsterdamKeepsParkAndRideWithSwappedCoordinates() {
        val parks = amsterdamParks(
            json(
                """{"features":[
                  {"Id":"F666","geometry":{"coordinates":[52.39009,4.83811]},"properties":{"Name":"PR-001_ Sloterdijk","Status":"GETAL","FreeSpaceShort":"44","ShortCapacity":"190","PubDate":"2026-11-23T12:13:16Z"}},
                  {"Id":"7E0C","geometry":{"coordinates":[52.31,4.94]},"properties":{"Name":"PR-011_ ArenA","Status":"GESLOTEN","FreeSpaceShort":"0","ShortCapacity":"1810","PubDate":"2026-11-23T12:12:56Z"}},
                  {"Id":"E4E6","geometry":{"coordinates":[52.34,4.85]},"properties":{"Name":"PR-002_ Olympisch Stadion P+R","Status":"GETAL","FreeSpaceShort":"9","ShortCapacity":"250","PubDate":"2026-11-20T12:13:16Z"}},
                  {"Id":"0001","geometry":{"coordinates":[52.37,4.89]},"properties":{"Name":"Centrum Oosterdok","FreeSpaceShort":"100","ShortCapacity":"1000"}}]}""",
            ),
            now,
        )
        assertEquals(listOf("Sloterdijk", "ArenA", "Olympisch Stadion"), parks.map { it.name })
        assertEquals(52.39009, parks[0].latitude)
        assertEquals(44, parks[0].available)
        assertTrue(parks[1].isClosed)
        assertNull(parks[2].available)
    }

    @Test
    fun hamburgNamesDuplicatesByTypeAndDropsOldCounts() {
        val parks = hamburgParks(
            json(
                """{"features":[
                  {"id":"A","geometry":{"coordinates":[10.09,53.65]},"properties":{"name":"Poppenbüttel","art":"Parkplatz","stellplaetze_gesamt":"94","stellplaetze_frei":"0","aktualitaet_belegungsdaten":"2026-11-23  12:25:24","adresse":"Tennigkeitweg 1b, 22391 Hamburg"}},
                  {"id":"B","geometry":{"coordinates":[10.09,53.65]},"properties":{"name":"Poppenbüttel","art":"Parkhaus","stellplaetze_gesamt":"359","stellplaetze_frei":"81","aktualitaet_belegungsdaten":"2026-11-23  13:08:52"}},
                  {"id":"C","geometry":{"coordinates":[9.85,53.47]},"properties":{"name":"Neugraben","art":"Parkhaus","stellplaetze_gesamt":"709","stellplaetze_frei":"306","aktualitaet_belegungsdaten":"2025-08-21  05:40:05"}}]}""",
            ),
            now,
        )
        assertEquals(listOf("Poppenbüttel (Parkplatz)", "Poppenbüttel (Parkhaus)", "Neugraben"), parks.map { it.name })
        assertEquals(listOf(0, 81, null), parks.map { it.available })
        assertEquals("Hamburg", parks[0].city)
        assertEquals("Poppenbüttel|Parkplatz|Tennigkeitweg 1b, 22391 Hamburg", parks[0].id)
        assertEquals(53.65, parks[0].latitude)
    }

    @Test
    fun helsinkiUsesBoxCentreAndSkipsFarSites() {
        val usages = Json.parseToJsonElement(
            """[{"facilityId":992,"capacityType":"CAR","usage":"PARK_AND_RIDE","timestamp":"2026-11-23T14:13:25.000+02:00","spacesAvailable":111,"capacity":350,"openNow":true},
                {"facilityId":1205,"capacityType":"CAR","usage":"PARK_AND_RIDE","timestamp":"2026-11-23T14:12:45.133+02:00","spacesAvailable":7,"capacity":72,"openNow":true}]""",
        ).jsonArray.map { it.jsonObject }
        val facilities = Json.parseToJsonElement(
            """[{"id":992,"name":{"fi":"Matinkylän asema","en":"Matinkylä station"},"location":{"bbox":[24.73,60.15,24.75,60.17]}},
                {"id":1205,"name":{"fi":"Niihama","en":"Niihama"},"location":{"bbox":[23.86,61.50,23.87,61.51]}}]""",
        ).jsonArray.map { it.jsonObject }
        val parks = helsinkiParks(usages, facilities, now)
        assertEquals(listOf("Matinkylä station"), parks.map { it.name })
        assertEquals(60.16, parks.single().latitude, 1e-9)
        assertEquals(111, parks.single().available)
    }

    @Test
    fun leipzigReadsLocalTimes() {
        val parks = leipzigParks(
            json(
                """{"features":[
                  {"geometry":{"coordinates":[12.38,51.39]},"properties":{"id":"pr.2100900","parkingfacilityname":"Leipziger Messe","totalnumvacantparkingspaces":440,"totalparkingcapacity":700,"totalparkingcapacityoverride":698,"phenomenontime":"23.11.2026 13:00:00"}},
                  {"geometry":{"coordinates":[12.31,51.28]},"properties":{"id":"pr.0000418","parkingfacilityname":"Knauthain","totalnumvacantparkingspaces":30,"totalparkingcapacity":30,"phenomenontime":"09.03.2026 04:20:00"}}]}""",
            ),
            now,
        )
        assertEquals(listOf(440, null), parks.map { it.available })
        assertEquals(698, parks.first().total)
    }

    @Test
    fun luxembourgKeepsParkAndRideAndHidesBrokenSensors() {
        val parks = luxembourgParks(
            json(
                """{"parking":{
                  "26":{"id":26,"titre":"Kockelscheuer","total":567,"actuel":104,"ouvert":true,"panne":false,"localisation":{"latitude":49.565774,"longitude":6.10772,"quartier":{"fr":"Park and Ride"}}},
                  "27":{"id":27,"titre":"Bouillon","total":2194,"actuel":0,"ouvert":true,"panne":true,"localisation":{"latitude":49.6,"longitude":6.1,"quartier":{"fr":"Park and Ride"}}},
                  "1":{"id":1,"titre":"Monterey","total":300,"actuel":20,"ouvert":true,"panne":false,"localisation":{"latitude":49.61,"longitude":6.12,"quartier":{"fr":"Centre"}}}}}""",
            ),
        )
        assertEquals(listOf("Kockelscheuer", "Bouillon"), parks.map { it.name })
        assertEquals(listOf(104, null), parks.map { it.available })
    }
}
