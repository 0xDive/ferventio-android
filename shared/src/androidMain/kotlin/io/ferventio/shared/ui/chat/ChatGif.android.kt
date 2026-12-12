package io.ferventio.shared.ui.chat

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import coil3.compose.AsyncImagePainter
import coil3.compose.LocalPlatformContext
import coil3.compose.rememberAsyncImagePainter
import coil3.decode.BitmapFactoryDecoder
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.request.ImageRequest

@Composable
internal actual fun PlatformChatMedia(
    url: String,
    label: String,
    animate: Boolean,
    colorFilter: ColorFilter?,
    fallback: @Composable () -> Unit,
) {
    val context = LocalPlatformContext.current
    val request = remember(context, url, animate) {
        ImageRequest.Builder(context)
            .data(url)
            .size(480, 360)
            .memoryCacheKey("chat-gif:$animate:$url")
            .decoderFactory(
                when {
                    !animate -> BitmapFactoryDecoder.Factory()
                    Build.VERSION.SDK_INT >= 28 -> AnimatedImageDecoder.Factory()
                    else -> GifDecoder.Factory()
                },
            )
            .build()
    }
    val painter = rememberAsyncImagePainter(request)
    val state by painter.state.collectAsState()
    if (state is AsyncImagePainter.State.Success) {
        Image(painter, contentDescription = label, modifier = Modifier.fillMaxSize(), colorFilter = colorFilter)
    } else {
        fallback()
    }
}
