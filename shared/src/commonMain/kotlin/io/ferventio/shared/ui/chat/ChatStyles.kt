package io.ferventio.shared.ui.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.ferventio.app.domain.ChatMentionParser
import io.ferventio.app.domain.MessageDensity

fun chatRowPadding(density: MessageDensity) = when (density) {
    MessageDensity.COMPACT -> 2.dp
    MessageDensity.NORMAL -> 5.dp
    MessageDensity.RELAXED -> 8.dp
}

fun chatMentionColor(argb: Long, background: Color): Color {
    val ink = Color(argb.toInt()).copy(alpha = 1f)
    val base = background.luminance()
    val target = if (base > 0.18f) Color.Black else Color.White
    var adjusted = ink
    repeat(10) {
        val l = adjusted.luminance()
        if ((maxOf(l, base) + 0.05f) / (minOf(l, base) + 0.05f) >= 4.5f) return adjusted
        adjusted = lerp(adjusted, target, 0.16f)
    }
    return target
}

/** Apply only to plain spans, after links and inline assets have been separated. */
fun AnnotatedString.Builder.appendChatText(value: String, mentionColor: Color?) {
    val start = length
    append(value)
    if (mentionColor == null || '@' !in value) return
    val style = SpanStyle(color = mentionColor, fontWeight = FontWeight.SemiBold)
    for (mention in ChatMentionParser.findAll(value)) {
        addStyle(style, start + mention.range.first, start + mention.range.last + 1)
    }
}

@Composable
fun QuickModerationButtons(
    banLabel: String,
    deleteLabel: String,
    onBan: (() -> Unit)?,
    onDelete: (() -> Unit)?,
) {
    @Composable
    fun action(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, click: () -> Unit) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = click)
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .size(16.dp),
        )
    }

    if (onBan != null) action(Icons.Default.Block, banLabel, onBan)
    if (onDelete != null) action(Icons.Default.Delete, deleteLabel, onDelete)
}

@Composable
fun ChatReplyPreview(
    author: String,
    body: String?,
    threadLabel: String,
    onParent: () -> Unit,
    onThread: (() -> Unit)?,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    parentLabel: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val tint = if (highlighted) colors.primary else colors.onSurfaceVariant
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).clickable(onClickLabel = threadLabel, onClick = onThread ?: onParent).padding(vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.AutoMirrored.Filled.Reply, null, Modifier.size(15.dp), tint = tint)
            Text(
                text = if (body.isNullOrBlank()) author else "$author: $body",
                modifier = Modifier.padding(start = 5.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = tint,
            )
        }
        if (onThread != null) {
            Icon(
                if (parentLabel != null) Icons.Default.KeyboardArrowUp else Icons.Default.Forum, parentLabel ?: threadLabel,
                Modifier.clickable(onClick = if (parentLabel != null) onParent else onThread).padding(horizontal = 8.dp, vertical = 4.dp).size(18.dp),
                tint = colors.onSurfaceVariant,
            )
        }
    }
}
