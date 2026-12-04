package fr.prlive.shared.model

import kotlinx.serialization.Serializable

/** Lines serving each car park of a city, keyed by car park id. */
@Serializable
data class ParkLines(
    val byPark: Map<String, List<TransitLine>>,
    val fetchedAtEpochMs: Long = 0,
    /** Version of the matching rules that produced this data. */
    val version: Int = 0,
    val cityId: String = "",
)
