package io.ferventio.app.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import io.ferventio.app.R
import io.ferventio.app.domain.AppLanguage
import io.ferventio.app.domain.twitch.twitchChannelLogin

@Composable
internal fun AddChannelDialog(appLanguage: AppLanguage, onDismiss: () -> Unit, onAdd: (String) -> Unit) {
    var login by rememberSaveable { mutableStateOf("") }
    val normalized = twitchChannelLogin(login)
    val resources = rememberAppResourceStrings(appLanguage)
    val focus = remember { FocusRequester() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { LocalizedText("Добавить канал") },
        text = {
            LaunchedEffect(focus) { focus.requestFocus() }
            OutlinedTextField(
                value = login,
                modifier = Modifier.fillMaxWidth().focusRequester(focus).testTag(ADD_CHANNEL_INPUT_TEST_TAG),
                onValueChange = { login = it.take(512) },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Go,
                ),
                keyboardActions = KeyboardActions(onGo = { normalized?.let(onAdd) }),
                isError = login.isNotBlank() && normalized == null,
                label = { VerbatimText(resources.string(R.string.workspace_channel_login)) },
                placeholder = { VerbatimText(resources.string(R.string.workspace_channel_example)) },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(
                onClick = { normalized?.let(onAdd) },
                enabled = normalized != null,
                modifier = Modifier.testTag(ADD_CHANNEL_CONFIRM_TEST_TAG),
            ) {
                LocalizedText("Добавить")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { LocalizedText("Отмена") } },
    )
}
