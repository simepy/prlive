package fr.prlive.shared.cities

import fr.prlive.shared.model.ParkRelay
import io.ktor.client.HttpClient
import kotlinx.serialization.json.JsonObject

private const val PORTAL = "https://data.explore.star.fr"

/** STAR P+R state from Rennes Métropole open data. */
internal suspend fun rennes(client: HttpClient): List<ParkRelay> =
    client.odsRecords(PORTAL, "tco-parcsrelais-star-etat-tr").mapNotNull(::rennesPark)

/** Counts are for regular cars ("solistes"), excluding disabled, electric and car-pool spaces. */
internal fun rennesPark(record: JsonObject): ParkRelay? {
    val id = record.string("idparc") ?: return null
    val position = record.obj("coordonnees") ?: return null
    return ParkRelay(
        id = id,
        name = cleanName(record.string("nom") ?: id),
        latitude = position.double("lat") ?: return null,
        longitude = position.double("lon") ?: return null,
        capacity = record.int("capacitesoliste") ?: record.int("capaciteparking"),
        available = record.int("jrdinfosoliste"),
        totalPlaces = record.int("capacitesoliste"),
        isClosed = record.string("etatouverture") == "FERME",
    )
}
