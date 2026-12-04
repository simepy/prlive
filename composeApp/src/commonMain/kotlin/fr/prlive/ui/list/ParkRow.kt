package fr.prlive.ui.list

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.prlive.shared.model.AvailabilityLevel
import fr.prlive.shared.model.ParkRelay
import fr.prlive.ui.platform.MapApp
import fr.prlive.ui.resources.Res
import fr.prlive.ui.resources.badge_closed
import fr.prlive.ui.resources.badge_free
import fr.prlive.ui.resources.badge_full
import fr.prlive.ui.resources.capacity
import fr.prlive.ui.resources.closed
import fr.prlive.ui.resources.directions
import fr.prlive.ui.resources.favorite_add
import fr.prlive.ui.resources.favorite_remove
import fr.prlive.ui.resources.maps_apple
import fr.prlive.ui.resources.maps_google
import fr.prlive.ui.resources.maps_other
import fr.prlive.ui.resources.maps_waze
import fr.prlive.ui.resources.no_realtime
import fr.prlive.ui.resources.open_with
import fr.prlive.ui.resources.spaces_closed
import fr.prlive.ui.resources.spaces_free
import fr.prlive.ui.resources.spaces_free_estimate
import fr.prlive.ui.resources.spaces_full
import fr.prlive.ui.resources.spaces_full_estimate
import fr.prlive.ui.theme.AppIcons
import fr.prlive.ui.theme.LocalAvailabilityColors
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ParkRow(
    item: ParkItem,
    mapApps: List<MapApp>,
    onToggleFavorite: () -> Unit,
    onDirections: (MapApp) -> Unit,
    modifier: Modifier = Modifier,
) {
    val park = item.park
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AvailabilityBadge(park)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = park.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val town = park.city?.takeUnless { it.equals(park.name, ignoreCase = true) }
                val details = listOfNotNull(town, item.distanceMeters?.let { formatDistance(it) })
                if (details.isNotEmpty()) {
                    Text(
                        text = details.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (park.lines.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    LineBadges(park.lines)
                }
                Spacer(Modifier.height(6.dp))
                OccupancyLine(park)
            }
            FavoriteButton(item.isFavorite, onToggleFavorite)
            DirectionsButton(mapApps, onDirections)
        }
    }
}

@Composable
private fun AvailabilityBadge(park: ParkRelay) {
    val color by animateColorAsState(LocalAvailabilityColors.current.of(park.level))
    Box(
        modifier = Modifier
            .size(width = 64.dp, height = 60.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val available = park.available.takeUnless { park.isClosed }
            Text(
                text = available?.let { if (park.isEstimate) "≈$it" else "$it" } ?: "–",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1,
            )
            if (park.isClosed) {
                Text(
                    text = stringResource(Res.string.badge_closed),
                    style = MaterialTheme.typography.labelSmall,
                    color = color,
                    maxLines = 1,
                )
            } else if (available != null) {
                Text(
                    text = if (park.level == AvailabilityLevel.Full) {
                        stringResource(Res.string.badge_full)
                    } else {
                        pluralStringResource(Res.plurals.badge_free, available)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = color,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun OccupancyLine(park: ParkRelay) {
    val available = park.available
    val total = park.total
    if (park.isClosed) {
        Text(
            text = total?.let { stringResource(Res.string.spaces_closed, it) } ?: stringResource(Res.string.closed),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else if (available != null && total != null && total > 0) {
        val color = LocalAvailabilityColors.current.of(park.level)
        val progress by animateFloatAsState((available.toFloat() / total).coerceIn(0f, 1f))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            color = color,
            trackColor = color.copy(alpha = 0.18f),
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = when {
                available <= 0 && park.isEstimate -> stringResource(Res.string.spaces_full_estimate, total)
                available <= 0 -> stringResource(Res.string.spaces_full, total)
                park.isEstimate -> stringResource(Res.string.spaces_free_estimate, available, total)
                else -> stringResource(Res.string.spaces_free, available, total)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        val capacity = total?.let { " · " + stringResource(Res.string.capacity, it) }.orEmpty()
        Text(
            text = stringResource(Res.string.no_realtime) + capacity,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FavoriteButton(isFavorite: Boolean, onClick: () -> Unit) {
    val tint by animateColorAsState(
        if (isFavorite) LocalAvailabilityColors.current.favorite else MaterialTheme.colorScheme.onSurfaceVariant,
    )
    IconButton(onClick = onClick) {
        Icon(
            imageVector = if (isFavorite) AppIcons.Star else AppIcons.StarBorder,
            contentDescription = stringResource(if (isFavorite) Res.string.favorite_remove else Res.string.favorite_add),
            tint = tint,
        )
    }
}

@Composable
private fun DirectionsButton(mapApps: List<MapApp>, onDirections: (MapApp) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        FilledTonalIconButton(
            onClick = {
                if (mapApps.size > 1) expanded = true else onDirections(mapApps.firstOrNull() ?: MapApp.Other)
            },
        ) {
            Icon(AppIcons.Directions, contentDescription = stringResource(Res.string.directions))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Text(
                text = stringResource(Res.string.open_with),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
            mapApps.forEach { app ->
                DropdownMenuItem(
                    text = { Text(mapAppLabel(app)) },
                    onClick = {
                        expanded = false
                        onDirections(app)
                    },
                )
            }
        }
    }
}

@Composable
private fun mapAppLabel(app: MapApp): String = stringResource(
    when (app) {
        MapApp.Apple -> Res.string.maps_apple
        MapApp.Google -> Res.string.maps_google
        MapApp.Waze -> Res.string.maps_waze
        MapApp.Other -> Res.string.maps_other
    },
)
