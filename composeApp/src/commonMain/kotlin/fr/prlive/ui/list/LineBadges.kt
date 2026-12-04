package fr.prlive.ui.list

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.prlive.shared.model.TransitLine
import fr.prlive.shared.model.TransitMode
import fr.prlive.ui.resources.Res
import fr.prlive.ui.resources.line_bus
import fr.prlive.ui.resources.line_metro
import fr.prlive.ui.resources.line_train
import fr.prlive.ui.resources.line_tram
import fr.prlive.ui.resources.lines_more
import org.jetbrains.compose.resources.stringResource

/**
 * Lines serving a car park in their colors, on one line; lines that don't fit are summed up as "+N",
 * which shows them all on several lines when tapped. Tapping the lines then folds them back.
 */
@Composable
fun LineBadges(lines: List<TransitLine>, modifier: Modifier = Modifier) {
    if (lines.isEmpty()) return
    val description = lines.map { lineLabel(it) }.joinToString(", ")
    var expanded by rememberSaveable(lines) { mutableStateOf(false) }
    if (expanded) {
        FlowRow(
            modifier = modifier
                .clip(RoundedCornerShape(5.dp))
                .clickable(role = Role.Button) { expanded = false }
                .clearAndSetSemantics { contentDescription = description },
            horizontalArrangement = Arrangement.spacedBy(BadgeSpacing),
            verticalArrangement = Arrangement.spacedBy(BadgeSpacing),
        ) {
            lines.forEach { LineBadge(it) }
        }
    } else {
        OneLineBadges(lines, onExpand = { expanded = true }, modifier.clearAndSetSemantics { contentDescription = description })
    }
}

@Composable
private fun OneLineBadges(lines: List<TransitLine>, onExpand: () -> Unit, modifier: Modifier) {
    SubcomposeLayout(modifier) { constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val spacing = BadgeSpacing.roundToPx()
        val badges = subcompose("badges") { lines.forEach { LineBadge(it) } }.map { it.measure(loose) }
        fun rowWidth(count: Int) = badges.take(count).sumOf { it.width } + spacing * (count - 1).coerceAtLeast(0)

        var shown = badges.size
        var more: Placeable? = null
        if (rowWidth(shown) > constraints.maxWidth) {
            val reserve = subcompose("reserve") { MoreButton(badges.size, onExpand) }.first().measure(loose).width + spacing
            shown = (badges.size - 1 downTo 0).first { it == 0 || rowWidth(it) + reserve <= constraints.maxWidth }
            more = subcompose("more") { MoreButton(badges.size - shown, onExpand) }.first().measure(loose)
        }

        val height = maxOf(badges.take(shown).maxOfOrNull { it.height } ?: 0, more?.height ?: 0)
        val width = (rowWidth(shown) + (more?.let { it.width + if (shown > 0) spacing else 0 } ?: 0))
            .coerceAtMost(constraints.maxWidth)
        layout(width, height) {
            var x = 0
            badges.take(shown).forEach { badge ->
                badge.placeRelative(x, (height - badge.height) / 2)
                x += badge.width + spacing
            }
            more?.placeRelative(if (shown > 0) x else 0, (height - more.height) / 2)
        }
    }
}

private val BadgeSpacing = 4.dp

/** "+N" outlined like a badge; tapping it shows every line. */
@Composable
private fun MoreButton(count: Int, onClick: () -> Unit) {
    val shape = RoundedCornerShape(5.dp)
    Box(
        modifier = Modifier
            .height(20.dp)
            .defaultMinSize(minWidth = 24.dp)
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(Res.string.lines_more, count),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun LineBadge(line: TransitLine) {
    val background = hexColor(line.color, MaterialTheme.colorScheme.secondary)
    val content = hexColor(line.textColor, Color.White)
    val round = line.mode == TransitMode.Metro && line.code.length <= 2
    val shape = if (round) CircleShape else RoundedCornerShape(5.dp)
    val sizeModifier = if (round) Modifier.size(20.dp) else Modifier.height(20.dp).defaultMinSize(minWidth = 20.dp)
    val outline = if (background.luminance() > 0.85f) Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape) else Modifier
    Box(
        modifier = sizeModifier.clip(shape).background(background).then(outline).padding(horizontal = if (round) 0.dp else 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = line.code,
            color = content,
            fontSize = 11.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun lineLabel(line: TransitLine): String = stringResource(
    when (line.mode) {
        TransitMode.Metro -> Res.string.line_metro
        TransitMode.Tram -> Res.string.line_tram
        TransitMode.Train -> Res.string.line_train
        TransitMode.Bus -> Res.string.line_bus
    },
    line.code,
)

private fun hexColor(hex: String, fallback: Color): Color =
    hex.removePrefix("#").takeIf { it.length == 6 }?.toLongOrNull(16)?.let { Color(0xFF000000L or it) } ?: fallback
