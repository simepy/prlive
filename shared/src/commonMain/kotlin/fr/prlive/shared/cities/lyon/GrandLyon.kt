package fr.prlive.shared.cities.lyon

import fr.prlive.shared.cities.array
import fr.prlive.shared.cities.cleanName
import fr.prlive.shared.cities.doubles
import fr.prlive.shared.cities.getJson
import fr.prlive.shared.cities.int
import fr.prlive.shared.cities.isFresh
import fr.prlive.shared.cities.isoToEpochMs
import fr.prlive.shared.cities.obj
import fr.prlive.shared.cities.objects
import fr.prlive.shared.cities.string
import fr.prlive.shared.model.ParkRelay
import io.ktor.client.HttpClient
import io.ktor.client.request.parameter
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

private const val WFS = "https://data.grandlyon.com/geoserver/sytral/ows"

/** A TCL layer of the Grand Lyon WFS service. */
internal suspend fun HttpClient.grandLyonLayer(layer: String): JsonObject =
    getJson(WFS) {
        parameter("SERVICE", "WFS")
        parameter("VERSION", "2.0.0")
        parameter("request", "GetFeature")
        parameter("typename", "sytral:tcl_sytral.$layer")
        parameter("outputFormat", "application/json")
        parameter("SRSNAME", "EPSG:4326")
    }.jsonObject

/** P+R list from the open layer `tclparcrelaisst` (Licence Ouverte), without live counts. */
internal fun lyonParks(root: JsonObject): List<ParkRelay> =
    root["features"].objects().mapNotNull { feature ->
        val properties = feature.obj("properties") ?: return@mapNotNull null
        val id = properties.string("id") ?: return@mapNotNull null
        val point = feature.obj("geometry")?.firstPoint() ?: return@mapNotNull null
        ParkRelay(
            id = id,
            name = cleanName(properties.string("nom") ?: id),
            latitude = point.getOrNull(1) ?: return@mapNotNull null,
            longitude = point.getOrNull(0) ?: return@mapNotNull null,
            capacity = properties.int("capacite"),
        )
    }

/** Free spaces by car park id from the real-time layer `tclparcrelaistr`, served by the self-hosted server. */
internal fun lyonLiveCounts(root: JsonObject, nowMs: Long): Map<String, Int> =
    root["features"].objects().mapNotNull { feature ->
        val properties = feature.obj("properties") ?: return@mapNotNull null
        val id = properties.string("id") ?: return@mapNotNull null
        val available = properties.int("nb_tot_place_dispo") ?: return@mapNotNull null
        if (!isFresh(isoToEpochMs(properties.string("last_update")), nowMs)) return@mapNotNull null
        id to available
    }.toMap()

/** [lon, lat] of a Point or of the first point of a MultiPoint. */
private fun JsonObject.firstPoint(): List<Double?>? {
    val coordinates = array("coordinates") ?: return null
    return when (string("type")) {
        "MultiPoint" -> (coordinates.firstOrNull() as? JsonArray)?.doubles()
        else -> coordinates.doubles()
    }
}
