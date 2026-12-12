package io.ferventio.shared.chat

import io.ferventio.app.domain.ChatFragment
import io.ferventio.app.domain.ThirdPartyEmoteAsset

internal fun enrichThirdPartyEmotes(
    fragments: List<ChatFragment>,
    catalogByCode: Map<String, ThirdPartyEmoteAsset>,
): List<ChatFragment> {
    if (fragments.isEmpty() || catalogByCode.isEmpty()) return fragments
    var result: MutableList<ChatFragment>? = null
    fragments.forEachIndexed { index, fragment ->
        if (fragment !is ChatFragment.Text) {
            result?.add(fragment)
            return@forEachIndexed
        }
        val text = fragment.text
        var cursor = 0
        var plainStart = 0
        while (cursor < text.length) {
            while (cursor < text.length && text[cursor].isWhitespace()) cursor++
            if (cursor == text.length) break
            val start = cursor
            while (cursor < text.length && !text[cursor].isWhitespace()) cursor++
            val token = text.substring(start, cursor)
            val asset = catalogByCode[token] ?: continue
            if (!asset.textResolvable || asset.code != token) continue
            // Only split spans at actual emotes. Plain messages keep their original fragments.
            val output = result ?: fragments.subList(0, index).toMutableList().also { result = it }
            if (start > plainStart) output.add(ChatFragment.Text(text.substring(plainStart, start)))
            output.add(
                ChatFragment.ThirdPartyEmote(
                    text = token,
                    emoteId = asset.id,
                    provider = asset.provider,
                    animated = asset.animated,
                    imageUrl = asset.preferredImageUrl(),
                    zeroWidth = asset.zeroWidth,
                ),
            )
            plainStart = cursor
        }
        if (plainStart == 0) result?.add(fragment)
        else if (plainStart < text.length) result?.add(ChatFragment.Text(text.substring(plainStart)))
    }
    return result ?: fragments
}

private fun ThirdPartyEmoteAsset.preferredImageUrl(): String? =
    imageUrl2x.takeIf(String::isNotBlank)
        ?: imageUrl3x.takeIf(String::isNotBlank)
        ?: imageUrl1x.takeIf(String::isNotBlank)
