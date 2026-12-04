package fr.prlive.shared.cities

import fr.prlive.shared.model.ParkRelay
import fr.prlive.shared.util.nowMs
import io.ktor.client.HttpClient
import io.ktor.client.request.parameter
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

private const val WFS = "https://geodienste.hamburg.de/HH_WFS_P_und_R"

private val BERLIN = TimeZone.of("Europe/Berlin")

/** Hamburg P+R from the city's WFS service; every feature is a P+R site. */
internal suspend fun hamburg(client: HttpClient): List<ParkRelay> {
    val root = client.getJson(WFS) {
        parameter("SERVICE", "WFS")
        parameter("VERSION", "2.0.0")
        parameter("REQUEST", "GetFeature")
        parameter("TYPENAMES", "de.hh.up:p_und_r")
        parameter("OUTPUTFORMAT", "application/geo+json")
        parameter("SRSNAME", "EPSG:4326")
    }
    return hamburgParks(root.jsonObject, nowMs())
}

/** Names shared by several sites get their type ("Parkhaus", "Parkplatz") appended; ids combine name, type and address. */
internal fun hamburgParks(root: JsonObject, nowMs: Long): List<ParkRelay> {
    val features = root["features"].objects()
    val nameCounts = features.groupingBy { it.obj("properties")?.string("name") }.eachCount()
    return features.mapNotNull { feature ->
        val properties = feature.obj("properties") ?: return@mapNotNull null
        val name = properties.string("name") ?: return@mapNotNull null
        val coordinates = feature.obj("geometry")?.array("coordinates")?.doubles()
        val total = properties.int("stellplaetze_gesamt")
        val fresh = isFresh(localToEpochMs(properties.string("aktualitaet_belegungsdaten"), BERLIN), nowMs)
        val type = properties.string("art")
        val address = properties.string("adresse")
        ParkRelay(
            id = listOfNotNull(name, type, address).joinToString("|"),
            name = if ((nameCounts[name] ?: 0) > 1 && type != null) "$name ($type)" else name,
            city = cityFromAddress(address),
            address = address,
            latitude = coordinates?.getOrNull(1) ?: return@mapNotNull null,
            longitude = coordinates.getOrNull(0) ?: return@mapNotNull null,
            capacity = total,
            available = properties.int("stellplaetze_frei")?.takeIf { fresh && total != null },
            totalPlaces = total,
        )
    }
}
