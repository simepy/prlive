package fr.prlive.shared.model


/**
 * A city whose Park-and-Ride car parks the app can show, or a Swiss canton for the SBB P+Rail car parks.
 * [id] is used in storage keys; [dataSource] is shown in the app to credit the data.
 * Cities with [needsServer] are only available when the app is built with a server address.
 * [canton] is the two-letter code of a Swiss canton.
 * [licence] is set when the data's licence must be named and linked in the app.
 */
enum class City(
    val id: String,
    val country: Country,
    val dataSource: String,
    val needsServer: Boolean = false,
    val canton: String? = null,
    val licence: DataLicence? = null,
) {
    Bordeaux("bordeaux", Country.France, "TBM – Bordeaux Métropole"),
    Grenoble("grenoble", Country.France, "M réso – SMMAG", licence = ODBL_SMMAG),
    Lyon("lyon", Country.France, "TCL – SYTRAL Mobilités, data.grandlyon.com", needsServer = true, licence = LICENCE_MOBILITES_TCL),
    Nantes("nantes", Country.France, "Naolib – Nantes Métropole", licence = ODBL_NANTES),
    Rennes("rennes", Country.France, "STAR – Rennes Métropole", licence = ODBL_STAR),
    Strasbourg("strasbourg", Country.France, "CTS – Eurométropole de Strasbourg"),
    Prague("prague", Country.Czechia, "Golemio – Operátor ICT, TSK Praha", needsServer = true),
    Helsinki("helsinki", Country.Finland, "HSL – Fintraffic (CC BY 4.0)"),
    Hamburg("hamburg", Country.Germany, "Freie und Hansestadt Hamburg, BWVI (dl-de/by-2-0)"),
    Leipzig("leipzig", Country.Germany, "Stadt Leipzig (dl-de/by-2-0)"),
    Luxembourg("luxembourg", Country.Luxembourg, "Ville de Luxembourg (CC BY)"),
    Amsterdam("amsterdam", Country.Netherlands, "Gemeente Amsterdam (CC BY 4.0)"),
    Madrid("madrid", Country.Spain, "EMT Madrid MobilityLabs – Powered by EMT de Madrid", needsServer = true),
    Aargau("ch-ag", Country.Switzerland, SBB, needsServer = true, canton = "AG"),
    BaselLandschaft("ch-bl", Country.Switzerland, SBB, needsServer = true, canton = "BL"),
    Bern("ch-be", Country.Switzerland, SBB, needsServer = true, canton = "BE"),
    Fribourg("ch-fr", Country.Switzerland, SBB, needsServer = true, canton = "FR"),
    Geneva("ch-ge", Country.Switzerland, SBB, needsServer = true, canton = "GE"),
    Glarus("ch-gl", Country.Switzerland, SBB, needsServer = true, canton = "GL"),
    Graubunden("ch-gr", Country.Switzerland, SBB, needsServer = true, canton = "GR"),
    Jura("ch-ju", Country.Switzerland, SBB, needsServer = true, canton = "JU"),
    Lucerne("ch-lu", Country.Switzerland, SBB, needsServer = true, canton = "LU"),
    Neuchatel("ch-ne", Country.Switzerland, SBB, needsServer = true, canton = "NE"),
    Schaffhausen("ch-sh", Country.Switzerland, SBB, needsServer = true, canton = "SH"),
    Schwyz("ch-sz", Country.Switzerland, SBB, needsServer = true, canton = "SZ"),
    Solothurn("ch-so", Country.Switzerland, SBB, needsServer = true, canton = "SO"),
    StGallen("ch-sg", Country.Switzerland, SBB, needsServer = true, canton = "SG"),
    Thurgau("ch-tg", Country.Switzerland, SBB, needsServer = true, canton = "TG"),
    Ticino("ch-ti", Country.Switzerland, SBB, needsServer = true, canton = "TI"),
    Uri("ch-ur", Country.Switzerland, SBB, needsServer = true, canton = "UR"),
    Valais("ch-vs", Country.Switzerland, SBB, needsServer = true, canton = "VS"),
    Vaud("ch-vd", Country.Switzerland, SBB, needsServer = true, canton = "VD"),
    Zug("ch-zg", Country.Switzerland, SBB, needsServer = true, canton = "ZG"),
    Zurich("ch-zh", Country.Switzerland, SBB, needsServer = true, canton = "ZH"),
    ;

    /** Whether the app can show this city with the server at [serverUrl] (empty when there is none). */
    fun isAvailable(serverUrl: String): Boolean = !needsServer || serverUrl.isNotEmpty()

    companion object {
        fun fromId(id: String?): City? = entries.firstOrNull { it.id == id }

        /** Cities the app can show with the server at [serverUrl]. */
        fun available(serverUrl: String): List<City> = entries.filter { it.isAvailable(serverUrl) }
    }
}

private const val SBB = "SBB P+Rail, opentransportdata.swiss (estimates)"

/** The licence [name] of the [dataset] published at [datasetUrl], with its text at [url]. */
class DataLicence(val name: String, val url: String, val dataset: String, val datasetUrl: String)

private val LICENCE_MOBILITES_TCL = DataLicence(
    name = "Licence Mobilités",
    url = "https://data.grandlyon.com/portail/fr/assets/licences/Licence_mobilit%C3%A9s_V_02_2021.pdf",
    dataset = "Parcs Relais du réseau TCL - disponibilités temps réel",
    datasetUrl = "https://www.data.gouv.fr/datasets/parcs-relais-du-reseau-transports-en-commun-lyonnais-disponibilites-temps-reel",
)

private const val ODBL = "Open Database License (ODbL)"
private const val ODBL_URL = "https://opendatacommons.org/licenses/odbl/1-0/"

private val ODBL_SMMAG = DataLicence(
    name = ODBL,
    url = ODBL_URL,
    dataset = "Données de mobilité du SMMAG",
    datasetUrl = "https://data.mobilites-m.fr/donnees",
)

private val ODBL_NANTES = DataLicence(
    name = ODBL,
    url = ODBL_URL,
    dataset = "Disponibilités en temps réel des places dans les parkings-relais Naolib de Nantes Métropole",
    datasetUrl = "https://data.nantesmetropole.fr/explore/dataset/244400404_parcs-relais-nantes-metropole-disponibilites/",
)

private val ODBL_STAR = DataLicence(
    name = ODBL,
    url = ODBL_URL,
    dataset = "Etat des parcs-relais du réseau STAR en temps réel",
    datasetUrl = "https://data.explore.star.fr/explore/dataset/tco-parcsrelais-star-etat-tr/",
)

/** Countries in the order they are listed: France first, then alphabetically. */
enum class Country { France, Czechia, Finland, Germany, Luxembourg, Netherlands, Spain, Switzerland }
