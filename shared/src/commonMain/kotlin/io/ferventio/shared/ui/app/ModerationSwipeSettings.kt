package io.ferventio.shared.ui.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.ferventio.shared.generated.resources.*
import io.ferventio.shared.settings.ModerationSwipes
import io.ferventio.shared.settings.SwipeAction
import io.ferventio.shared.settings.moderationHoldOptions
import io.ferventio.shared.settings.swipeTimeoutRange
import io.ferventio.shared.ui.chat.PracticeSwipeRow
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SwipeAction.label(short: Boolean = false): String = when (this) {
    SwipeAction.Delete -> stringResource(Res.string.quick_moderation_delete)
    SwipeAction.Ban -> stringResource(Res.string.quick_moderation_ban)
    is SwipeAction.Timeout -> when {
        seconds % 3600 == 0 -> stringResource(if (short) Res.string.swipe_short_hours else Res.string.swipe_hours, seconds / 3600)
        seconds % 60 == 0 -> stringResource(if (short) Res.string.swipe_short_minutes else Res.string.swipe_minutes, seconds / 60)
        else -> stringResource(if (short) Res.string.swipe_short_seconds else Res.string.swipe_seconds, seconds)
    }
}

@Composable
fun ModerationSwipeSettings(value: ModerationSwipes, onChange: (ModerationSwipes) -> Unit) {
    val defaults = remember { ModerationSwipes() }
    Column(Modifier.fillMaxWidth()) {
        SettingsSwitchRow(stringResource(Res.string.swipe_enabled), value.enabled) {
            onChange(value.copy(enabled = it))
        }
        Text(stringResource(Res.string.swipe_help), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(Res.string.swipe_hold), modifier = Modifier.padding(top = 12.dp),
            style = MaterialTheme.typography.labelLarge)
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            moderationHoldOptions.forEach { millis ->
                FilterChip(
                    selected = value.holdMillis == millis, onClick = { onChange(value.copy(holdMillis = millis)) },
                    label = { Text(stringResource(Res.string.swipe_ms, millis.toInt())) },
                )
            }
        }
        SwipeDirectionEditor(stringResource(Res.string.swipe_left), value.left, defaults.left) {
            onChange(value.copy(left = it))
        }
        SwipeDirectionEditor(stringResource(Res.string.swipe_right), value.right, defaults.right) {
            onChange(value.copy(right = it))
        }
        SwipePractice(value)
        Text(stringResource(Res.string.swipe_automod), modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SwipePractice(value: ModerationSwipes) {
    var result by remember(value) { mutableStateOf<SwipeAction?>(null) }
    val empty = value.left.isEmpty() && value.right.isEmpty()
    Text(stringResource(Res.string.swipe_practice), Modifier.padding(top = 8.dp),
        style = MaterialTheme.typography.labelLarge)
    Text(stringResource(Res.string.swipe_safe), Modifier.padding(top = 2.dp, bottom = 8.dp),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("moderation-practice"),
        color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = MaterialTheme.shapes.medium,
    ) {
        PracticeSwipeRow(value, onResult = { result = it }) {
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (value.left.isNotEmpty()) Icon(Icons.AutoMirrored.Filled.ArrowBack, null, Modifier.size(18.dp))
                val selected = result
                Text(
                    when {
                        empty -> stringResource(Res.string.swipe_empty)
                        selected == null -> stringResource(Res.string.swipe_sample)
                        else -> stringResource(Res.string.swipe_result, selected.label())
                    },
                    Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                    textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge,
                )
                if (value.right.isNotEmpty()) Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(18.dp))
            }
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
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClickLabel = stringResource(Res.string.swipe_edit)) { editing = true },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        Text(
            steps.map { it.label(short = true) }.joinToString(" → ").ifBlank { stringResource(Res.string.swipe_off) },
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(18.dp))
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
                val presets = listOf(10, 60, 300, 600, 3600).map { SwipeAction.Timeout(it) }.filterNot { it in actions }
                if (presets.isNotEmpty()) {
                    Text(stringResource(Res.string.swipe_preset), style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        presets.forEach { timeout ->
                            FilterChip(selected = false, onClick = { rows = rows + SwipeStepDraft(timeout) },
                                label = { Text("+ " + timeout.label(short = true)) })
                        }
                    }
                }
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
