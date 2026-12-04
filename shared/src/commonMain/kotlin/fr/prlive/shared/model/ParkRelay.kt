package fr.prlive.shared.model

import kotlinx.serialization.Serializable

/** A Park-and-Ride car park with its latest availability. */
@Serializable
data class ParkRelay(
    val id: String,
    val name: String,
    val city: String? = null,
    val address: String? = null,
    val latitude: Double,
    val longitude: Double,
    val capacity: Int? = null,
    val available: Int? = null,
    val totalPlaces: Int? = null,
    val lines: List<TransitLine> = emptyList(),
    val isClosed: Boolean = false,
    /** True when [available] is estimated from an occupancy ratio rather than counted. */
    val isEstimate: Boolean = false,
) {
    val hasRealtime: Boolean get() = available != null || isClosed

    /** Total places, from real-time data when present, otherwise the nominal capacity. */
    val total: Int? get() = totalPlaces ?: capacity

    val level: AvailabilityLevel get() = if (isClosed) AvailabilityLevel.Closed else AvailabilityLevel.of(available, total)
}

enum class AvailabilityLevel {
    Unknown, Closed, Full, Low, Medium, High;

    companion object {
        fun of(available: Int?, total: Int?): AvailabilityLevel {
            if (available == null) return Unknown
            if (available <= 0) return Full
            val ratio = if (total != null && total > 0) available.toDouble() / total else 1.0
            return when {
                ratio < 0.10 || available < 10 -> Low
                ratio < 0.30 -> Medium
                else -> High
            }
        }
    }
}

/** Result of a refresh: all car parks of a city and when they were fetched. */
@Serializable
data class ParkSnapshot(
    val parks: List<ParkRelay>,
    val fetchedAtEpochMs: Long,
)
