package io.ferventio.shared.settings

const val MODERATION_SWIPES_KEY = "moderation_swipes"
val swipeTimeoutRange = 1..1_209_600
const val DEFAULT_MODERATION_HOLD_MS = 160L
val moderationHoldOptions = listOf(DEFAULT_MODERATION_HOLD_MS, 240L, 320L)

sealed interface SwipeAction {
    data object Delete : SwipeAction
    data object Ban : SwipeAction
    data class Timeout(val seconds: Int) : SwipeAction {
        init { require(seconds in swipeTimeoutRange) }
    }
}

data class ModerationSwipes(
    val enabled: Boolean = false,
    val left: List<SwipeAction> = listOf(SwipeAction.Delete, SwipeAction.Ban),
    val right: List<SwipeAction> = listOf(1, 10, 60, 300, 600).map { SwipeAction.Timeout(it) },
    val holdMillis: Long = DEFAULT_MODERATION_HOLD_MS,
) {
    init { require(holdMillis in moderationHoldOptions) }

    fun encode(): String {
        val actions = listOf(enabled.toString(), encodeSide(left), encodeSide(right)).joinToString("|")
        return if (holdMillis == DEFAULT_MODERATION_HOLD_MS) actions else "$actions|$holdMillis"
    }

    private fun encodeSide(actions: List<SwipeAction>) = actions.joinToString(",") {
        when (it) {
            SwipeAction.Delete -> "delete"
            SwipeAction.Ban -> "ban"
            is SwipeAction.Timeout -> it.seconds.toString()
        }
    }

    companion object {
        fun decode(raw: String?): ModerationSwipes {
            val parts = raw?.split('|') ?: return ModerationSwipes()
            if (parts.size !in 3..4) return ModerationSwipes()
            val hold = if (parts.size == 3) DEFAULT_MODERATION_HOLD_MS else
                parts[3].toLongOrNull()?.takeIf(moderationHoldOptions::contains) ?: return ModerationSwipes()
            return ModerationSwipes(
                enabled = parts[0].toBooleanStrictOrNull() ?: return ModerationSwipes(),
                left = decodeSide(parts[1]) ?: return ModerationSwipes(),
                right = decodeSide(parts[2]) ?: return ModerationSwipes(),
                holdMillis = hold,
            )
        }

        private fun decodeSide(raw: String): List<SwipeAction>? {
            if (raw.isEmpty()) return emptyList()
            val steps = raw.split(',')
            return steps.map {
                when (it) {
                    "delete" -> SwipeAction.Delete
                    "ban" -> SwipeAction.Ban
                    else -> SwipeAction.Timeout(it.toIntOrNull()?.takeIf(swipeTimeoutRange::contains) ?: return null)
                }
            }.takeIf { it.distinct().size == it.size }
        }
    }
}
