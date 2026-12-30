package io.ferventio.app.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.ferventio.app.R
import io.ferventio.app.data.FERVENTIO_SETTINGS_FILE_NAME
import io.ferventio.app.domain.ChatChannel
import io.ferventio.app.domain.FerventioUiState
import io.ferventio.app.domain.MessageDensity
import io.ferventio.shared.ui.app.ChatColorPicker
import io.ferventio.shared.ui.app.ChatStylePreview

internal data class ChannelAppearance(
    val font: Int? = null,
    val emotes: Int? = null,
    val density: MessageDensity? = null,
    val mention: Long? = null,
) {
    fun fontRatio(state: FerventioUiState): Float =
        (font ?: state.fontScalePercent).toFloat() / state.fontScalePercent.coerceIn(80, 150)
}

// A login stays the same when the anonymous IRC channel is resolved to a numeric ID.
internal class ChannelAppearanceStore(context: Context, login: String) {
    val preferences = context.getSharedPreferences(FERVENTIO_SETTINGS_FILE_NAME, Context.MODE_PRIVATE)
    val prefix = "channel_style.${login.lowercase()}."

    fun load() = ChannelAppearance(
        font = preferences.getInt(prefix + "font", 0).takeIf { it in 80..150 },
        emotes = preferences.getInt(prefix + "emotes", 0).takeIf { it in 75..200 },
        density = preferences.getString(prefix + "density", null)?.let { name ->
            MessageDensity.entries.find { it.name == name }
        },
        mention = preferences.getLong(prefix + "mention", 0).takeIf { it != 0L },
    )

    fun save(style: ChannelAppearance) {
        preferences.edit().apply {
            if (style.font == null) remove(prefix + "font") else putInt(prefix + "font", style.font)
            if (style.emotes == null) remove(prefix + "emotes") else putInt(prefix + "emotes", style.emotes)
            putString(prefix + "density", style.density?.name)
            if (style.mention == null) remove(prefix + "mention") else putLong(prefix + "mention", style.mention)
        }.apply()
    }
}

@Composable
internal fun rememberChannelAppearance(login: String): ChannelAppearance {
    val context = LocalContext.current.applicationContext
    val store = remember(login) { ChannelAppearanceStore(context, login) }
    var style by remember(store) { mutableStateOf(store.load()) }
    DisposableEffect(store) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key.startsWith(store.prefix)) style = store.load()
        }
        store.preferences.registerOnSharedPreferenceChangeListener(listener)
        style = store.load()
        onDispose { store.preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return style
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChannelAppearanceSheet(channel: ChatChannel, state: FerventioUiState, onDismiss: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val store = remember(channel.login) { ChannelAppearanceStore(context, channel.login) }
    val initial = remember(store) { store.load() }
    var style by remember(store) { mutableStateOf(initial) }
    val strings = rememberAppResourceStrings(state.appLanguage)
    val font = style.font ?: state.fontScalePercent
    val emotes = style.emotes ?: state.emoteScalePercent
    val density = style.density ?: state.messageDensity
    val mention = style.mention ?: state.mentionColorArgb
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 12.dp)) {
            VerbatimText("#${channel.displayName}", style = MaterialTheme.typography.titleLarge,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            VerbatimText(strings.string(R.string.channel_style_hint), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val body = MaterialTheme.typography.bodyMedium
                val ratio = style.fontRatio(state)
                MaterialTheme(typography = MaterialTheme.typography.copy(bodyMedium = body.copy(
                    fontSize = body.fontSize * ratio, lineHeight = body.lineHeight * ratio,
                ))) {
                    ChatStylePreview(
                        title = strings.string(R.string.chat_preview_title),
                        greeting = strings.string(R.string.chat_preview_hello),
                        response = strings.string(R.string.chat_preview_reply),
                        nameStyle = state.chatNameStyle, density = density, timestamps = state.showTimestamps,
                        mentionArgb = mention,
                    )
                }
                LocalizedText("Размер шрифта", style = MaterialTheme.typography.labelLarge)
                ChoiceButtons(listOf(85, 100, 115, 130, font, state.fontScalePercent).distinct().sorted(), font, { "$it%" }) {
                    style = style.copy(font = it.takeUnless { size -> size == state.fontScalePercent })
                }
                LocalizedText("Плотность сообщений", style = MaterialTheme.typography.labelLarge)
                ChoiceButtons(MessageDensity.entries, density, {
                    when (it) {
                        MessageDensity.COMPACT -> "Плотно"
                        MessageDensity.NORMAL -> "Обычно"
                        MessageDensity.RELAXED -> "Свободно"
                    }
                }) { style = style.copy(density = it.takeUnless { value -> value == state.messageDensity }) }
                LocalizedText("Размер emotes", style = MaterialTheme.typography.labelLarge)
                ChoiceButtons(listOf(90, 100, 125, 150, emotes, state.emoteScalePercent).distinct().sorted(), emotes, { "$it%" }) {
                    style = style.copy(emotes = it.takeUnless { size -> size == state.emoteScalePercent })
                }
                LocalizedText("Цвет упоминаний", style = MaterialTheme.typography.labelLarge)
                ChatColorPicker(mention, strings.stringArray(R.array.mention_color_names)) {
                    style = style.copy(mention = it.takeUnless { color -> color == state.mentionColorArgb })
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { style = ChannelAppearance() }, enabled = style != ChannelAppearance()) {
                    LocalizedText("Сбросить")
                }
                Spacer(Modifier.weight(1f))
                Button(onClick = {
                    store.save(style)
                    onDismiss()
                }, enabled = style != initial) {
                    LocalizedText("Сохранить")
                }
            }
        }
    }
}
