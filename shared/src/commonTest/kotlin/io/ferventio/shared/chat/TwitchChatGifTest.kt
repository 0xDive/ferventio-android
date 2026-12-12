package io.ferventio.shared.chat

import io.ferventio.app.domain.ChatEvent
import io.ferventio.app.domain.ChatFragment
import io.ferventio.app.domain.twitch.TwitchIrcEvent
import io.ferventio.app.domain.twitch.TwitchIrcParser
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals

class TwitchChatGifTest {
    private val url = "https://media4.giphy.com/media/abc/giphy.gif?cid=a%2Bb&ep=v1&ct=g"

    @Test
    fun eventSubReadsCurrentAndOlderIdAndPreservesQuery() {
        for (key in listOf("id", "gif_id")) {
            val event = Json.parseToJsonElement(
                """{"message_id":"m","broadcaster_user_id":"b","chatter_user_id":"c",
                    "message":{"text":"[Party]","fragments":[{"type":"gif","text":"[Party]",
                    "gif":{"$key":"abc","url":"$url"}}]}}""",
            ).jsonObject
            val message = TwitchChatMessageEventParser.parseEvent(event, "2026-07-22T10:00:00Z")
            assertEquals(ChatFragment.Gif("[Party]", "abc", url), message.fragments.single())
        }
    }

    @Test
    fun ircMergesEmotesAndMultipleGifsInTextOrder() {
        val parts = parse("gifs=14-16|b|$url,2-6|a|$url;emotes=25:8-12", "😀 [Wow] Kappa [B]!")
        assertEquals(
            listOf(
                ChatFragment.Text("😀 "), ChatFragment.Gif("[Wow]", "a", url),
                ChatFragment.Text(" "), ChatFragment.TwitchEmote("Kappa", "25"),
                ChatFragment.Text(" "), ChatFragment.Gif("[B]", "b", url), ChatFragment.Text("!"),
            ),
            parts,
        )
    }

    @Test
    fun ircAcceptsUtf8ByteRangesAndActionOffset() {
        assertEquals(ChatFragment.Gif("[Да]", "a", url), parse("gifs=5-10|a|$url", "😀 [Да]").last())
        assertEquals(ChatFragment.Gif("[A]", "a", url), parse("gifs=8-10|a|$url", "\u0001ACTION [A]\u0001").single())
    }

    @Test
    fun malformedOrOverlappingTagsNeverRemoveText() {
        val tags = "gifs=bad,0-2||$url,0-2|x|file:///a,0-999|y|$url,4-6|a|$url,5-7|b|$url"
        val parts = parse(tags, "[A] [B]!")
        assertEquals("[A] [B]!", parts.joinToString("") { it.text })
        assertEquals(listOf(ChatFragment.Gif("[B]", "a", url)), parts.filterIsInstance<ChatFragment.Gif>())
    }

    private fun parse(tags: String, text: String): List<ChatFragment> {
        val events = TwitchIrcParser.parse("@room-id=1;$tags :user!user PRIVMSG #test :$text") { null }
        val chat = events.filterIsInstance<TwitchIrcEvent.Chat>().single()
        return (chat.event as ChatEvent.Message).message.fragments
    }
}
