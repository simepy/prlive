package fr.prlive.shared.cities

import fr.prlive.shared.model.ParkRelay
import fr.prlive.shared.util.nowMs
import io.ktor.client.HttpClient
import io.ktor.client.request.parameter
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

private const val WFS = "https://geodienste.leipzig.de/l5/Amt66/pr_anlage_belegung_lastrecord/MapServer/WFSServer"

private val BERLIN = TimeZone.of("Europe/Berlin")

/** Leipzig P+R occupancy from the city's WFS service; every feature is a P+R site. */
internal suspend fun leipzig(client: HttpClient): List<ParkRelay> {
    val root = client.getJson(WFS) {
        parameter("SERVICE", "WFS")
        parameter("request", "GetFeature")
        parameter("typeName", "pr_anlage_belegung_lastrecord:pr_anlage_belegung_lastrecord")
        parameter("outputFormat", "GEOJSON")
    }
    return leipzigParks(root.jsonObject, nowMs())
}

/** Times are local ("23.11.2026 12:50:00"). */
internal fun leipzigParks(root: JsonObject, nowMs: Long): List<ParkRelay> =
    root["features"].objects().mapNotNull { feature ->
        val properties = feature.obj("properties") ?: return@mapNotNull null
        val id = properties.string("id") ?: return@mapNotNull null
        val coordinates = feature.obj("geometry")?.array("coordinates")?.doubles()
        val total = properties.int("totalparkingcapacityoverride")?.takeIf { it > 0 } ?: properties.int("totalparkingcapacity")
        val fresh = isFresh(localToEpochMs(properties.string("phenomenontime"), BERLIN), nowMs)
        ParkRelay(
            id = id,
            name = cleanName(properties.string("parkingfacilityname") ?: id),
            address = properties.string("parkingfacilityaddress"),
            latitude = coordinates?.getOrNull(1) ?: return@mapNotNull null,
            longitude = coordinates.getOrNull(0) ?: return@mapNotNull null,
            capacity = total,
            available = properties.int("totalnumvacantparkingspaces")?.takeIf { fresh },
            totalPlaces = total,
        )
    }
