package fr.prlive.ui.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.prlive.ui.resources.Res
import fr.prlive.ui.resources.support_body
import fr.prlive.ui.resources.support_title
import fr.prlive.ui.theme.AppIcons
import org.jetbrains.compose.resources.stringResource

private const val SUPPORT_URL = "https://ko-fi.com/simepy"

private val HeartRed = Color(0xFFE53935)

/** "Support P+R Live" link to the Ko-fi page. */
@Composable
fun SupportButton(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    val titleColor = if (isSystemInDarkTheme()) Color(0xFFE6BE7A) else Color(0xFF8A5A00)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button) { uriHandler.openUri(SUPPORT_URL) }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(AppIcons.Heart, contentDescription = null, tint = HeartRed, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(Res.string.support_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = titleColor,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(Res.string.support_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
