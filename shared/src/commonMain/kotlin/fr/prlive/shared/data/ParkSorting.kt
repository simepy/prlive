package fr.prlive.shared.data

import fr.prlive.shared.geo.GeoPoint
import fr.prlive.shared.geo.distanceTo
import fr.prlive.shared.geo.location
import fr.prlive.shared.model.ParkRelay

/** Favorites first, then by distance from [from] when known, otherwise live data first and by name. */
fun sortParks(parks: List<ParkRelay>, favorites: Set<String>, from: GeoPoint?): List<ParkRelay> {
    val byPosition: Comparator<ParkRelay> = if (from != null) {
        compareBy { it.location.distanceTo(from) }
    } else {
        compareBy<ParkRelay> { !it.hasRealtime }.thenBy { it.name.lowercase() }
    }
    return parks.sortedWith(compareBy<ParkRelay> { it.id !in favorites }.then(byPosition))
}

/** Car parks to show in a widget: favorites, then the closest ones that have real-time data. */
fun widgetParks(parks: List<ParkRelay>, favorites: Set<String>, from: GeoPoint?, limit: Int): List<ParkRelay> =
    sortParks(parks, favorites, from)
        .filter { it.id in favorites || it.hasRealtime }
        .take(limit)
