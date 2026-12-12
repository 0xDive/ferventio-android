package io.ferventio.shared.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.ferventio.shared.generated.resources.*
import io.ferventio.shared.workspace.WorkspaceRuntimeStateHolder
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun WorkspaceEmptyState(
    state: WorkspaceRuntimeStateHolder,
    onAddChannel: (String) -> Unit,
    onAuthenticate: (() -> Unit)? = null,
) {
    var showDialog by remember { mutableStateOf(false) }
    WorkspaceWelcome(
        title = stringResource(Res.string.workspace_welcome),
        summary = stringResource(
            if (onAuthenticate == null) Res.string.workspace_no_channels_summary
            else Res.string.workspace_anonymous_no_channels_summary,
        ),
        addLabel = stringResource(Res.string.workspace_add_channel),
        signInLabel = stringResource(Res.string.auth_sign_in_with_twitch),
        onAdd = { showDialog = true },
        onAuthenticate = onAuthenticate,
        busy = state.mutationInFlight,
        error = state.mutationErrorMessage?.let { stringResource(Res.string.workspace_mutation_failed, it) },
    )
    if (showDialog) {
        WorkspaceAddChannelDialog(
            busy = state.mutationInFlight,
            canAddChannel = state.channels.size < MAX_WORKSPACE_CHANNELS,
            onDismiss = { showDialog = false },
            onAdd = onAddChannel,
        )
    }
}

@Composable
fun WorkspaceWelcome(
    title: String,
    summary: String,
    addLabel: String,
    signInLabel: String,
    onAdd: () -> Unit,
    onAuthenticate: (() -> Unit)?,
    busy: Boolean = false,
    error: String? = null,
) {
    Box(
        Modifier.fillMaxSize().navigationBarsPadding().verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 410.dp).fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            FerventioBrandMark(Modifier.size(92.dp))
            Spacer(Modifier.height(24.dp))
            Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            Text(
                summary,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
            val action = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            Button(onClick = onAdd, enabled = !busy, modifier = action, shape = MaterialTheme.shapes.medium) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                else Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text(addLabel, style = MaterialTheme.typography.titleMedium)
            }
            if (onAuthenticate != null) {
                Spacer(Modifier.height(10.dp))
                FilledTonalButton(
                    onClick = onAuthenticate,
                    enabled = !busy,
                    modifier = action,
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(signInLabel, style = MaterialTheme.typography.titleMedium)
                }
            }
            error?.let {
                Text(it, modifier = Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
