package io.ferventio.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import io.ferventio.app.R
import io.ferventio.app.twitch.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

internal val LocalMediaPreviewLoader = staticCompositionLocalOf<suspend (ChatMedia) -> MediaPreview> { ::loadMediaPreview }

@Composable
internal fun ChatPreviewCard(link: ChatMedia, strings: AppResourceStrings) = key(link) {
    val image = link.kind == MediaKind.IMAGE
    val uriHandler = LocalUriHandler.current
    val load = LocalMediaPreviewLoader.current
    var attempt by remember { mutableIntStateOf(if (image) 0 else 1) }
    var preview by remember { mutableStateOf<MediaPreview?>(null) }
    var failed by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    val open = { runCatching { uriHandler.openUri(link.url) }; Unit }
    LaunchedEffect(attempt) {
        if (attempt == 0) return@LaunchedEffect
        failed = false
        preview = null
        // Avoid requesting video metadata while rapidly scrolling through older messages.
        if (!image) delay(350)
        try {
            preview = load(link)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true
        }
    }
    val caption = when (link.kind) {
        MediaKind.IMAGE -> link.id
        MediaKind.YOUTUBE -> "YouTube"
        MediaKind.CLIP -> strings.string(R.string.chat_clip)
    }
    val title = when {
        failed -> strings.string(R.string.chat_preview_retry)
        attempt == 0 -> strings.string(R.string.chat_show_image)
        preview == null -> strings.string(R.string.chat_preview_loading)
        image -> strings.string(R.string.chat_expand_image)
        else -> preview?.title?.ifBlank { link.id }.orEmpty()
    }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        onClick = {
            when {
                failed || attempt == 0 -> attempt++
                image -> expanded = preview != null
                else -> open()
            }
        },
    ) {
        Row(Modifier.heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
            val model = preview?.image
            if (model != null && !failed) {
                AsyncImage(
                    model = model, contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(104.dp, 62.dp).clip(MaterialTheme.shapes.small),
                    onError = { failed = true },
                )
            } else {
                Box(Modifier.width(48.dp), contentAlignment = Alignment.Center) {
                    Icon(if (failed) Icons.Default.Refresh else if (image) Icons.Default.Image else Icons.Default.PlayCircle, null)
                }
            }
            Column(Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 4.dp)) {
                VerbatimText(caption, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                VerbatimText(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = open) {
                Icon(Icons.Default.OpenInNew, strings.string(R.string.chat_open_link), Modifier.size(18.dp))
            }
        }
    }
    if (expanded) {
        Dialog(onDismissRequest = { expanded = false }) {
            Column {
                AsyncImage(preview?.image, caption, Modifier.fillMaxWidth().weight(1f, fill = false),
                    contentScale = ContentScale.Fit)
                Button(onClick = { expanded = false }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    VerbatimText(strings.string(R.string.chat_preview_close))
                }
            }
        }
    }
}
