package fr.prlive.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import fr.prlive.ui.resources.Res
import fr.prlive.ui.resources.settings_server
import fr.prlive.ui.resources.settings_server_custom
import fr.prlive.ui.resources.settings_server_default
import fr.prlive.ui.resources.settings_server_hint
import fr.prlive.ui.resources.settings_server_none
import fr.prlive.ui.theme.AppIcons
import org.jetbrains.compose.resources.stringResource

/** Settings page showing the server address, which opens a dialog to change it. */
@Composable
fun ServerSettingsScreen(
    serverUrl: String,
    isCustomServer: Boolean,
    onServerChange: (String?) -> Unit,
    onBack: () -> Unit,
) {
    var editingServer by rememberSaveable { mutableStateOf(false) }
    SettingsScaffold(title = stringResource(Res.string.settings_server), onBack = onBack) {
        item(key = "server_hint") { Hint(stringResource(Res.string.settings_server_hint)) }
        item(key = "server") {
            ListItem(
                headlineContent = { Text(serverUrl.ifEmpty { stringResource(Res.string.settings_server_none) }) },
                supportingContent = { Text(stringResource(serverLabel(isCustomServer))) },
                trailingContent = { Icon(AppIcons.ChevronRight, contentDescription = null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable { editingServer = true },
            )
        }
    }
    if (editingServer) {
        ServerDialog(
            serverUrl = serverUrl,
            isCustom = isCustomServer,
            onSave = {
                onServerChange(it)
                editingServer = false
            },
            onDismiss = { editingServer = false },
        )
    }
}

/** "Your server" when the user set the address, otherwise "Default server". */
internal fun serverLabel(isCustomServer: Boolean) =
    if (isCustomServer) Res.string.settings_server_custom else Res.string.settings_server_default
