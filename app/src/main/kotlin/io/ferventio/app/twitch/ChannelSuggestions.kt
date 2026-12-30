package io.ferventio.app.twitch

import io.ferventio.app.domain.searchWithLayoutFallback
import io.ferventio.app.domain.ChatChannel
import io.ferventio.app.domain.TwitchStreamInfo
import io.ferventio.app.domain.twitch.twitchChannelLogin
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal const val FOLLOWED_CHANNELS_SCOPE = "user:read:follows"

internal data class ChannelSuggestionPage(
    val channels: List<ChatChannel> = emptyList(),
    val cursor: String? = null,
    val streams: Map<String, TwitchStreamInfo> = emptyMap(),
) {
    fun append(page: ChannelSuggestionPage) = ChannelSuggestionPage(
        channels = (channels + page.channels).distinctBy { it.id },
        cursor = page.cursor?.takeUnless { it == cursor },
        streams = streams + page.streams,
    )

    fun suggestions(open: List<ChatChannel>, query: String): List<ChatChannel> {
        val term = twitchChannelLogin(query) ?: query.trim().removePrefix("#")
        val ids = open.mapTo(hashSetOf()) { it.id }
        val logins = open.mapTo(hashSetOf()) { it.login.lowercase() }
        return searchWithLayoutFallback(term) { searchTerm ->
            channels.filter {
                it.id !in ids && it.login.lowercase() !in logins &&
                    (it.login.contains(searchTerm, ignoreCase = true) || it.displayName.contains(searchTerm, ignoreCase = true) ||
                        streams[it.id]?.gameName?.contains(searchTerm, ignoreCase = true) == true ||
                        streams[it.id]?.title?.contains(searchTerm, ignoreCase = true) == true)
            }.sortedByDescending { it.id in streams }
        }
    }
}

internal fun parseFollowedChannels(body: String): ChannelSuggestionPage {
    val root = Json.parseToJsonElement(body).jsonObject
    val channels = root.getValue("data").jsonArray.mapNotNull { row ->
        val item = row.jsonObject
        val id = item["broadcaster_id"]?.jsonPrimitive?.contentOrNull?.takeIf(String::isNotBlank)
            ?: return@mapNotNull null
        val login = twitchChannelLogin(item["broadcaster_login"]?.jsonPrimitive?.contentOrNull.orEmpty())
            ?: return@mapNotNull null
        val name = item["broadcaster_name"]?.jsonPrimitive?.contentOrNull
        ChatChannel(id, login, name?.takeIf(String::isNotBlank) ?: login)
    }
    val cursor = (root["pagination"] as? JsonObject)?.get("cursor")?.jsonPrimitive?.contentOrNull
    return ChannelSuggestionPage(channels, cursor?.takeIf(String::isNotBlank))
}

internal fun parseFollowedStreams(body: String): ChannelSuggestionPage {
    val root = Json.parseToJsonElement(body).jsonObject
    val channels = root.getValue("data").jsonArray.mapNotNull { row ->
        val item = row.jsonObject
        val id = item["user_id"]?.jsonPrimitive?.contentOrNull?.takeIf(String::isNotBlank)
            ?: return@mapNotNull null
        val login = twitchChannelLogin(item["user_login"]?.jsonPrimitive?.contentOrNull.orEmpty())
            ?: return@mapNotNull null
        ChatChannel(id, login, item["user_name"]?.jsonPrimitive?.contentOrNull?.ifBlank { login } ?: login)
    }
    val cursor = (root["pagination"] as? JsonObject)?.get("cursor")?.jsonPrimitive?.contentOrNull
    return ChannelSuggestionPage(
        channels = channels,
        cursor = cursor?.takeIf(String::isNotBlank),
        streams = parseChannelStreams(body, channels.map { it.id }.toSet()),
    )
}
