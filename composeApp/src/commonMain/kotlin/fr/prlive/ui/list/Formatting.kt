package fr.prlive.ui.list

import androidx.compose.runtime.Composable
import fr.prlive.ui.resources.Res
import fr.prlive.ui.resources.decimal_separator
import fr.prlive.ui.resources.distance_km
import fr.prlive.ui.resources.distance_m
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt
import kotlin.time.Instant

/** "14:05" in the device time zone. */
fun formatTime(epochMs: Long): String {
    val time = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(TimeZone.currentSystemDefault())
    return "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"
}

/** "850 m", "2.4 km" or "12 km", localized. */
@Composable
fun formatDistance(meters: Double): String = when {
    meters < 1_000 -> stringResource(Res.string.distance_m, ((meters / 10).roundToInt() * 10).coerceAtLeast(10))
    meters < 10_000 -> {
        val tenths = (meters / 100).roundToInt()
        stringResource(Res.string.distance_km, "${tenths / 10}${stringResource(Res.string.decimal_separator)}${tenths % 10}")
    }
    else -> stringResource(Res.string.distance_km, (meters / 1_000).roundToInt().toString())
}
