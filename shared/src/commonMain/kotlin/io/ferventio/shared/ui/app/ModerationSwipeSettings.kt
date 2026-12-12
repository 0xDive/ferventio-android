package io.ferventio.shared.ui.app

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.key
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.ferventio.shared.generated.resources.*
import io.ferventio.shared.settings.ModerationSwipes
import io.ferventio.shared.settings.SwipeAction
import io.ferventio.shared.settings.swipeTimeoutRange
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SwipeAction.label(): String = when (this) {
    SwipeAction.Delete -> stringResource(Res.string.quick_moderation_delete)
    SwipeAction.Ban -> stringResource(Res.string.quick_moderation_ban)
    is SwipeAction.Timeout -> stringResource(Res.string.swipe_seconds, seconds)
}

@Composable
fun ModerationSwipeSettings(value: ModerationSwipes, onChange: (ModerationSwipes) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        LocalPreferenceSwitchRow(stringResource(Res.string.swipe_enabled), value.enabled) {
            onChange(value.copy(enabled = it))
        }
        Text(
            stringResource(Res.string.swipe_automod),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            stringResource(Res.string.swipe_help),
            modifier = Modifier.padding(vertical = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val defaults = remember { ModerationSwipes() }
        SwipeDirectionEditor(stringResource(Res.string.swipe_right), value.right, defaults.right) {
            onChange(value.copy(right = it))
        }
        SwipeDirectionEditor(stringResource(Res.string.swipe_left), value.left, defaults.left) {
            onChange(value.copy(left = it))
        }
    }
}

// Keep partially edited numbers out of live moderation settings until Save.
private class SwipeStepDraft(action: SwipeAction? = null) {
    val fixed = action?.takeUnless { it is SwipeAction.Timeout }
    var duration by mutableStateOf((action as? SwipeAction.Timeout)?.seconds?.toString().orEmpty())
    fun action() = fixed ?: duration.toIntOrNull()?.takeIf(swipeTimeoutRange::contains)?.let { SwipeAction.Timeout(it) }
}

@Composable
private fun SwipeDirectionEditor(
    title: String,
    steps: List<SwipeAction>,
    defaults: List<SwipeAction>,
    onSave: (List<SwipeAction>) -> Unit,
) {
    var editing by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clickable { editing = true }.padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        Text(
            steps.map { it.label() }.joinToString(" → ").ifBlank { stringResource(Res.string.swipe_off) },
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text("›")
    }
    if (!editing) return
    var rows by remember(steps) { mutableStateOf(steps.map(::SwipeStepDraft)) }
    val actions = rows.mapNotNull { it.action() }
    val duplicates = actions.size != actions.distinct().size
    fun move(from: Int, to: Int) {
        rows = rows.toMutableList().apply { add(to, removeAt(from)) }
    }
    AlertDialog(
        onDismissRequest = { editing = false },
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(Res.string.swipe_steps), style = MaterialTheme.typography.bodySmall)
                rows.forEachIndexed { index, row ->
                    key(row) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            if (row.fixed != null) {
                                Text(row.fixed.label(), Modifier.weight(1f))
                            } else {
                                OutlinedTextField(
                                    modifier = Modifier.weight(1f),
                                    value = row.duration,
                                    onValueChange = { if (it.length <= 7 && it.all(Char::isDigit)) row.duration = it },
                                    label = { Text(stringResource(Res.string.swipe_duration)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    isError = row.duration.isNotEmpty() && row.action() == null,
                                )
                            }
                            IconButton(modifier = Modifier.width(40.dp), enabled = index > 0, onClick = { move(index, index - 1) }) {
                                Icon(Icons.Default.KeyboardArrowUp, stringResource(Res.string.swipe_up))
                            }
                            IconButton(modifier = Modifier.width(40.dp), enabled = index < rows.lastIndex, onClick = { move(index, index + 1) }) {
                                Icon(Icons.Default.KeyboardArrowDown, stringResource(Res.string.swipe_down))
                            }
                            IconButton(modifier = Modifier.width(40.dp), onClick = { rows = rows - row }) {
                                Icon(Icons.Default.Close, stringResource(Res.string.swipe_remove))
                            }
                        }
                    }
                }
                if (duplicates) Text(stringResource(Res.string.swipe_duplicate), color = MaterialTheme.colorScheme.error)
                FlowRow {
                    TextButton(onClick = { rows = rows + SwipeStepDraft() }) { Text(stringResource(Res.string.swipe_add)) }
                    listOf(SwipeAction.Delete, SwipeAction.Ban).forEach { action ->
                        if (action !in actions) {
                            TextButton(onClick = { rows = rows + SwipeStepDraft(action) }) { Text("+ " + action.label()) }
                        }
                    }
                    TextButton(onClick = { rows = defaults.map(::SwipeStepDraft) }) {
                        Text(stringResource(Res.string.swipe_reset))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = actions.size == rows.size && !duplicates,
                onClick = { onSave(actions); editing = false },
            ) {
                Text(stringResource(Res.string.swipe_save))
            }
        },
        dismissButton = {
            TextButton(onClick = { editing = false }) { Text(stringResource(Res.string.quick_moderation_cancel)) }
        },
    )
}
