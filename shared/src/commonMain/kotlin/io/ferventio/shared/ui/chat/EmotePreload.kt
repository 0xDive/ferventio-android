package io.ferventio.shared.ui.chat

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import io.ferventio.app.domain.ThirdPartyEmoteAsset
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

fun ThirdPartyEmoteAsset.pickerImageUrl(): String = imageUrl2x.ifBlank { imageUrl1x.ifBlank { imageUrl3x } }

/** Warm only the first few rows, cancelling outstanding requests when the channel goes away. */
@Composable
fun PreloadPickerEmotes(firstRows: List<ThirdPartyEmoteAsset>, imageSize: Dp) {
    val context = LocalPlatformContext.current
    val px = with(LocalDensity.current) { imageSize.roundToPx() }
    LaunchedEffect(firstRows, context, px) {
        if (firstRows.isEmpty()) return@LaunchedEffect
        delay(350)
        val loader = SingletonImageLoader.get(context)
        firstRows.take(8).filterNot { it.animated }.map { it.pickerImageUrl() }.filter(String::isNotBlank).distinct()
            .chunked(2).forEach { urls ->
                coroutineScope {
                    urls.forEach { url ->
                        launch {
                            loader.execute(ImageRequest.Builder(context).data(url).size(px).build())
                        }
                    }
                }
            }
    }
}
