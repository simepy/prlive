package fr.prlive.shared.geo

import fr.prlive.shared.model.ParkRelay
import kotlinx.serialization.Serializable
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

@Serializable
data class GeoPoint(val latitude: Double, val longitude: Double)

private const val EARTH_RADIUS_M = 6_371_000.0

/** Great-circle distance in meters (haversine). */
fun GeoPoint.distanceTo(other: GeoPoint): Double {
    val dLat = (other.latitude - latitude).toRadians()
    val dLon = (other.longitude - longitude).toRadians()
    val a = sin(dLat / 2).pow(2) +
        cos(latitude.toRadians()) * cos(other.latitude.toRadians()) * sin(dLon / 2).pow(2)
    return 2 * EARTH_RADIUS_M * asin(sqrt(a))
}

val ParkRelay.location: GeoPoint get() = GeoPoint(latitude, longitude)

private fun Double.toRadians() = this * kotlin.math.PI / 180.0
