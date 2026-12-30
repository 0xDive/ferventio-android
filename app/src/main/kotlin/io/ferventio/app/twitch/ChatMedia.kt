package io.ferventio.app.twitch

import io.ferventio.app.network.ChatResourceHttp
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.*
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

internal enum class MediaKind { IMAGE, YOUTUBE, CLIP }
internal data class ChatMedia(val url: String, val kind: MediaKind, val id: String)
internal data class MediaPreview(val image: Any, val title: String = "")

private val videoId = Regex("[A-Za-z0-9_-]{11}")
private val clipSlug = Regex("[A-Za-z0-9_-]{3,128}")
private val formats = setOf("jpeg", "jpg", "png", "webp", "gif", "avif")

internal fun chatPreview(url: String): ChatMedia? {
    if (url.length > 2048) return null
    val link = url.toHttpUrlOrNull() ?: return null
    if (link.username.isNotEmpty() || link.password.isNotEmpty() || link.port != (if (link.isHttps) 443 else 80)) return null
    val path = link.pathSegments
    val host = link.host.removePrefix("www.")
    val video = when (host) {
        "youtu.be" -> path.first()
        "youtube.com", "m.youtube.com", "music.youtube.com" -> when (path.first()) {
            "watch" -> link.queryParameter("v")
            "shorts", "embed", "live" -> path.getOrNull(1)
            else -> null
        }
        else -> null
    }
    if (video != null && videoId.matches(video)) return ChatMedia(url, MediaKind.YOUTUBE, video)
    val clip = when (host) {
        "clips.twitch.tv" -> if (path.first() == "embed") link.queryParameter("clip") else path.first()
        "twitch.tv", "m.twitch.tv" -> if (path.getOrNull(1) == "clip") path.getOrNull(2) else null
        else -> null
    }
    if (clip != null && clipSlug.matches(clip)) return ChatMedia(url, MediaKind.CLIP, clip)
    if (!link.isHttps || '.' !in host || host.endsWith(".local") || host.all { it.isDigit() || it == '.' }) return null
    if (path.last().substringAfterLast('.', "").lowercase() !in formats) return null
    return ChatMedia(url, MediaKind.IMAGE, link.host)
}

internal fun gqlRequest(query: String, variables: JsonObject, clientId: String): Request.Builder {
    val body = buildJsonObject {
        put("query", query)
        put("variables", variables)
    }
    return Request.Builder().url("https://gql.twitch.tv/gql").header("Client-ID", clientId)
        .post(body.toString().toRequestBody("application/json".toMediaType()))
}

private val metadata = LinkedHashMap<Pair<MediaKind, String>, MediaPreview>()

internal suspend fun loadMediaPreview(link: ChatMedia): MediaPreview {
    if (link.kind == MediaKind.IMAGE) return MediaPreview(ChatResourceHttp.image(link.url))
    val key = link.kind to link.id
    synchronized(metadata) { metadata[key]?.let { return it } }
    val preview = when (link.kind) {
        MediaKind.YOUTUBE -> {
            val url = "https://www.youtube.com/oembed?format=json&url=https://www.youtube.com/watch?v=${link.id}"
            val title = try {
                val json = ChatResourceHttp.text(Request.Builder().url(url).build())
                Json.parseToJsonElement(json).jsonObject["title"]?.jsonPrimitive?.contentOrNull
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
            MediaPreview("https://i.ytimg.com/vi/${link.id}/mqdefault.jpg", title.orEmpty().take(180))
        }
        MediaKind.CLIP -> {
            val query = "query ClipPreview(\$slug: ID!) { clip(slug: \$slug) { title thumbnailURL(width: 480, height: 272) } }"
            val request = gqlRequest(query, buildJsonObject { put("slug", link.id) }, TWITCH_PUBLIC_WEB_CLIENT_ID)
            val root = Json.parseToJsonElement(ChatResourceHttp.text(request.build())).jsonObject
            val clip = root["data"]?.jsonObject?.get("clip") as? JsonObject ?: throw IOException()
            val thumb = clip["thumbnailURL"]?.jsonPrimitive?.contentOrNull?.toHttpUrlOrNull() ?: throw IOException()
            check(thumb.isHttps && (thumb.host.endsWith(".twitchcdn.net") || thumb.host.endsWith(".twitch.tv") ||
                thumb.host.endsWith(".ttvnw.net") || thumb.host.endsWith(".jtvnw.net")))
            MediaPreview(thumb.toString(), clip["title"]?.jsonPrimitive?.contentOrNull.orEmpty().take(180))
        }
        MediaKind.IMAGE -> error("Image has no metadata")
    }
    synchronized(metadata) {
        if (metadata.size >= 100) metadata.remove(metadata.keys.first())
        metadata[key] = preview
    }
    return preview
}
