package io.ferventio.shared.chat

import io.ferventio.app.domain.AutoModHeldMessage
import io.ferventio.app.domain.AutoModMessageStatus
import kotlin.time.Clock
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private const val HOLD_LIFETIME_MILLIS = 120_000L

/** Only wake for the oldest pending hold. A decision or a new oldest hold replaces the timer. */
suspend fun Flow<List<AutoModHeldMessage>>.collectAutoModExpiry(
    nowMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    expireThrough: (Long) -> Unit,
) {
    distinctUntilChanged()
        .map { queue ->
            queue.asSequence()
                .filter { it.status == AutoModMessageStatus.HELD }
                .map { it.heldAtMillis }
                .filter { it > 0L }
                .minOrNull()
        }
        .distinctUntilChanged()
        .collectLatest { oldest ->
            if (oldest == null) return@collectLatest
            delay(oldest + HOLD_LIFETIME_MILLIS - nowMillis())
            expireThrough(maxOf(oldest, nowMillis() - HOLD_LIFETIME_MILLIS))
        }
}
