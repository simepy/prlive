package fr.prlive.shared

import fr.prlive.shared.cities.osmColor
import fr.prlive.shared.cities.osmParkLines
import fr.prlive.shared.cities.textColorOn
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals

class TransitLinesTest {

    private fun json(text: String): JsonObject = Json.parseToJsonElement(text).jsonObject

    private fun linesOf(routes: String): List<String> =
        osmParkLines(json("""{"parks":{"p":[$routes]}}""")).byPark.getValue("p").map { it.code }

    @Test
    fun ordersMetroTramTrainThenChronoAndNumberedBuses() {
        val lines = linesOf(
            """{"route":"bus","ref":"52"},{"route":"trolleybus","ref":"C8"},{"route":"bus","ref":"7"},
               {"route":"train","ref":"S6","service":"commuter"},{"route":"tram","ref":"T3"},{"route":"subway","ref":"D"}""",
        )
        assertEquals(listOf("D", "T3", "S6", "C8", "7", "52"), lines)
    }

    @Test
    fun keepsOneLinePerModeAndRefWithItsColor() {
        val result = osmParkLines(
            json(
                """{"parks":{"p":[{"route":"tram","ref":"10","colour":"#ce1f75"},{"route":"tram","ref":"10","colour":"#CE1F75"},
                  {"route":"bus","ref":"24","colour":"red"},{"route":"bus","colour":"#006685"}],"q":[]}}""",
            ),
        )
        assertEquals(listOf("10", "24"), result.byPark.getValue("p").map { it.code })
        assertEquals(listOf("CE1F75", "FF0000"), result.byPark.getValue("p").map { it.color })
        assertEquals(emptyList(), result.byPark.getValue("q"))
    }

    @Test
    fun dropsNightSchoolAndVariantLines() {
        val lines = linesOf(
            """{"route":"bus","ref":"31"},{"route":"bus","ref":"N75"},{"route":"bus","ref":"PL3"},{"route":"bus","ref":"JD700"},
               {"route":"bus","ref":"89EX"},{"route":"bus","ref":"120/122"},{"route":"bus","ref":"8","by_night":"only"},
               {"route":"bus","ref":"9","service":"school"},{"route":"tram","ref":"N17"}""",
        )
        assertEquals(listOf("31"), lines)
    }

    @Test
    fun dropsLongDistanceTrainsAndTrainNumbers() {
        val lines = linesOf(
            """{"route":"train","ref":"TER 20"},{"route":"train","ref":"IC 731"},{"route":"train","ref":"4655"},
               {"route":"train","ref":"TGV 405"},{"route":"train","ref":"C-7","service":"commuter"},
               {"route":"train","ref":"RE 12","service":"national"}""",
        )
        assertEquals(listOf("C-7", "TER 20"), lines)
    }

    @Test
    fun readsHexAndNamedColors() {
        assertEquals("E3000F", osmColor("#e3000f"))
        assertEquals("EE3300", osmColor("#e30"))
        assertEquals("FFFFFF", osmColor("white"))
        assertEquals(null, osmColor("rainbow"))
    }

    @Test
    fun picksReadableTextColors() {
        assertEquals("000000", textColorOn("FFDD00"))
        assertEquals("FFFFFF", textColorOn("004F9F"))
        assertEquals("FFFFFF", textColorOn("zzz"))
    }
}
