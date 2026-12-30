package io.ferventio.app.data

import android.content.Context
import io.ferventio.app.domain.MentionColors
import org.json.JSONObject

internal data class ViewerNote(
    val alias: String = "",
    val note: String = "",
    val color: Long? = null,
) {
    override fun toString() = "ViewerNote(redacted)"

    companion object {
        const val MAX_ALIAS = 32
        const val MAX_NOTE = 500
    }
}

// Separate from exported settings. Only stable Twitch IDs can own a note.
internal class ViewerNotesStore(context: Context, accountId: String?) {
    private val prefs = context.getSharedPreferences("ferventio_viewer_notes", Context.MODE_PRIVATE)
    private val prefix = "${accountId ?: "guest"}:"

    fun load(): Map<String, ViewerNote> = buildMap {
        for ((key, raw) in prefs.all) {
            if (!key.startsWith(prefix) || raw !is String) continue
            val record = runCatching { JSONObject(raw) }.getOrNull() ?: continue
            put(key.removePrefix(prefix), ViewerNote(
                alias = record.optString("alias"),
                note = record.optString("note"),
                color = record.optLong("color").takeIf { it in MentionColors.presets },
            ))
        }
    }

    fun save(userId: String, value: ViewerNote) {
        require(isTwitchUserId(userId))
        val editor = prefs.edit()
        if (value == ViewerNote()) {
            editor.remove(prefix + userId)
        } else {
            val record = JSONObject().put("alias", value.alias).put("note", value.note).put("color", value.color)
            editor.putString(prefix + userId, record.toString())
        }
        editor.apply()
    }
}

internal fun isTwitchUserId(id: String) = id.isNotEmpty() && id.all { it in '0'..'9' }
