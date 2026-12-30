package io.ferventio.app.twitch

import io.ferventio.app.domain.ChatChannel
import io.ferventio.app.domain.ChatEvent
import io.ferventio.app.domain.ChatMessage
import io.ferventio.app.network.ChatResourceHttp
import io.ferventio.app.network.ResourceStatus
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.*
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request

internal enum class LogSource { MODERATOR, ARCHIVE }
internal enum class LogKind { CHAT, DELETED, ACTION, AUTOMOD, TIMEOUT, BAN, REMOVAL }
internal data class ViewerLogRow(
    val id: String,
    val time: Long,
    val text: String,
    val kind: LogKind = LogKind.CHAT,
    val detail: String = "",
    val message: ChatMessage? = null,
)
internal data class ViewerLogPage(val rows: List<ViewerLogRow>, val next: String?, val host: String)
internal class LogAccessDenied : IOException()
internal typealias LoadViewerLogs = suspend (LogSource, String?) -> ViewerLogPage

private val numericId = Regex("[0-9]{1,20}")
private val login = Regex("[a-z0-9_]{1,25}")
private const val PAGE_SIZE = 100
private val hosts = listOf("logs.twitchmetrics.xyz", "logs.spanix.team", "logs.zonian.dev")
private fun JsonObject.str(name: String) = (get(name) as? JsonPrimitive)?.contentOrNull
private fun JsonObject.obj(name: String) = get(name) as? JsonObject
private fun timestamp(value: String?): Long? = value?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() }
private fun List<ViewerLogRow>.ordered() = distinctBy { it.id }.sortedByDescending { it.time }

private const val MOD_QUERY = $$"""
query ViewerLogs($channel: ID!, $viewer: ID!, $after: Cursor) {
  channel(id: $channel) { moderationSettings { canAccessViewerCardModLogs } }
  viewerCardModLogs(channelID: $channel, targetID: $viewer) {
    messages(first: 100, after: $after) {
      ... on ViewerCardModLogsMessagesConnection {
        edges { cursor node { __typename
          ... on ViewerCardModLogsChatMessage { id sentAt isDeleted sender { id } content { text } }
          ... on ViewerCardModLogsCaughtMessage { id sentAt category status sender { id } resolver { login } content { text } }
          ... on ViewerCardModLogsModActionsMessage { timestamp content { fallbackString } }
        } }
        pageInfo { hasNextPage }
      }
      ... on ViewerCardModLogsMessagesError { code }
    }
  }
}
"""

internal suspend fun moderatorLogs(
    channelId: String, viewerId: String, cursor: String?, clientId: String, token: String,
): ViewerLogPage = withContext(Dispatchers.IO) {
    require(numericId.matches(channelId) && numericId.matches(viewerId))
    val variables = buildJsonObject {
        put("channel", channelId)
        put("viewer", viewerId)
        put("after", cursor)
    }
    suspend fun query(document: String): JsonObject {
        val request = gqlRequest(document, variables, clientId).header("Authorization", "OAuth $token").build()
        return try {
            Json.parseToJsonElement(ChatResourceHttp.text(request)).jsonObject
        } catch (e: ResourceStatus) {
            when (e.status) {
                401 -> throw TwitchApiException(401, "Viewer logs")
                403 -> throw LogAccessDenied()
                else -> throw e
            }
        }
    }
    val result = query(MOD_QUERY)
    val noDeletionField = (result["errors"] as? JsonArray)?.any {
        (it as? JsonObject)?.str("message")?.contains("isDeleted") == true
    } == true
    val root = if (noDeletionField) query(MOD_QUERY.replace(" isDeleted", "")) else result
    parseModeratorLogs(root, viewerId)
}

internal fun parseModeratorLogs(root: JsonObject, viewerId: String): ViewerLogPage {
    val data = root.obj("data") ?: throw LogAccessDenied()
    if (data.obj("channel")?.obj("moderationSettings")?.str("canAccessViewerCardModLogs") != "true") {
        throw LogAccessDenied()
    }
    val messages = data.obj("viewerCardModLogs")?.obj("messages") ?: throw LogAccessDenied()
    val edges = messages["edges"] as? JsonArray ?: throw LogAccessDenied()
    val rows = edges.mapNotNull { edge ->
        val node = (edge as? JsonObject)?.obj("node") ?: return@mapNotNull null
        val time = timestamp(node.str("sentAt") ?: node.str("timestamp")) ?: return@mapNotNull null
        if (node.obj("sender")?.str("id")?.let { it != viewerId } == true) return@mapNotNull null
        val content = node.obj("content")
        val deleted = node.str("isDeleted") == "true"
        val text = (content?.str("text") ?: content?.str("fallbackString"))?.take(4096)
            ?: if (deleted) "" else return@mapNotNull null
        val id = node.str("id") ?: "event:$time:$text"
        when (node.str("__typename")) {
            "ViewerCardModLogsChatMessage" -> ViewerLogRow(id, time, text,
                if (deleted) LogKind.DELETED else LogKind.CHAT)
            "ViewerCardModLogsCaughtMessage" -> ViewerLogRow(id, time, text, LogKind.AUTOMOD,
                listOfNotNull(node.str("status"), node.str("category"), node.obj("resolver")?.str("login")).joinToString(" · "))
            "ViewerCardModLogsModActionsMessage" -> ViewerLogRow(id, time, text, LogKind.ACTION)
            else -> null
        }
    }
    val next = (edges.lastOrNull() as? JsonObject)?.str("cursor")
        ?.takeIf { it.isNotBlank() && messages.obj("pageInfo")?.str("hasNextPage") == "true" }
    return ViewerLogPage(rows.ordered(), next, "Twitch")
}

internal suspend fun archiveLogs(
    channel: ChatChannel, viewerId: String, cursor: String?,
    fetch: suspend (Request) -> String = ChatResourceHttp::text,
): ViewerLogPage = withContext(Dispatchers.IO) {
    val name = channel.login.lowercase()
    require(login.matches(name) && numericId.matches(viewerId))
    val before = cursor?.toLong() ?: (System.currentTimeMillis() + 1)
    val pages = mutableListOf<ViewerLogPage>()
    var empty = false
    for (host in hosts) {
        val url = "https://$host/channel/$name/userid/$viewerId".toHttpUrl().newBuilder()
            .addQueryParameter("from", "2015-01-01T00:00:00Z")
            .addQueryParameter("to", Instant.ofEpochMilli(before - 1).toString())
            .addQueryParameter("limit", PAGE_SIZE.toString())
            .addQueryParameter("reverse", "true").addQueryParameter("json", null).build()
        try {
            val body = fetch(Request.Builder().url(url).build())
            val page = parseArchiveLogs(body, channel, viewerId, before, host)
            if (page.rows.isEmpty()) empty = true else {
                pages += page
                if (before - page.rows.first().time < 600_000L || cursor != null) break
            }
        } catch (e: ResourceStatus) {
            when (e.status) {
                403 -> throw LogAccessDenied()
                404 -> empty = true
            }
        } catch (_: IOException) {
            // Try the next archive without Twitch credentials.
        } catch (_: SerializationException) {
            // An archive may return HTML during maintenance.
        }
    }
    pages.maxByOrNull { it.rows.first().time } ?: if (empty) ViewerLogPage(emptyList(), null, "") else throw IOException()
}

private val sentAt = Regex("""(?:^@|;)tmi-sent-ts=(\d+)(?:;| )""")

internal fun parseArchiveLogs(
    body: String, channel: ChatChannel, viewerId: String, before: Long, host: String,
): ViewerLogPage {
    val messages = (Json.parseToJsonElement(body) as? JsonObject)?.get("messages") as? JsonArray ?: throw IOException()
    val rows = messages.take(PAGE_SIZE).mapNotNull { item ->
        val line = item as? JsonObject ?: return@mapNotNull null
        val raw = line.str("raw")?.trimEnd()?.takeIf { it.length <= 8192 } ?: return@mapNotNull null
        val time = sentAt.find(raw)?.groupValues?.get(1)?.toLongOrNull() ?: timestamp(line.str("timestamp"))
        if (time == null || time <= 0 || time >= before) return@mapNotNull null
        val event = TwitchIrcParser.parse(raw) { channel.id }.filterIsInstance<TwitchIrcEvent.Chat>().firstOrNull()?.event
        when (event) {
            is ChatEvent.Message -> event.message.takeIf {
                it.userId == viewerId && it.channelLogin.equals(channel.login, true) &&
                    (channel.id.startsWith("irc:") || it.channelId == channel.id)
            }?.let { ViewerLogRow(it.id, time, it.text, if (it.isDeleted) LogKind.DELETED else LogKind.CHAT, message = it) }
            is ChatEvent.UserMessagesCleared -> if (event.userId == viewerId && event.channelId == channel.id) {
                ViewerLogRow("clear:$time:$viewerId", time, "",
                    if (event.isPermanent == true) LogKind.BAN else LogKind.TIMEOUT, event.durationSeconds?.toString().orEmpty())
            } else null
            is ChatEvent.MessageDeleted -> if (event.channelId == channel.id) {
                ViewerLogRow("delete:${event.messageId}", time, "", LogKind.REMOVAL, event.messageId)
            } else null
            else -> null
        }
    }.ordered()
    val removed = rows.filter { it.kind == LogKind.REMOVAL }.mapTo(hashSetOf()) { it.detail }
    return ViewerLogPage(
        rows.map { if (it.id in removed) it.copy(kind = LogKind.DELETED) else it },
        rows.lastOrNull()?.time?.toString()?.takeIf { messages.size >= PAGE_SIZE }, host,
    )
}
