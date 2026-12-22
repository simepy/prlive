package fr.prlive.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import fr.prlive.shared.data.defaultServerUrl
import fr.prlive.shared.data.normalizeServerUrl
import fr.prlive.ui.resources.Res
import fr.prlive.ui.resources.server_dialog_body
import fr.prlive.ui.resources.server_dialog_cancel
import fr.prlive.ui.resources.server_dialog_invalid
import fr.prlive.ui.resources.server_dialog_reset
import fr.prlive.ui.resources.server_dialog_save
import fr.prlive.ui.resources.server_dialog_title
import org.jetbrains.compose.resources.stringResource

/**
 * Edits the server address, starting from [serverUrl]. Saving the build's default, or "Use default"
 * when [isCustom], passes null to [onSave].
 */
@Composable
fun ServerDialog(serverUrl: String, isCustom: Boolean, onSave: (String?) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(serverUrl) }
    var invalid by rememberSaveable { mutableStateOf(false) }
    val save = {
        val url = normalizeServerUrl(text)
        if (url == null) invalid = true else onSave(url.takeUnless { it == defaultServerUrl })
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.server_dialog_title)) },
        text = {
            Column {
                Text(stringResource(Res.string.server_dialog_body))
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        invalid = false
                    },
                    singleLine = true,
                    isError = invalid,
                    supportingText = if (invalid) ({ Text(stringResource(Res.string.server_dialog_invalid)) }) else null,
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { save() }),
                )
            }
        },
        confirmButton = { TextButton(onClick = save) { Text(stringResource(Res.string.server_dialog_save)) } },
        dismissButton = {
            Row {
                if (isCustom) {
                    TextButton(onClick = { onSave(null) }) { Text(stringResource(Res.string.server_dialog_reset)) }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.server_dialog_cancel)) }
            }
        },
    )
}
