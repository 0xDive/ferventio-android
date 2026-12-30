package io.ferventio.app.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import io.ferventio.app.data.FERVENTIO_REPEAT_COLLAPSE_KEY
import io.ferventio.app.data.FERVENTIO_SETTINGS_FILE_NAME

internal const val VIEWER_PUBLIC_ARCHIVE = "viewer_public_archive"
internal const val CHAT_LINK_PREVIEWS = "chat_link_previews"
internal const val CHAT_REPLY_SWIPE = "chat_reply_swipe"

@Stable
internal class ChatToggleState internal constructor(
    private val preferences: SharedPreferences,
    private val key: String,
) {
    private var mutableEnabled by mutableStateOf(
        preferences.getBoolean(key, true),
    )

    val enabled: Boolean
        get() = mutableEnabled

    fun setEnabled(value: Boolean) {
        if (value == mutableEnabled && preferences.getBoolean(key, true) == value) return
        preferences.edit().putBoolean(key, value).apply()
        mutableEnabled = value
    }

    internal fun refresh() {
        mutableEnabled = preferences.getBoolean(key, true)
    }
}

@Composable
internal fun rememberChatToggleState(key: String = FERVENTIO_REPEAT_COLLAPSE_KEY): ChatToggleState {
    val appContext = LocalContext.current.applicationContext
    val preferences = remember(appContext) {
        appContext.getSharedPreferences(FERVENTIO_SETTINGS_FILE_NAME, Context.MODE_PRIVATE)
    }
    val state = remember(preferences, key) { ChatToggleState(preferences, key) }
    DisposableEffect(preferences, state) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, changed ->
            if (changed == key || changed == null) state.refresh()
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        state.refresh()
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}
