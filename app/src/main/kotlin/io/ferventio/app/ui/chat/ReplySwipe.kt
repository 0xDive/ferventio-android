package io.ferventio.app.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.ferventio.shared.settings.DEFAULT_MODERATION_HOLD_MS
import kotlin.math.abs

@Composable
internal fun Modifier.replySwipe(
    id: String, label: String, holdMillis: Long = DEFAULT_MODERATION_HOLD_MS, onReply: () -> Unit,
): Modifier {
    val reply by rememberUpdatedState(onReply)
    val haptic = LocalHapticFeedback.current
    val icon = rememberVectorPainter(Icons.AutoMirrored.Filled.Reply)
    val color = MaterialTheme.colorScheme.onSurface
    var distance by remember(id) { mutableFloatStateOf(0f) }
    return semantics {
        customActions = listOf(CustomAccessibilityAction(label) {
            reply()
            true
        })
    }.pointerInput(id, holdMillis) {
        val threshold = 56.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            // Leave edge gestures and swipes starting in the right half to the channel pager.
            if (down.position.x !in 24.dp.toPx()..size.width / 2f) return@awaitEachGesture
            var claimed = false
            try {
                while (true) {
                    val change = awaitPointerEvent().changes.singleOrNull() ?: break
                    if (change.id != down.id || change.isConsumed) break
                    val delta = change.position - down.position
                    if (!claimed) {
                        // A held drag belongs to ModerationSwipeRow.
                        if (!change.pressed || change.uptimeMillis - down.uptimeMillis >= holdMillis) break
                        if (delta.getDistance() < viewConfiguration.touchSlop) continue
                        if (delta.x <= abs(delta.y) * 1.5f) break
                        claimed = true
                    }
                    change.consume()
                    if (distance < threshold && delta.x >= threshold) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    distance = delta.x.coerceIn(0f, 76.dp.toPx())
                    if (!change.pressed) {
                        if (distance >= threshold) reply()
                        break
                    }
                }
            } finally {
                distance = 0f
            }
        }
    }.drawWithContent {
        val offset = distance
        if (offset == 0f) {
            drawContent()
        } else clipRect {
            val side = minOf(20.dp.toPx(), size.height, offset)
            translate((offset - side) / 2, (size.height - side) / 2) {
                with(icon) {
                    draw(Size(side, side), alpha = if (offset >= 56.dp.toPx()) 1f else 0.45f,
                        colorFilter = ColorFilter.tint(color))
                }
            }
            translate(left = offset) { this@drawWithContent.drawContent() }
        }
    }
}
