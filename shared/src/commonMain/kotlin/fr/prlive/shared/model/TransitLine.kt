package fr.prlive.shared.model

import kotlinx.serialization.Serializable

@Serializable
enum class TransitMode { Metro, Tram, Train, Bus }

/** A line serving a car park. Colors are hex RGB strings such as "E8308A". */
@Serializable
data class TransitLine(
    val code: String,
    val mode: TransitMode,
    val color: String,
    val textColor: String,
)
