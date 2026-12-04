package fr.prlive.shared.cities

import fr.prlive.shared.model.ParkRelay
import fr.prlive.shared.util.nowMs
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/** Standard spaces of the EMT car parks flagged as P+R ("Disuasorio") in EMT's open car-park list (datos.emtmadrid.es). */
private val PARK_AND_RIDE_CAPACITY = mapOf("5" to 902, "7" to 435, "74" to 414, "76" to 461, "78" to 224, "79" to 359, "80" to 3027)

private val MADRID = TimeZone.of("Europe/Madrid")

/** EMT Madrid car-park availability, served by the self-hosted server. */
internal suspend fun madrid(server: ServerApi): List<ParkRelay> =
    madridParks(server.get("/v1/madrid/parkings").jsonObject, nowMs())

/** Keeps the P+R car parks; `lastUpd` is Madrid local time. The availability feed has no capacity, so it comes from the open list. */
internal fun madridParks(root: JsonObject, nowMs: Long): List<ParkRelay> =
    root["data"].objects().filter { it.string("id") in PARK_AND_RIDE_CAPACITY }.mapNotNull { record ->
        val id = record.string("id") ?: return@mapNotNull null
        val coordinates = record.obj("geometry")?.array("coordinates")?.doubles()
        val total = record.int("parkingSpaces")?.takeIf { it > 0 } ?: PARK_AND_RIDE_CAPACITY[id]
        val fresh = isFresh(localToEpochMs(record.string("lastUpd"), MADRID), nowMs)
        ParkRelay(
            id = id,
            name = cleanName(record.string("name") ?: id),
            address = record.string("address"),
            latitude = coordinates?.getOrNull(1) ?: return@mapNotNull null,
            longitude = coordinates.getOrNull(0) ?: return@mapNotNull null,
            capacity = total,
            available = record.int("freeParking")?.takeIf { fresh },
            totalPlaces = total,
        )
    }
