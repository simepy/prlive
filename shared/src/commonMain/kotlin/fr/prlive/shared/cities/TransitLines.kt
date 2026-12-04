package fr.prlive.shared.cities

import fr.prlive.shared.model.City
import fr.prlive.shared.model.ParkLines
import fr.prlive.shared.model.ParkRelay
import fr.prlive.shared.model.TransitLine
import fr.prlive.shared.model.TransitMode
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.jsonObject

/** Metro, then tram (T lines first), then train, then Chrono buses, then other buses in numeric order. */
internal val lineOrder: Comparator<TransitLine> = compareBy<TransitLine> { it.mode.ordinal }
    .thenBy { rank(it) }
    .thenBy { LINE_NUMBER.find(it.code)?.value?.toIntOrNull() ?: Int.MAX_VALUE }
    .thenBy { it.code }

private val LINE_NUMBER = Regex("""\d+""")

private fun rank(line: TransitLine): Int = when (line.mode) {
    TransitMode.Tram -> if (line.code.matches(Regex("""T\d+"""))) 0 else 1
    TransitMode.Bus -> when {
        line.code.matches(Regex("""C\d+.*""")) -> 0
        line.code.first().isDigit() -> 1
        else -> 2
    }
    else -> 0
}

/** Black on light colors, white on dark ones. */
internal fun textColorOn(hex: String): String {
    val rgb = hex.toIntOrNull(16) ?: return "FFFFFF"
    val luminance = (0.299 * (rgb shr 16 and 0xFF) + 0.587 * (rgb shr 8 and 0xFF) + 0.114 * (rgb and 0xFF)) / 255
    return if (luminance > 0.65) "000000" else "FFFFFF"
}

/** The server's first OpenStreetMap lookup for a city can take a few minutes; later ones are cached. */
private const val LINES_REQUEST_TIMEOUT_MS = 5 * 60_000L

/** Lines near [parks] of [city] from OpenStreetMap, computed by the self-hosted server. */
internal suspend fun ServerApi.osmParkLines(city: City, parks: List<ParkRelay>): ParkLines {
    val request = buildJsonObject {
        put("city", city.id)
        put(
            "parks",
            buildJsonArray {
                parks.forEach { park ->
                    add(
                        buildJsonObject {
                            put("id", park.id)
                            put("lat", park.latitude)
                            put("lon", park.longitude)
                        },
                    )
                }
            },
        )
    }
    return osmParkLines(post("/v1/lines", request, LINES_REQUEST_TIMEOUT_MS).jsonObject)
}

/** Parses `{"parks": {"<id>": [{"route", "ref", "colour", "service", "by_night"}]}}`, one line per mode and ref. */
internal fun osmParkLines(root: JsonObject): ParkLines =
    ParkLines(
        byPark = root.obj("parks").orEmpty().mapValues { (_, routes) ->
            routes.objects().mapNotNull(::osmLine).distinctBy { it.mode to it.code }.sortedWith(lineOrder)
        },
    )

private val EXCLUDED_SERVICES = setOf("long_distance", "high_speed", "national", "international", "night", "school")
private val LONG_DISTANCE_BRANDS = Regex("""^(IC|ICE|EC|EN|NJ|TGV|OUIGO|RJX?)\b.*""", RegexOption.IGNORE_CASE)
/** Night lines ("N12", "PL3" in Lyon) and school lines ("JD123" in Lyon). */
private val NIGHT_OR_SCHOOL_LINE = Regex("""^(N|PL|JD)\d+.*|.*night.*""", RegexOption.IGNORE_CASE)

/** Express duplicates ("89EX") and combined variants ("120/122"). */
private val VARIANT = Regex(""".*EX$|.*/.*""", RegexOption.IGNORE_CASE)

/**
 * A line from OpenStreetMap route tags. Night and school lines, express and combined variants, long-distance trains
 * and train numbers are left out;
 * colors come from `colour` (hex or CSS name), grey otherwise.
 */
internal fun osmLine(route: JsonObject): TransitLine? {
    val ref = route.string("ref")?.trim()?.takeIf { it.length <= 8 } ?: return null
    val mode = when (route.string("route")) {
        "subway", "monorail" -> TransitMode.Metro
        "tram", "light_rail" -> TransitMode.Tram
        "train" -> TransitMode.Train
        "bus", "trolleybus" -> TransitMode.Bus
        else -> return null
    }
    if (route.string("by_night") == "only" || route.string("service") in EXCLUDED_SERVICES) return null
    if ((mode == TransitMode.Bus || mode == TransitMode.Tram) && (NIGHT_OR_SCHOOL_LINE.matches(ref) || VARIANT.matches(ref))) return null
    if (mode == TransitMode.Train && (ref.all(Char::isDigit) || LONG_DISTANCE_BRANDS.matches(ref))) return null
    val color = osmColor(route.string("colour")) ?: "6B7280"
    return TransitLine(code = ref, mode = mode, color = color, textColor = textColorOn(color))
}

private val CSS_COLORS = mapOf(
    "black" to "000000", "white" to "FFFFFF", "red" to "FF0000", "green" to "008000", "blue" to "0000FF",
    "yellow" to "FFFF00", "orange" to "FFA500", "purple" to "800080", "pink" to "FFC0CB", "brown" to "A52A2A",
    "grey" to "808080", "gray" to "808080", "navy" to "000080", "maroon" to "800000", "olive" to "808000",
    "teal" to "008080", "lime" to "00FF00", "aqua" to "00FFFF", "cyan" to "00FFFF", "magenta" to "FF00FF",
    "fuchsia" to "FF00FF", "silver" to "C0C0C0", "gold" to "FFD700", "violet" to "EE82EE",
    "darkblue" to "00008B", "darkgreen" to "006400", "darkred" to "8B0000", "lightblue" to "ADD8E6",
)

/** "#E3000F" -> "E3000F", "#e30" -> "EE3300", "red" -> "FF0000"; null when not a color. */
internal fun osmColor(value: String?): String? {
    val text = value?.trim()?.lowercase() ?: return null
    CSS_COLORS[text]?.let { return it }
    val hex = text.removePrefix("#")
    if (!hex.all { it in '0'..'9' || it in 'a'..'f' }) return null
    return when (hex.length) {
        6 -> hex.uppercase()
        3 -> hex.map { "$it$it" }.joinToString("").uppercase()
        else -> null
    }
}

private fun JsonObject?.orEmpty(): JsonObject = this ?: JsonObject(emptyMap())
