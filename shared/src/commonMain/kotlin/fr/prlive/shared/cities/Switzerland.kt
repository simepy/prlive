package fr.prlive.shared.cities

import fr.prlive.shared.model.ParkRelay
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.math.roundToInt

/** SBB P+Rail car parks with their estimated occupancy, trimmed by the self-hosted server from the opentransportdata.swiss file. */
internal suspend fun switzerland(server: ServerApi): List<ParkRelay> =
    switzerlandParks(server.get("/v1/switzerland/parkings").jsonObject)

/** Free spaces are estimated from the capacity and the occupancy ratio (0 to 1). */
internal fun switzerlandParks(root: JsonObject): List<ParkRelay> =
    root["parks"].objects().mapNotNull { park ->
        val id = park.string("id") ?: return@mapNotNull null
        val capacity = park.int("capacity")?.takeIf { it > 0 }
        val occupancy = park.double("occupancy")?.coerceIn(0.0, 1.0)
        ParkRelay(
            id = id,
            name = cleanName(park.string("name") ?: id),
            city = park.string("city"),
            latitude = park.double("lat") ?: return@mapNotNull null,
            longitude = park.double("lon") ?: return@mapNotNull null,
            capacity = capacity,
            available = if (capacity != null && occupancy != null) ((1 - occupancy) * capacity).roundToInt() else null,
            totalPlaces = capacity,
            isEstimate = true,
        )
    }
