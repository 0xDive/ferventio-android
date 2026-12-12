package io.ferventio.shared.ui.chat

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import coil3.BitmapImage
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.asImage
import coil3.compose.LocalPlatformContext
import coil3.decode.DecodeResult
import coil3.decode.Decoder
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import io.ferventio.shared.runtime.AppLifecyclePhase
import io.ferventio.shared.runtime.LocalFerventioRuntimeState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Codec
import org.jetbrains.skia.Data
import org.jetbrains.skia.impl.use
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

// Cache the encoded stream and poster, never a list of uncompressed frames.
private class GifAsset(val bytes: ByteArray, val poster: BitmapImage) : coil3.Image by poster {
    override val size: Long get() = poster.size + bytes.size
}

private val gifDecoder = Decoder.Factory { result, _, _ ->
    Decoder {
        val source = result.source.source()
        require(!source.request(12L * 1024 * 1024 + 1))
        val bytes = source.readByteArray()
        Data.makeFromBytes(bytes).use { data ->
            Codec.makeFromData(data).use { codec ->
                require(codec.width.toLong() * codec.height in 1..2_000_000L)
                val poster = codec.readPixels().setImmutable().asImage()
                DecodeResult(GifAsset(bytes, poster), isSampled = false)
            }
        }
    }
}

private data class MediaKey(val url: String, val play: Boolean)

private class Playback {
    val frame = MutableStateFlow<ImageBitmap?>(null)
    val scope = MainScope()
    var viewers = 0

    fun start(key: MediaKey, request: ImageRequest, loader: ImageLoader) {
        scope.launch {
            val result = loader.execute(request) as? SuccessResult ?: return@launch
            val asset = result.image as? GifAsset ?: return@launch
            val poster = asset.poster.bitmap.asComposeImageBitmap()
            frame.value = poster
            if (!key.play) return@launch
            try {
                withContext(Dispatchers.Default) {
                    playGif(asset.bytes) { frame.value = it.asComposeImageBitmap() }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                frame.value = poster
            }
        }
    }
}

// Accessed only by Compose effects on the main thread. All visible copies of an
// asset share a decoder and a clock, even when the first row scrolls offscreen.
private val visibleMedia = mutableMapOf<MediaKey, Playback>()

@Composable
internal actual fun PlatformChatMedia(
    url: String,
    label: String,
    animate: Boolean,
    colorFilter: ColorFilter?,
    fallback: @Composable () -> Unit,
) {
    val context = LocalPlatformContext.current
    val active = LocalFerventioRuntimeState.current.lifecycle.phase == AppLifecyclePhase.ACTIVE
    val play = animate && active && !UIAccessibilityIsReduceMotionEnabled()
    val frame by produceState<ImageBitmap?>(null, url, play) {
        value = null
        val key = MediaKey(url, play)
        val playback = visibleMedia.getOrPut(key) {
            val request = ImageRequest.Builder(context)
                .data(url)
                .memoryCacheKey("chat-media:$url")
                .decoderFactory(gifDecoder)
                .build()
            Playback().apply { start(key, request, SingletonImageLoader.get(context)) }
        }
        playback.viewers++
        try {
            playback.frame.collect { value = it }
        } finally {
            if (--playback.viewers == 0) {
                visibleMedia.remove(key)
                playback.scope.cancel()
            }
        }
    }
    frame?.let {
        Image(it, contentDescription = label, modifier = Modifier.fillMaxSize(), colorFilter = colorFilter)
    } ?: fallback()
}

internal suspend fun playGif(bytes: ByteArray, display: (Bitmap) -> Unit) {
    Data.makeFromBytes(bytes).use { data ->
        Codec.makeFromData(data).use { codec ->
            val count = codec.frameCount
            if (count < 2) return
            var index = 0
            var repeats = codec.repetitionCount
            while (true) {
                delay(codec.getFrameInfo(index).duration.coerceAtLeast(32).toLong())
                if (++index == count) {
                    if (repeats == 0) break
                    if (repeats > 0) repeats--
                    index = 0
                }
                val next = Bitmap()
                check(next.allocPixels(codec.imageInfo))
                codec.readPixels(next, index)
                display(next.setImmutable())
            }
        }
    }
}
