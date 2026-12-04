package fr.prlive.shared.cities

import fr.prlive.shared.model.ParkRelay
import io.ktor.client.HttpClient
import kotlinx.serialization.json.JsonObject

private const val PORTAL = "https://opendata.bordeaux-metropole.fr"

/** Bordeaux Métropole off-street car parks, filtered on the P+R tariff. */
internal suspend fun bordeaux(client: HttpClient): List<ParkRelay> =
    client.odsRecords(PORTAL, "st_park_p", where = "ta_type=\"PAYANT_TARIF_PARC_RELAIS\"").mapNotNull(::bordeauxPark)

internal fun bordeauxPark(record: JsonObject): ParkRelay? {
    val id = record.string("ident") ?: return null
    val point = record.obj("geo_point_2d") ?: return null
    val address = record.string("adresse")
    return ParkRelay(
        id = id,
        name = cleanName(record.string("nom") ?: id),
        city = cityFromAddress(address),
        address = address,
        latitude = point.double("lat") ?: return null,
        longitude = point.double("lon") ?: return null,
        capacity = record.int("np_total"),
        available = record.int("libres"),
        totalPlaces = record.int("total"),
        isClosed = record.string("etat") == "FERME",
    )
}
