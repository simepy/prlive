package fr.prlive.shared.model


/**
 * A city whose Park-and-Ride car parks the app can show, or a Swiss canton for the SBB P+Rail car parks.
 * [id] is used in storage keys; [dataSource] is shown in the app to credit the data.
 * Cities with [needsServer] are only available when the app is built with a server address.
 * [canton] is the two-letter code of a Swiss canton.
 */
enum class City(
    val id: String,
    val country: Country,
    val dataSource: String,
    val needsServer: Boolean = false,
    val canton: String? = null,
) {
    Bordeaux("bordeaux", Country.France, "TBM – Bordeaux Métropole"),
    Grenoble("grenoble", Country.France, "M réso – SMMAG"),
    Lyon("lyon", Country.France, "TCL – SYTRAL Mobilités, data.grandlyon.com", needsServer = true),
    Nantes("nantes", Country.France, "Naolib – Nantes Métropole"),
    Rennes("rennes", Country.France, "STAR – Rennes Métropole"),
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

/** Countries in the order they are listed: France first, then alphabetically. */
enum class Country { France, Czechia, Finland, Germany, Luxembourg, Netherlands, Spain, Switzerland }
