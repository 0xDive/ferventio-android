package io.ferventio.shared.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.ferventio.app.domain.ChatMessage
import io.ferventio.shared.generated.resources.Res
import io.ferventio.shared.generated.resources.automod_approve
import io.ferventio.shared.generated.resources.automod_deny
import io.ferventio.shared.generated.resources.quick_moderation_cancel
import io.ferventio.shared.settings.DEFAULT_MODERATION_HOLD_MS
import io.ferventio.shared.settings.ModerationSwipes
import io.ferventio.shared.settings.SwipeAction
import io.ferventio.shared.ui.app.label
import io.ferventio.shared.ui.moderation.moderationTargets
import kotlin.math.abs
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

internal fun swipeStep(distanceDp: Float, count: Int, travelDp: Float = Float.MAX_VALUE): Int? {
    if (count <= 0 || distanceDp < 48f) return null
    // Reserve room for releasing the last step. Keep short gestures predictable near the edge.
    val spacing = ((travelDp.coerceAtLeast(112f) - 48f) / count).coerceAtMost(32f)
    return ((distanceDp - 48f) / spacing).toInt().coerceAtMost(count - 1)
}

internal fun claimsHorizontalDrag(
    dx: Float, dy: Float, elapsedMillis: Long, autoMod: Boolean, holdMillis: Long = DEFAULT_MODERATION_HOLD_MS,
): Boolean = abs(dx) > abs(dy) * 1.5f && (autoMod || elapsedMillis >= holdMillis)

@Composable
fun ModerationSwipeRow(
    message: ChatMessage,
    ownUserId: String?,
    canModerate: Boolean,
    swipes: ModerationSwipes,
    confirm: Boolean,
    onAction: (SwipeAction) -> Unit,
    content: @Composable () -> Unit,
) {
    if (!canModerate || !swipes.enabled || message.isDeleted || message.isSystem) {
        content()
        return
    }
    val targets = moderationTargets(message, ownUserId, canModerate)
    fun allowed(action: SwipeAction) = when (action) {
        SwipeAction.Delete -> targets.canDelete
        else -> targets.canBan
    }
    // Preserve step positions. Removing an unavailable step must never make a ban easier to trigger.
    fun available(steps: List<SwipeAction>) =
        if (targets.canDelete && targets.canBan) steps else steps.takeWhile(::allowed)
    val left = available(swipes.left)
    val right = available(swipes.right)
    var pending by remember(message.id, message.userId, ownUserId, swipes, targets) { mutableStateOf<SwipeAction?>(null) }
    SwipeRow(
        left = left,
        right = right,
        autoMod = false,
        holdMillis = swipes.holdMillis,
        label = { it.label() },
        onCommit = { if (allowed(it)) { if (confirm) pending = it else onAction(it) } },
        content = content,
    )
    pending?.takeIf(::allowed)?.let { action ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(action.label()) },
            text = { Text("@${message.userLogin.ifBlank { message.userDisplayName }} · #${message.channelLogin}\n${message.text}", maxLines = 4) },
            confirmButton = {
                TextButton(onClick = { pending = null; onAction(action) }) { Text(action.label()) }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text(stringResource(Res.string.quick_moderation_cancel)) }
            },
        )
    }
}

@Composable
fun AutoModSwipeRow(
    enabled: Boolean,
    onDecision: (Boolean) -> Unit,
    content: @Composable () -> Unit,
) {
    if (!enabled) {
        content()
        return
    }
    SwipeRow(
        left = listOf(false),
        right = listOf(true),
        autoMod = true,
        label = { stringResource(if (it) Res.string.automod_approve else Res.string.automod_deny) },
        onCommit = onDecision,
        content = content,
    )
}

// This uses exactly the chat gesture recognizer, with a local result instead of a moderation command.
@Composable
internal fun PracticeSwipeRow(
    swipes: ModerationSwipes,
    onResult: (SwipeAction?) -> Unit,
    content: @Composable () -> Unit,
) {
    SwipeRow(
        left = swipes.left, right = swipes.right, autoMod = false, holdMillis = swipes.holdMillis,
        label = { it.label() }, onCommit = onResult, onDragStart = { onResult(null) }, content = content,
    )
}

@Composable
private fun <T : Any> SwipeRow(
    left: List<T>,
    right: List<T>,
    autoMod: Boolean,
    holdMillis: Long = DEFAULT_MODERATION_HOLD_MS,
    label: @Composable (T) -> String,
    onCommit: (T) -> Unit,
    onDragStart: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    if (left.isEmpty() && right.isEmpty()) {
        content()
        return
    }
    val commit by rememberUpdatedState(onCommit)
    val start by rememberUpdatedState(onDragStart)
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current.density
    var previewWidth by remember { mutableIntStateOf(0) }
    var offset by remember { mutableFloatStateOf(0f) }
    var dragDirection by remember { mutableStateOf(0) }
    var selected by remember { mutableStateOf<T?>(null) }
    Box(
        Modifier.fillMaxWidth().pointerInput(left, right, autoMod, density, holdMillis) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                // Leave edge swipes to the system and the channel pager, including on AutoMod cards.
                val edge = 24.dp.toPx()
                if (down.position.x < edge || down.position.x > size.width - edge) return@awaitEachGesture
                var direction = 0
                try {
                    while (true) {
                        val change = awaitPointerEvent().changes.singleOrNull() ?: break
                        if (change.id != down.id || change.isConsumed) break
                        val delta = change.position - down.position
                        if (direction == 0) {
                            if (!change.pressed) break
                            if (delta.getDistance() < viewConfiguration.touchSlop) continue
                            val elapsed = change.uptimeMillis - down.uptimeMillis
                            if (!claimsHorizontalDrag(delta.x, delta.y, elapsed, autoMod, holdMillis)) break
                            direction = if (delta.x > 0) 1 else -1
                            if ((if (direction > 0) right else left).isEmpty()) break
                            start?.invoke()
                            dragDirection = direction
                        }
                        change.consume()
                        val actions = if (direction > 0) right else left
                        val distance = (delta.x * direction).coerceAtLeast(0f)
                        val travel = if (direction > 0) size.width - down.position.x else down.position.x
                        val step = swipeStep(distance / density, actions.size, travel / density)
                        val next = step?.let(actions::get)
                        // Never escalate to a different step on the release event alone.
                        if (!change.pressed) {
                            if (next != null && next == selected) commit(next)
                            break
                        }
                        if (next != selected && next != null) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        selected = next
                        offset = direction * distance.coerceAtMost(200.dp.toPx())
                    }
                } finally {
                    selected = null
                    offset = 0f
                    dragDirection = 0
                }
            }
        }.then(if (dragDirection == 0) Modifier else Modifier.clipToBounds()),
    ) {
        val translation = if (dragDirection == 0) Modifier else Modifier.offset {
            val space = if (selected == null) 0 else previewWidth + 8.dp.roundToPx()
            IntOffset(dragDirection * maxOf(abs(offset).roundToInt(), space), 0)
        }
        Box(translation) { content() }
        selected?.let { action ->
            val options = if (dragDirection > 0) right else left
            val step = if (options.size > 1) "${options.indexOf(action) + 1}/${options.size} · " else ""
            Text(
                text = step + label(action),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(if (dragDirection > 0) Alignment.CenterStart else Alignment.CenterEnd)
                    .onSizeChanged { previewWidth = it.width }
                    .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}
