package fr.prlive.shared.cities

import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

// Helpers shared by the city providers: lenient JSON access, timestamps and name cleanup.

internal fun JsonObject.string(key: String): String? =
    (this[key] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content?.takeIf { it.isNotBlank() }

/** Reads numbers sent either as JSON numbers or as strings. */
internal fun JsonObject.int(key: String): Int? = string(key)?.toDoubleOrNull()?.toInt()

internal fun JsonObject.double(key: String): Double? = string(key)?.toDoubleOrNull()

internal fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject

internal fun JsonObject.array(key: String): JsonArray? = this[key] as? JsonArray

internal fun JsonElement?.objects(): List<JsonObject> = (this as? JsonArray)?.filterIsInstance<JsonObject>().orEmpty()

internal fun JsonArray.doubles(): List<Double?> = map { (it as? JsonPrimitive)?.content?.toDoubleOrNull() }

/** Parses the body as JSON whatever its content type (some servers send application/geo+json). */
internal suspend fun HttpClient.getJson(url: String, block: HttpRequestBuilder.() -> Unit = {}): JsonElement =
    Json.parseToJsonElement(get(url, block).bodyAsText())

/** Counts older than this are treated as missing. */
internal const val STALE_AFTER_MS = 24 * 60 * 60 * 1000L

internal fun isFresh(updatedAtMs: Long?, nowMs: Long): Boolean = updatedAtMs != null && nowMs - updatedAtMs < STALE_AFTER_MS

/** "2026-11-23T14:13:37.000+02:00" or "2026-11-23T12:13:16Z" -> epoch milliseconds. */
internal fun isoToEpochMs(text: String?): Long? =
    text?.let { runCatching { kotlin.time.Instant.parse(it).toEpochMilliseconds() }.getOrNull() }

private val LOCAL_DATE_TIME = Regex("""(\d{1,4})[.-](\d{1,2})[.-](\d{1,4})[\sT]+(\d{1,2}):(\d{2})(?::(\d{2}))?""")

/** "2026-11-23  11:50:30", "23.11.2026 12:50:00" or "2026-11-23T11:50:30.25", local to [zone] -> epoch milliseconds. */
internal fun localToEpochMs(text: String?, zone: TimeZone): Long? {
    val match = text?.let { LOCAL_DATE_TIME.find(it) } ?: return null
    val numbers = match.groupValues.drop(1).map { it.toIntOrNull() ?: 0 }
    val (year, day) = if (match.groupValues[1].length == 4) numbers[0] to numbers[2] else numbers[2] to numbers[0]
    return runCatching {
        LocalDateTime(year, numbers[1], day, numbers[3], numbers[4], numbers[5]).toInstant(zone).toEpochMilliseconds()
    }.getOrNull()
}

private val NAME_PREFIX = Regex(
    """^(?:(?:parcs?|parking)\s+relais|parking|p\s*\+\s*r)\s+(?:(?:tcl|tbm|p\s*\+\s*r)\s+)?""",
    RegexOption.IGNORE_CASE,
)

/** "Parc Relais TCL Vaise 1" -> "Vaise 1", "P+R  Neustrie" -> "Neustrie", "ECHIROLLES - GARE" -> "Echirolles - Gare". */
internal fun cleanName(raw: String): String {
    val trimmed = raw.replace(NAME_PREFIX, "").replace(Regex("""\s+"""), " ").trim().ifEmpty { raw.trim() }
    val keepCase = trimmed.any { it.isLowerCase() } || trimmed.length <= 4
    return (if (keepCase) trimmed else titleCase(trimmed)).replaceFirstChar { it.uppercaseChar() }
}

private val SMALL_WORDS = setOf("de", "des", "du", "la", "le", "les", "et", "sur", "en", "aux", "au")

private fun titleCase(upper: String): String {
    val words = upper.lowercase().split(" ")
    return words.mapIndexed { wordIndex, word ->
        val startsSegment = wordIndex == 0 || words[wordIndex - 1] == "-"
        word.split("-").mapIndexed { partIndex, part ->
            if (!(startsSegment && partIndex == 0) && part in SMALL_WORDS) part else capitalize(part)
        }.joinToString("-")
    }.joinToString(" ")
}

/** "l'étoile" -> "l'Étoile", "gare" -> "Gare". */
private fun capitalize(part: String): String {
    val apostrophe = part.indexOf('\'')
    if (apostrophe in 1..2) return part.substring(0, apostrophe + 1) + part.substring(apostrophe + 1).replaceFirstChar { it.uppercaseChar() }
    return part.replaceFirstChar { it.uppercaseChar() }
}

private val POSTCODE_CITY = Regex("""\b\d{5}\s+([^\d,]+?)(?:\s+France)?\s*$""", RegexOption.IGNORE_CASE)

/** "4 Rue Catherine Kany 67000 Strasbourg France" -> "Strasbourg". */
internal fun cityFromAddress(address: String?): String? =
    address?.let { POSTCODE_CITY.find(it)?.groupValues?.get(1)?.trim() }?.let { if (it.any(Char::isLowerCase)) it else titleCase(it) }
