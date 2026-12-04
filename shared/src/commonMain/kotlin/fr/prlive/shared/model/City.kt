package fr.prlive.shared.model

import fr.prlive.shared.ServerConfig

/**
 * A city whose Park-and-Ride car parks the app can show.
 * [id] is used in storage keys; [dataSource] is shown in the app to credit the data.
 * Cities with [needsServer] are only available when the app is built with a server address.
 */
enum class City(val id: String, val country: Country, val dataSource: String, val needsServer: Boolean = false) {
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
    Switzerland("switzerland", Country.Switzerland, "SBB P+Rail, opentransportdata.swiss (estimates)", needsServer = true),
    ;

    val isAvailable: Boolean get() = !needsServer || ServerConfig.URL.isNotEmpty()

    companion object {
        fun fromId(id: String?): City? = entries.firstOrNull { it.id == id }

        /** Cities this build can show. */
        val available: List<City> get() = entries.filter { it.isAvailable }
    }
}

/** Countries in the order they are listed: France first, then alphabetically. */
enum class Country { France, Czechia, Finland, Germany, Luxembourg, Netherlands, Spain, Switzerland }
