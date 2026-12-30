package io.ferventio.app.push

import java.net.SocketTimeoutException
import kotlinx.coroutines.withTimeoutOrNull
import io.ferventio.shared.push.EmbeddedPushReconnectPolicy as SharedEmbeddedPushReconnectPolicy

/** Compatibility adapter while the Android embedded push service remains app-specific. */
object EmbeddedPushReconnectPolicy {
    const val MAX_BACKOFF_MILLIS = SharedEmbeddedPushReconnectPolicy.MAX_BACKOFF_MILLIS

    fun delayMillis(attempt: Int, jitterFraction: Double): Long =
        SharedEmbeddedPushReconnectPolicy.delayMillis(attempt, jitterFraction)
}

// Only our idle timeout is retryable. Cancellation of the service must still stop the loop.
internal suspend fun <T : Any> receivePushFrame(timeoutMillis: Long, receive: suspend () -> T): T =
    withTimeoutOrNull(timeoutMillis) { receive() }
        ?: throw SocketTimeoutException("Сервер уведомлений не отвечает")
