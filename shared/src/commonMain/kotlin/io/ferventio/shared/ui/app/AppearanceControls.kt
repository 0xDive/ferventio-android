package io.ferventio.shared.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.ferventio.app.domain.ChatNameStyle
import io.ferventio.app.domain.MentionColors
import io.ferventio.app.domain.MessageDensity
import io.ferventio.shared.ui.chat.chatMentionColor
import io.ferventio.shared.ui.chat.chatRowPadding

// Keep equal cells even when a large font or a long translation needs another row.
internal fun segmentColumns(count: Int, available: Int, minimum: Int): Int =
    (count downTo 1).firstOrNull { count % it == 0 && available / it >= minimum } ?: 1

@Composable
fun <T> SettingsSegments(options: List<Pair<T, String>>, selected: T, onSelected: (T) -> Unit) {
    if (options.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    Layout(
        modifier = Modifier.fillMaxWidth().selectableGroup()
            .background(colors.background, MaterialTheme.shapes.medium).padding(3.dp),
        content = {
            options.forEach { (value, label) ->
                val active = selected == value
                Box(
                    modifier = Modifier.clip(shape)
                        .background(if (active) colors.primary else Color.Transparent)
                        .selectable(active, role = Role.RadioButton) { if (!active) onSelected(value) }
                        .heightIn(min = 44.dp)
                        .padding(horizontal = 5.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        color = if (active) colors.onPrimary else colors.onSurfaceVariant,
                    )
                }
            }
        },
    ) { children, constraints ->
        val width = constraints.maxWidth
        val minimum = children.maxOf { it.minIntrinsicWidth(Constraints.Infinity) }.coerceAtLeast(48.dp.roundToPx())
        val columns = segmentColumns(children.size, width, minimum)
        val rows = children.size / columns
        val height = children.maxOf { it.maxIntrinsicHeight(width / columns) }
        val cells = children.mapIndexed { index, child ->
            val col = index % columns
            val cellWidth = width * (col + 1) / columns - width * col / columns
            child.measure(Constraints.fixed(cellWidth, height))
        }
        layout(width, height * rows) {
            cells.forEachIndexed { index, cell ->
                cell.placeRelative(width * (index % columns) / columns, index / columns * height)
            }
        }
    }
}

@Composable
fun ChatColorPicker(selected: Long, labels: List<String>, onSelected: (Long) -> Unit) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxWidth().selectableGroup()) {
        val columns = if (maxWidth >= 264.dp) 6 else 3
        Column {
            MentionColors.presets.chunked(columns).forEachIndexed { row, values ->
                Row(Modifier.fillMaxWidth()) {
                    values.forEachIndexed { index, argb ->
                        val active = selected == argb
                        val color = Color(argb.toInt())
                        Box(
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                .semantics { contentDescription = labels[row * columns + index] }
                                .selectable(active, role = Role.RadioButton) { onSelected(argb) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp)
                                    .then(if (active) Modifier.border(2.dp, colors.onSurface, CircleShape) else Modifier)
                                    .padding(4.dp).background(color, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (active) Icon(
                                    Icons.Default.Check, contentDescription = null, modifier = Modifier.size(20.dp),
                                    tint = if (color.luminance() > 0.18f) Color.Black else Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatStylePreview(
    title: String, greeting: String, response: String, nameStyle: ChatNameStyle,
    density: MessageDensity, timestamps: Boolean, mentionArgb: Long,
) {
    val colors = MaterialTheme.colorScheme
    val mention = remember(mentionArgb, colors.background) { chatMentionColor(mentionArgb, colors.background) }
    val padding = chatRowPadding(density)
    Column(
        Modifier.fillMaxWidth().background(colors.background, MaterialTheme.shapes.medium)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        fun author(display: String, login: String) = when (nameStyle) {
            ChatNameStyle.DISPLAY_NAME -> display
            ChatNameStyle.LOGIN -> login
            ChatNameStyle.DISPLAY_AND_LOGIN -> "$display ($login)"
        }
        repeat(2) { row ->
            Text(
                text = buildAnnotatedString {
                    if (timestamps) withStyle(SpanStyle(color = colors.onSurfaceVariant)) {
                        append(if (row == 0) "12:04  " else "12:05  ")
                    }
                    withStyle(SpanStyle(color = if (row == 0) colors.primary else colors.tertiary, fontWeight = FontWeight.Bold)) {
                        append(if (row == 0) author("Mira", "mira_tv") else author("Alex", "alex_live"))
                    }
                    append(": ")
                    if (row == 1) withStyle(SpanStyle(color = mention, fontWeight = FontWeight.SemiBold)) {
                        append("@mira_tv ")
                    }
                    append(if (row == 0) greeting else response)
                },
                modifier = Modifier.padding(vertical = padding),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onBackground,
            )
        }
    }
}
