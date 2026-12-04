package fr.prlive.shared.cities

import fr.prlive.shared.model.ParkRelay
import io.ktor.client.HttpClient
import kotlinx.serialization.json.JsonObject

private const val PORTAL = "https://data.nantesmetropole.fr"

/** Naolib P+R availability from Nantes Métropole open data. */
internal suspend fun nantes(client: HttpClient): List<ParkRelay> =
    client.odsRecords(PORTAL, "244400404_parcs-relais-nantes-metropole-disponibilites").mapNotNull(::nantesPark)

/** Status 0 means no data and 1 means closed. */
internal fun nantesPark(record: JsonObject): ParkRelay? {
    val id = record.string("grp_identifiant") ?: return null
    val location = record.obj("location") ?: return null
    val status = record.int("grp_statut")
    return ParkRelay(
        id = id,
        name = cleanName(record.string("grp_nom") ?: id),
        address = record.string("adresse"),
        latitude = location.double("lat") ?: return null,
        longitude = location.double("lon") ?: return null,
        capacity = record.int("grp_exploitation"),
        available = record.int("grp_disponible").takeIf { status != null && status != 0 },
        totalPlaces = record.int("grp_exploitation"),
        isClosed = status == 1,
    )
}
