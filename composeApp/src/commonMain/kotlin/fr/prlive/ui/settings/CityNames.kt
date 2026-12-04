package fr.prlive.ui.settings

import fr.prlive.shared.model.City
import fr.prlive.shared.model.Country
import fr.prlive.ui.resources.Res
import fr.prlive.ui.resources.city_amsterdam
import fr.prlive.ui.resources.city_bordeaux
import fr.prlive.ui.resources.city_grenoble
import fr.prlive.ui.resources.city_hamburg
import fr.prlive.ui.resources.city_helsinki
import fr.prlive.ui.resources.city_leipzig
import fr.prlive.ui.resources.city_luxembourg
import fr.prlive.ui.resources.city_lyon
import fr.prlive.ui.resources.city_madrid
import fr.prlive.ui.resources.city_nantes
import fr.prlive.ui.resources.city_prague
import fr.prlive.ui.resources.city_rennes
import fr.prlive.ui.resources.city_strasbourg
import fr.prlive.ui.resources.city_switzerland
import fr.prlive.ui.resources.country_czechia
import fr.prlive.ui.resources.country_finland
import fr.prlive.ui.resources.country_france
import fr.prlive.ui.resources.country_germany
import fr.prlive.ui.resources.country_luxembourg
import fr.prlive.ui.resources.country_netherlands
import fr.prlive.ui.resources.country_spain
import fr.prlive.ui.resources.country_switzerland
import org.jetbrains.compose.resources.StringResource

val City.nameRes: StringResource
    get() = when (this) {
        City.Amsterdam -> Res.string.city_amsterdam
        City.Bordeaux -> Res.string.city_bordeaux
        City.Grenoble -> Res.string.city_grenoble
        City.Hamburg -> Res.string.city_hamburg
        City.Helsinki -> Res.string.city_helsinki
        City.Leipzig -> Res.string.city_leipzig
        City.Luxembourg -> Res.string.city_luxembourg
        City.Lyon -> Res.string.city_lyon
        City.Madrid -> Res.string.city_madrid
        City.Nantes -> Res.string.city_nantes
        City.Prague -> Res.string.city_prague
        City.Rennes -> Res.string.city_rennes
        City.Strasbourg -> Res.string.city_strasbourg
        City.Switzerland -> Res.string.city_switzerland
    }

val Country.nameRes: StringResource
    get() = when (this) {
        Country.Czechia -> Res.string.country_czechia
        Country.Finland -> Res.string.country_finland
        Country.France -> Res.string.country_france
        Country.Germany -> Res.string.country_germany
        Country.Luxembourg -> Res.string.country_luxembourg
        Country.Netherlands -> Res.string.country_netherlands
        Country.Spain -> Res.string.country_spain
        Country.Switzerland -> Res.string.country_switzerland
    }
