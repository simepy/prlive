package fr.prlive.shared.cities

import fr.prlive.shared.cities.lyon.LyonProvider
import fr.prlive.shared.model.City
import fr.prlive.shared.model.ParkLines
import fr.prlive.shared.model.ParkRelay
import io.ktor.client.HttpClient

/** The provider of each city and of its transit lines. Sources that need credentials, and the lines, go through the server at [serverUrl]. */
internal class CityProviders(private val client: HttpClient, val serverUrl: String) {

    private val server = serverUrl.takeIf { it.isNotEmpty() }?.let { ServerApi(client, it) }

    private val lyon = server?.let { LyonProvider(client, it) }

    fun forCity(city: City): ParkProvider = when (city) {
        City.Amsterdam -> ParkProvider { amsterdam(client) }
        City.Bordeaux -> ParkProvider { bordeaux(client) }
        City.Grenoble -> ParkProvider { grenoble(client) }
        City.Hamburg -> ParkProvider { hamburg(client) }
        City.Helsinki -> ParkProvider { helsinki(client) }
        City.Leipzig -> ParkProvider { leipzig(client) }
        City.Luxembourg -> ParkProvider { luxembourg(client) }
        City.Lyon -> checkNotNull(lyon) { "No server configured" }
        City.Madrid -> ParkProvider { madrid(requireServer()) }
        City.Nantes -> ParkProvider { nantes(client) }
        City.Prague -> ParkProvider { prague(requireServer()) }
        City.Rennes -> ParkProvider { rennes(client) }
        City.Strasbourg -> ParkProvider { strasbourg(client) }
        City.Aargau, City.BaselLandschaft, City.Bern, City.Fribourg, City.Geneva, City.Glarus, City.Graubunden, City.Jura,
        City.Lucerne, City.Neuchatel, City.Schaffhausen, City.Schwyz, City.Solothurn, City.StGallen, City.Thurgau,
        City.Ticino, City.Uri, City.Valais, City.Vaud, City.Zug, City.Zurich,
        -> ParkProvider { switzerland(requireServer(), checkNotNull(city.canton)) }
    }

    /** Lines near car parks, from OpenStreetMap through the server; null without a server. */
    val lines: (suspend (City, List<ParkRelay>) -> ParkLines)? = server?.let { api -> { city, parks -> api.osmParkLines(city, parks) } }

    private fun requireServer(): ServerApi = checkNotNull(server) { "No server configured" }
}
