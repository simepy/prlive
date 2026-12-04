package fr.prlive.shared.cities

import fr.prlive.shared.model.ParkRelay
import fr.prlive.shared.util.nowMs
import io.ktor.client.HttpClient
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

private const val FEED = "https://p-info.vorin-amsterdam.nl/v1/ParkingLocation.json"

private val NAME_NOISE = Regex("""^PR-\d+_\s*|\s*\(opendata\)|\s+P\+R$""", RegexOption.IGNORE_CASE)

/** Amsterdam garages feed; P+R are the entries named "PR-…". */
internal suspend fun amsterdam(client: HttpClient): List<ParkRelay> = amsterdamParks(client.getJson(FEED).jsonObject, nowMs())

/** Coordinates are [lat, lon]; counts are for short-stay spaces. */
internal fun amsterdamParks(root: JsonObject, nowMs: Long): List<ParkRelay> =
    root["features"].objects().mapNotNull { feature ->
        val properties = feature.obj("properties") ?: return@mapNotNull null
        val rawName = properties.string("Name")?.takeIf { it.startsWith("PR-") } ?: return@mapNotNull null
        val coordinates = feature.obj("geometry")?.array("coordinates")?.doubles()
        val capacity = properties.int("ShortCapacity")?.takeIf { it > 0 }
        val status = properties.string("Status")
        val fresh = isFresh(isoToEpochMs(properties.string("PubDate")), nowMs)
        val closed = fresh && status == "GESLOTEN"
        val working = fresh && capacity != null && status?.startsWith("STORING") != true
        ParkRelay(
            id = feature.string("Id") ?: rawName,
            name = cleanName(rawName.replace(NAME_NOISE, "")),
            latitude = coordinates?.getOrNull(0) ?: return@mapNotNull null,
            longitude = coordinates.getOrNull(1) ?: return@mapNotNull null,
            capacity = capacity,
            available = properties.int("FreeSpaceShort")?.takeIf { working && !closed },
            totalPlaces = capacity,
            isClosed = closed,
        )
    }
