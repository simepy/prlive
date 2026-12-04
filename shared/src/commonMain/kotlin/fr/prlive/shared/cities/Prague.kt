package fr.prlive.shared.cities

import fr.prlive.shared.model.ParkRelay
import fr.prlive.shared.util.resultNonCancellation
import fr.prlive.shared.util.nowMs
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/** Golemio P+R car parks with their latest occupancy, served by the self-hosted server. */
internal suspend fun prague(server: ServerApi): List<ParkRelay> = coroutineScope {
    val parks = async { server.get("/v1/prague/parkings").jsonObject }
    val measurements = async { resultNonCancellation { server.get("/v1/prague/measurements") } }
    withLiveData(measurements.await()) { pragueParks(parks.await(), it.objects(), nowMs()) }
}

/** Car parks joined with their measurement by `parking_id`; positions use the centroid. */
internal fun pragueParks(root: JsonObject, measurements: List<JsonObject>, nowMs: Long): List<ParkRelay> {
    val byId = measurements.associateBy { it.string("parking_id") }
    return root["features"].objects().mapNotNull { feature ->
        val properties = feature.obj("properties") ?: return@mapNotNull null
        val id = properties.string("id") ?: return@mapNotNull null
        val point = (properties.obj("centroid") ?: feature.obj("geometry"))?.array("coordinates")?.doubles()
        val measurement = byId[id]
        val fresh = isFresh(isoToEpochMs(measurement?.string("last_updated")), nowMs)
        val capacity = properties.int("capacity")
        ParkRelay(
            id = id,
            name = cleanName(properties.string("name") ?: id),
            city = properties.obj("address")?.string("address_locality"),
            latitude = point?.getOrNull(1) ?: return@mapNotNull null,
            longitude = point.getOrNull(0) ?: return@mapNotNull null,
            capacity = capacity,
            available = measurement?.int("free_spot_number")?.takeIf { fresh },
            totalPlaces = measurement?.int("total_spot_number") ?: capacity,
        )
    }
}
