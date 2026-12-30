package io.ferventio.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.ferventio.app.R
import io.ferventio.app.data.ViewerNote
import io.ferventio.app.data.ViewerNotesStore
import io.ferventio.app.domain.TwitchUser
import io.ferventio.shared.ui.app.ChatColorPicker
import io.ferventio.shared.ui.chat.chatMentionColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class ViewerNotes(private val store: ViewerNotesStore, initial: Map<String, ViewerNote>) {
    private val notes = mutableStateMapOf<String, ViewerNote>().apply { putAll(initial) }
    operator fun get(id: String) = notes[id]

    fun save(id: String, value: ViewerNote) {
        store.save(id, value)
        if (value == ViewerNote()) notes.remove(id) else notes[id] = value
    }
}

internal val LocalViewerNotes = compositionLocalOf<ViewerNotes?> { null }

@Composable
internal fun rememberViewerNotes(accountId: String?): ViewerNotes? {
    val context = LocalContext.current.applicationContext
    var notes by remember(accountId) { mutableStateOf<ViewerNotes?>(null) }
    LaunchedEffect(accountId) {
        val store = ViewerNotesStore(context, accountId)
        val initial = withContext(Dispatchers.IO) { store.load() }
        notes = ViewerNotes(store, initial)
    }
    return notes
}

@Composable
internal fun ViewerNoteAction(user: TwitchUser, notes: ViewerNotes, strings: AppResourceStrings) {
    val current = notes[user.id]
    var editing by remember(notes, user.id) { mutableStateOf(false) }
    TextButton(onClick = { editing = true }) {
        Icon(Icons.Default.Edit, null, Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        VerbatimText(strings.string(if (current == null) R.string.viewer_customize else R.string.viewer_edit))
    }
    if (editing) {
        ViewerNoteEditor(user, current ?: ViewerNote(), strings, onDismiss = { editing = false }) {
            notes.save(user.id, it)
            editing = false
        }
    }
}

@Composable
private fun ViewerNoteEditor(
    user: TwitchUser,
    current: ViewerNote,
    strings: AppResourceStrings,
    onDismiss: () -> Unit,
    onSave: (ViewerNote) -> Unit,
) {
    var alias by remember { mutableStateOf(current.alias) }
    var note by remember { mutableStateOf(current.note) }
    var color by remember { mutableStateOf(current.color) }
    val value = ViewerNote(alias.trim(), note.trim(), color)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    VerbatimText(
                        value.alias.ifBlank { user.displayName },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = color?.let { chatMentionColor(it, MaterialTheme.colorScheme.surfaceContainerHigh) }
                            ?: MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    VerbatimText("@${user.login}", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (value != ViewerNote()) {
                    IconButton(onClick = {
                        alias = ""
                        note = ""
                        color = null
                    }) {
                        Icon(Icons.Default.RestartAlt, localizedString("Сбросить"))
                    }
                }
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = alias,
                    onValueChange = { if (it.length <= ViewerNote.MAX_ALIAS) alias = it.replace(Regex("[\\r\\n]+"), " ") },
                    modifier = Modifier.fillMaxWidth().testTag("viewer-alias"),
                    label = { VerbatimText(strings.string(R.string.viewer_alias)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= ViewerNote.MAX_NOTE) note = it },
                    modifier = Modifier.fillMaxWidth().testTag("viewer-note"),
                    label = { VerbatimText(strings.string(R.string.viewer_note)) },
                    minLines = 2,
                    maxLines = 4,
                )
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VerbatimText(strings.string(R.string.viewer_color), Modifier.weight(1f))
                        TextButton(onClick = { color = null }, enabled = color != null) {
                            VerbatimText(strings.string(R.string.viewer_default))
                        }
                    }
                    ChatColorPicker(color ?: 0L, strings.stringArray(R.array.mention_color_names)) { color = it }
                }
                VerbatimText(strings.string(R.string.viewer_local), style = MaterialTheme.typography.bodySmall)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { LocalizedText("Отмена") } },
        confirmButton = {
            Button(onClick = { onSave(value) }, enabled = value != current) { LocalizedText("Сохранить") }
        },
    )
}
