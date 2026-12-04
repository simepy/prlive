package fr.prlive.shared.cities

import fr.prlive.shared.model.ParkRelay
import fr.prlive.shared.util.resultNonCancellation
import io.ktor.client.HttpClient
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.JsonObject

private const val PORTAL = "https://data.strasbourg.eu"

/** Strasbourg car parks of type "parking relais" (`Cat_22_04`), joined with the live occupation feed. */
internal suspend fun strasbourg(client: HttpClient): List<ParkRelay> = coroutineScope {
    val places = async { client.odsRecords(PORTAL, "parkings") }
    val live = async { resultNonCancellation { client.odsRecords(PORTAL, "occupation-parkings-temps-reel") } }
    withLiveData(live.await()) { strasbourgParks(places.await(), it.orEmpty()) }
}

internal fun strasbourgParks(places: List<JsonObject>, live: List<JsonObject>): List<ParkRelay> {
    val states = live.associateBy { it.string("idsurfs") }
    return places.filter { it.string("types")?.split(";")?.contains("Cat_22_04") == true }.mapNotNull { place ->
        val id = place.string("idsurfs") ?: return@mapNotNull null
        val position = place.obj("position") ?: return@mapNotNull null
        val state = states[id]
        val status = state?.string("etat_descriptif")?.lowercase()
        val address = place.string("address")
        ParkRelay(
            id = id,
            name = cleanName(place.string("name") ?: id),
            city = cityFromAddress(address),
            address = address,
            latitude = position.double("lat") ?: return@mapNotNull null,
            longitude = position.double("lon") ?: return@mapNotNull null,
            capacity = state?.int("total"),
            available = state?.int("libre")?.takeIf { status == "ouvert" },
            totalPlaces = state?.int("total"),
            isClosed = status == "fermé",
        )
    }
}
