package io.ferventio.shared.ui.chat

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun ChatGif(url: String, description: String, animate: Boolean, modifier: Modifier = Modifier) {
    val label = description.ifBlank { "GIF" }
    Surface(
        modifier = modifier.padding(vertical = 3.dp),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            key(url, animate) {
                PlatformChatMedia(url, label, animate, colorFilter = null) {
                    Text(
                        text = label,
                        modifier = Modifier.padding(6.dp),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
internal expect fun PlatformChatMedia(
    url: String,
    label: String,
    animate: Boolean,
    colorFilter: ColorFilter?,
    fallback: @Composable () -> Unit,
)
