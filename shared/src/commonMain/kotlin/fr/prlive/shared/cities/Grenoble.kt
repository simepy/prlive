package fr.prlive.shared.cities

import fr.prlive.shared.model.ParkRelay
import fr.prlive.shared.util.resultNonCancellation
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

private const val API = "https://data.mobilites-m.fr/api"

/** Métromobilité car parks with P+R spaces, with live counts from the dynamic feed. */
internal suspend fun grenoble(client: HttpClient): List<ParkRelay> = coroutineScope {
    val places = async { client.get("$API/findType/json") { parameter("types", "parking") }.body<JsonObject>() }
    val live = async { resultNonCancellation { client.get("$API/dyn/parking/json").body<JsonObject>() } }
    withLiveData(live.await()) { grenobleParks(places.await(), it) }
}

/** Car parks with `nb_pr > 0`; counts are used when the service level (`nsv_id`) is reported. */
internal fun grenobleParks(places: JsonObject, live: JsonObject?): List<ParkRelay> =
    places["features"].objects().mapNotNull { feature ->
        val properties = feature.obj("properties") ?: return@mapNotNull null
        val total = properties.int("nb_pr")?.takeIf { it > 0 } ?: return@mapNotNull null
        val id = properties.string("id") ?: return@mapNotNull null
        val coordinates = feature.obj("geometry")?.array("coordinates")?.map { (it as? JsonPrimitive)?.doubleOrNull }
        val state = live?.obj(id)?.takeIf { (it.int("nsv_id") ?: 0) != 0 }
        ParkRelay(
            id = id,
            name = cleanName(properties.string("nom") ?: id),
            city = properties.string("commune"),
            address = properties.string("adresse"),
            latitude = coordinates?.getOrNull(1) ?: return@mapNotNull null,
            longitude = coordinates.getOrNull(0) ?: return@mapNotNull null,
            capacity = total,
            available = state?.let { it.int("nb_pr_libres") ?: it.int("nb_places_libres") },
        )
    }
