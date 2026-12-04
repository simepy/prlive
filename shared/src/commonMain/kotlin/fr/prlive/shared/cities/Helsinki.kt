package fr.prlive.shared.cities

import fr.prlive.shared.geo.GeoPoint
import fr.prlive.shared.geo.distanceTo
import fr.prlive.shared.model.ParkRelay
import fr.prlive.shared.util.nowMs
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

private const val API = "https://parking.fintraffic.fi/api/v1"

private val CENTER = GeoPoint(60.1699, 24.9384)

/** Sites further than this from the centre (for example in Tampere) are left out. */
private const val RADIUS_M = 60_000.0

/** HSL park-and-ride car utilizations from the Fintraffic parking API, then their facilities by id. */
internal suspend fun helsinki(client: HttpClient): List<ParkRelay> {
    val usages = client.getJson("$API/utilizations.json") {
        header("Digitraffic-User", "PRLive")
        parameter("limit", -1)
    }.objects().filter { it.string("capacityType") == "CAR" && it.string("usage") == "PARK_AND_RIDE" }
    if (usages.isEmpty()) return emptyList()
    val facilities = client.getJson("$API/facilities.json") {
        header("Digitraffic-User", "PRLive")
        usages.mapNotNull { it.int("facilityId") }.distinct().forEach { parameter("ids", it) }
        parameter("limit", -1)
    }.jsonObject["results"].objects()
    return helsinkiParks(usages, facilities, nowMs())
}

/** Each site is placed at the centre of its facility's bounding box. */
internal fun helsinkiParks(usages: List<JsonObject>, facilities: List<JsonObject>, nowMs: Long): List<ParkRelay> {
    val byId = facilities.associateBy { it.int("id") }
    return usages.mapNotNull { usage ->
        val id = usage.int("facilityId") ?: return@mapNotNull null
        val facility = byId[id] ?: return@mapNotNull null
        val box = facility.obj("location")?.array("bbox")?.doubles()?.filterNotNull()?.takeIf { it.size == 4 } ?: return@mapNotNull null
        val position = GeoPoint(latitude = (box[1] + box[3]) / 2, longitude = (box[0] + box[2]) / 2)
        if (position.distanceTo(CENTER) > RADIUS_M) return@mapNotNull null
        val names = facility.obj("name")
        val liveCapacity = usage.int("capacity")?.takeIf { it > 0 }
        val capacity = liveCapacity ?: facility.obj("builtCapacity")?.int("CAR")
        val fresh = isFresh(isoToEpochMs(usage.string("timestamp")), nowMs)
        val closed = fresh && usage.string("openNow") == "false"
        ParkRelay(
            id = id.toString(),
            name = cleanName(names?.string("en") ?: names?.string("fi") ?: id.toString()),
            latitude = position.latitude,
            longitude = position.longitude,
            capacity = capacity,
            available = usage.int("spacesAvailable")?.takeIf { fresh && !closed && liveCapacity != null },
            totalPlaces = capacity,
            isClosed = closed,
        )
    }
}
