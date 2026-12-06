package fr.prlive.ui.settings

import fr.prlive.shared.model.City
import fr.prlive.shared.model.Country
import fr.prlive.ui.resources.Res
import fr.prlive.ui.resources.canton_ag
import fr.prlive.ui.resources.canton_bl
import fr.prlive.ui.resources.canton_be
import fr.prlive.ui.resources.canton_fr
import fr.prlive.ui.resources.canton_ge
import fr.prlive.ui.resources.canton_gl
import fr.prlive.ui.resources.canton_gr
import fr.prlive.ui.resources.canton_ju
import fr.prlive.ui.resources.canton_lu
import fr.prlive.ui.resources.canton_ne
import fr.prlive.ui.resources.canton_sh
import fr.prlive.ui.resources.canton_sz
import fr.prlive.ui.resources.canton_so
import fr.prlive.ui.resources.canton_sg
import fr.prlive.ui.resources.canton_tg
import fr.prlive.ui.resources.canton_ti
import fr.prlive.ui.resources.canton_ur
import fr.prlive.ui.resources.canton_vs
import fr.prlive.ui.resources.canton_vd
import fr.prlive.ui.resources.canton_zg
import fr.prlive.ui.resources.canton_zh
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
        City.Aargau -> Res.string.canton_ag
        City.BaselLandschaft -> Res.string.canton_bl
        City.Bern -> Res.string.canton_be
        City.Fribourg -> Res.string.canton_fr
        City.Geneva -> Res.string.canton_ge
        City.Glarus -> Res.string.canton_gl
        City.Graubunden -> Res.string.canton_gr
        City.Jura -> Res.string.canton_ju
        City.Lucerne -> Res.string.canton_lu
        City.Neuchatel -> Res.string.canton_ne
        City.Schaffhausen -> Res.string.canton_sh
        City.Schwyz -> Res.string.canton_sz
        City.Solothurn -> Res.string.canton_so
        City.StGallen -> Res.string.canton_sg
        City.Thurgau -> Res.string.canton_tg
        City.Ticino -> Res.string.canton_ti
        City.Uri -> Res.string.canton_ur
        City.Valais -> Res.string.canton_vs
        City.Vaud -> Res.string.canton_vd
        City.Zug -> Res.string.canton_zg
        City.Zurich -> Res.string.canton_zh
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
