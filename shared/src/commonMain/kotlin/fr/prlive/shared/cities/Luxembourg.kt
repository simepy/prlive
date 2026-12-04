package fr.prlive.shared.cities

import fr.prlive.shared.model.ParkRelay
import io.ktor.client.HttpClient
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

private const val FEED = "https://feed.vdl.lu/circulation/parking/feed.json"

/** Luxembourg City car parks in the "Park and Ride" district. */
internal suspend fun luxembourg(client: HttpClient): List<ParkRelay> = luxembourgParks(client.getJson(FEED).jsonObject)

/** Counts are hidden while the sensor is reported broken ("panne"). */
internal fun luxembourgParks(root: JsonObject): List<ParkRelay> {
    val lots: List<JsonElement> = when (val parking = root["parking"]) {
        is JsonObject -> parking.values.toList()
        is JsonArray -> parking
        else -> emptyList()
    }
    return lots.filterIsInstance<JsonObject>().filter { it.district() == "Park and Ride" }.mapNotNull { lot ->
        val location = lot.obj("localisation") ?: return@mapNotNull null
        val total = lot.int("total")
        val open = lot.string("ouvert") != "false"
        ParkRelay(
            id = lot.string("id") ?: return@mapNotNull null,
            name = cleanName(lot.string("titre") ?: return@mapNotNull null),
            latitude = location.double("latitude") ?: return@mapNotNull null,
            longitude = location.double("longitude") ?: return@mapNotNull null,
            capacity = total,
            available = lot.int("actuel")?.takeIf { open && lot.string("panne") != "true" },
            totalPlaces = total,
            isClosed = !open,
        )
    }
}

private fun JsonObject.district(): String? = when (val district = obj("localisation")?.get("quartier")) {
    is JsonObject -> district.string("fr")
    is JsonPrimitive -> district.content
    else -> null
}
