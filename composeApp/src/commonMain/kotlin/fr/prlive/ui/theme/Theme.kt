package fr.prlive.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import fr.prlive.shared.model.AvailabilityLevel

private val LightColors = lightColorScheme(
    primary = Color(0xFF1558B0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7E3FF),
    onPrimaryContainer = Color(0xFF001B3F),
    secondary = Color(0xFF555F71),
    secondaryContainer = Color(0xFFD9E3F8),
    onSecondaryContainer = Color(0xFF121C2B),
    background = Color(0xFFF7F9FF),
    surface = Color(0xFFF7F9FF),
    surfaceContainerLow = Color(0xFFF1F3F9),
    surfaceContainer = Color(0xFFEBEEF4),
    surfaceContainerHigh = Color(0xFFE6E8EE),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFABC7FF),
    onPrimary = Color(0xFF002F66),
    primaryContainer = Color(0xFF00458F),
    onPrimaryContainer = Color(0xFFD7E3FF),
    secondary = Color(0xFFBDC7DC),
    secondaryContainer = Color(0xFF3E4759),
    onSecondaryContainer = Color(0xFFD9E3F8),
    background = Color(0xFF111318),
    surface = Color(0xFF111318),
    surfaceContainerLow = Color(0xFF191C20),
    surfaceContainer = Color(0xFF1D2024),
    surfaceContainerHigh = Color(0xFF282A2F),
)

/** Colors used to show how many spaces are left. */
@Immutable
data class AvailabilityColors(
    val high: Color,
    val medium: Color,
    val low: Color,
    val full: Color,
    val unknown: Color,
    val favorite: Color,
) {
    fun of(level: AvailabilityLevel): Color = when (level) {
        AvailabilityLevel.High -> high
        AvailabilityLevel.Medium -> medium
        AvailabilityLevel.Low -> low
        AvailabilityLevel.Full, AvailabilityLevel.Closed -> full
        AvailabilityLevel.Unknown -> unknown
    }
}

private val LightAvailability = AvailabilityColors(
    high = Color(0xFF1E8E3E),
    medium = Color(0xFFB06000),
    low = Color(0xFFD84315),
    full = Color(0xFFC5221F),
    unknown = Color(0xFF6B7280),
    favorite = Color(0xFFF2A600),
)

private val DarkAvailability = AvailabilityColors(
    high = Color(0xFF81C995),
    medium = Color(0xFFFDD663),
    low = Color(0xFFFFAB91),
    full = Color(0xFFF28B82),
    unknown = Color(0xFF9AA0A6),
    favorite = Color(0xFFFDD663),
)

val LocalAvailabilityColors = staticCompositionLocalOf { LightAvailability }

@Composable
fun PRLiveTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(
        LocalAvailabilityColors provides if (darkTheme) DarkAvailability else LightAvailability,
    ) {
        MaterialTheme(colorScheme = if (darkTheme) DarkColors else LightColors, content = content)
    }
}
