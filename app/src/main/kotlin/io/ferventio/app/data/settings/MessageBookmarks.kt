package io.ferventio.app.data

import android.content.Context
import android.content.SharedPreferences
import io.ferventio.app.domain.ChatAuthor
import io.ferventio.app.domain.ChatMessage
import io.ferventio.app.domain.ChatMessageType
import io.ferventio.app.domain.OutgoingMessageState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import org.json.JSONObject
import java.time.Instant

internal val ChatMessage.bookmarkId: String
    get() = serverMessageId?.takeIf(String::isNotBlank) ?: id

internal val ChatMessage.canBookmark: Boolean
    get() = !isSystem && !isDeleted && id.isNotBlank() && channelLogin.isNotBlank() && text.isNotBlank() &&
        outgoingState != OutgoingMessageState.SENDING && outgoingState != OutgoingMessageState.FAILED

// An explicit per-account save retains the visible text even after ordinary chat history expires.
// Only an existing live or Room message can be opened in the channel.
internal class MessageBookmarks(private val prefs: SharedPreferences) {
    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences("ferventio_bookmarks", Context.MODE_PRIVATE),
    )

    private fun prefix(owner: String?) = "${owner ?: "guest"}:"
    private fun key(owner: String?, message: ChatMessage) =
        prefix(owner) + message.bookmarkId

    fun observe(owner: String?): Flow<List<ChatMessage>> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, changed ->
            if (changed == null || changed.startsWith(prefix(owner))) trySend(Unit)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(Unit)
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.conflate().map { load(owner) }.flowOn(Dispatchers.IO)

    fun load(owner: String?): List<ChatMessage> = prefs.all.mapNotNull { (key, raw) ->
        if (!key.startsWith(prefix(owner))) return@mapNotNull null
        val row = decode(raw) ?: return@mapNotNull null
        runCatching {
            val time = row.getLong("time")
            ChatMessage(
                id = row.getString("id"), serverMessageId = row.optString("server").ifBlank { null },
                channelId = row.getString("channel"), channelLogin = row.getString("login"),
                author = ChatAuthor(row.getString("author"), row.getString("user"), row.getString("name"), row.optString("color").ifBlank { null }),
                text = row.getString("text"), type = ChatMessageType.valueOf(row.getString("type")),
                timestamp = Instant.ofEpochMilli(time).toString(), timestampMillis = time,
            )
        }.getOrNull()
    }.sortedWith(compareByDescending<ChatMessage> { it.timestampMillis }.thenBy { it.bookmarkId })

    fun save(owner: String?, message: ChatMessage) {
        if (!message.canBookmark) return
        val row = JSONObject().put("id", message.id).put("server", message.serverMessageId.orEmpty())
            .put("channel", message.channelId).put("login", message.channelLogin)
            .put("author", message.userId).put("user", message.userLogin).put("name", message.userDisplayName)
            .put("time", message.timestampMillis).put("type", message.type.name)
            .put("text", message.text).put("color", message.color.orEmpty())
        prefs.edit().putString(key(owner, message), row.toString()).apply()
    }

    fun remove(owner: String?, message: ChatMessage) {
        prefs.edit().remove(key(owner, message)).apply()
    }

    fun clear() {
        // Explicit removals also notify listeners on Android 10 and below.
        val edit = prefs.edit()
        prefs.all.keys.forEach(edit::remove)
        edit.apply()
    }

    // Moderation applies to every saved copy of the message, including guest saves.
    fun purge(channelId: String, login: String?, messageId: String? = null, userId: String? = null) {
        val edit = prefs.edit()
        for ((key, raw) in prefs.all) {
            if (messageId != null && raw is String && messageId !in raw) continue
            val row = decode(raw) ?: continue
            val savedChannel = row.optString("channel")
            val guestRoom = savedChannel.startsWith("irc:") || channelId.startsWith("irc:")
            if (savedChannel != channelId && !(guestRoom && row.optString("login").equals(login, true))) continue
            if (messageId != null && row.optString("id") != messageId && row.optString("server") != messageId) continue
            if (userId != null && row.optString("author") != userId) continue
            edit.remove(key)
        }
        edit.apply()
    }

    private fun decode(raw: Any?): JSONObject? = (raw as? String)?.let { runCatching { JSONObject(it) }.getOrNull() }
}
