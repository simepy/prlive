package fr.prlive.shared

import fr.prlive.shared.cities.bordeauxPark
import fr.prlive.shared.cities.cityFromAddress
import fr.prlive.shared.cities.cleanName
import fr.prlive.shared.cities.grenobleParks
import fr.prlive.shared.cities.nantesPark
import fr.prlive.shared.cities.rennesPark
import fr.prlive.shared.cities.strasbourgParks
import fr.prlive.shared.model.AvailabilityLevel
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FranceProvidersTest {

    private fun json(text: String): JsonObject = Json.parseToJsonElement(text).jsonObject

    @Test
    fun bordeauxReadsStringCountsAndClosedState() {
        val park = bordeauxPark(
            json(
                """{"ident":"CUBPK41","nom":"Parc Relais Arlac","adresse":"Avenue de l'Argonne 33700 MERIGNAC",
                "geo_point_2d":{"lon":-0.62,"lat":44.83},"etat":"FERME","total":"393","libres":"391","np_total":"393"}""",
            ),
        )!!
        assertEquals("Arlac", park.name)
        assertEquals("Merignac", park.city)
        assertEquals(393, park.total)
        assertTrue(park.isClosed)
        assertEquals(AvailabilityLevel.Closed, park.level)
    }

    @Test
    fun nantesIgnoresCountsWithoutStatus() {
        val record = """{"grp_identifiant":"135","grp_nom":"P+R François Mitterrand","grp_statut":5,"grp_disponible":151,
            "grp_exploitation":207,"location":{"lon":-1.64,"lat":47.22}}"""
        val park = nantesPark(json(record))!!
        assertEquals("François Mitterrand", park.name)
        assertEquals(151, park.available)
        assertNull(nantesPark(json(record.replace("\"grp_statut\":5", "\"grp_statut\":0")))!!.available)
    }

    @Test
    fun rennesUsesRegularCarSpaces() {
        val park = rennesPark(
            json(
                """{"idparc":"CVI","nom":"Cesson-Viasilva","coordonnees":{"lon":-1.62,"lat":48.13},"capaciteparking":815,
                "etatouverture":"OUVERT","capacitesoliste":757,"jrdinfosoliste":268}""",
            ),
        )!!
        assertEquals(268, park.available)
        assertEquals(757, park.total)
    }

    @Test
    fun strasbourgKeepsOnlyParkAndRideJoinedWithLiveData() {
        val places = listOf(
            json("""{"idsurfs":"1376_DEP_2","name":"Parking Baggersee","types":"Cat_22_03;Cat_22_04","position":{"lon":7.75,"lat":48.55},"address":"Rue du Baggersee 67400 Illkirch-Graffenstaden France"}"""),
            json("""{"idsurfs":"1377_DEP_3","name":"Parking Bateliers","types":"Cat_22_02","position":{"lon":7.75,"lat":48.58}}"""),
        )
        val live = listOf(json("""{"idsurfs":"1376_DEP_2","libre":130,"total":460,"etat_descriptif":"Ouvert"}"""))
        val parks = strasbourgParks(places, live)
        assertEquals(listOf("Baggersee"), parks.map { it.name })
        assertEquals("Illkirch-Graffenstaden", parks.single().city)
        assertEquals(130, parks.single().available)
    }

    @Test
    fun grenobleKeepsParkAndRideWithLiveCountWhenReported() {
        val places = json(
            """{"features":[
              {"properties":{"id":"38151-P-001","nom":"ECHIROLLES - GARE","commune":"Échirolles","nb_pr":100},"geometry":{"coordinates":[5.71,45.14]}},
              {"properties":{"id":"38039-P-001","nom":"BERNIN CLOYÈRES","nb_pr":22},"geometry":{"coordinates":[5.86,45.27]}},
              {"properties":{"id":"38006-P-001","nom":"ALLEVARD","nb_pr":0},"geometry":{"coordinates":[6.07,45.39]}}]}""",
        )
        val live = json(
            """{"38151-P-001":{"nb_pr_libres":67,"nsv_id":1},"38039-P-001":{"nb_pr_libres":null,"nsv_id":0}}""",
        )
        val parks = grenobleParks(places, live)
        assertEquals(listOf("Echirolles - Gare", "Bernin Cloyères"), parks.map { it.name })
        assertEquals(listOf(67, null), parks.map { it.available })
        assertEquals(45.14, parks.first().latitude)
    }

    @Test
    fun cleansNamesFromEveryCity() {
        assertEquals("Neustrie 1", cleanName("P+R  Neustrie 1"))
        assertEquals("Wolfisheim Henri Rendu", cleanName("Parking P+R Wolfisheim Henri Rendu"))
        assertEquals("Kibitzenau", cleanName("Parking kibitzenau"))
        assertEquals("Le Fontanil Cornillon - Palluel", cleanName("LE FONTANIL CORNILLON - PALLUEL"))
        assertEquals("Pont-de-Claix l'Étoile", cleanName("PONT-DE-CLAIX L'ÉTOILE"))
        assertEquals("Eybens - Le Verderet", cleanName("EYBENS - LE VERDERET"))
        assertEquals("RAI", cleanName("RAI"))
        assertEquals("Strasbourg", cityFromAddress("4 Rue Catherine Kany 67000 Strasbourg France"))
    }
}
