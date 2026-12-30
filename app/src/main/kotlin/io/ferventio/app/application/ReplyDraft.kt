package io.ferventio.app.application

import io.ferventio.app.domain.ChatMessage
import io.ferventio.app.domain.FerventioUiState

// Keep the target alongside its channel draft even after the row leaves the live window.
internal fun FerventioUiState.withReplyTarget(channelId: String, target: ChatMessage?): FerventioUiState {
    if (target == null) {
        if (channelId !in replyComposerTargets) return this
        return copy(replyComposerTargets = replyComposerTargets - channelId)
    }
    if (target.channelId != channelId || channels.none { it.id == channelId }) return this
    return copy(replyComposerTargets = replyComposerTargets + (channelId to target))
}
