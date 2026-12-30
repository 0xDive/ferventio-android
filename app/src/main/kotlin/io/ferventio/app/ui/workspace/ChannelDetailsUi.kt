package io.ferventio.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import coil3.compose.AsyncImage
import io.ferventio.app.R
import io.ferventio.app.domain.ChatChannel
import io.ferventio.app.domain.NotificationPreferences
import io.ferventio.app.domain.TwitchStreamInfo
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

@Composable
internal fun activeChannelPause(until: Long?): Long? {
    if (until == null) return null
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var active by remember(until) { mutableStateOf(until > System.currentTimeMillis()) }
    LaunchedEffect(lifecycle, until) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val remaining = until - System.currentTimeMillis()
            active = remaining > 0
            if (active) {
                delay(remaining)
                active = false
            }
        }
    }
    return until.takeIf { active }
}

internal fun AppResourceStrings.pauseUntilLabel(until: Long): String {
    val time = Instant.ofEpochMilli(until).atZone(ZoneId.systemDefault())
    return string(R.string.drawer_paused_until, time.format(DateTimeFormatter.ofPattern("dd.MM HH:mm")))
}

@Composable
internal fun ChannelNotificationControls(
    id: String,
    preferences: NotificationPreferences,
    strings: AppResourceStrings,
    onChange: (NotificationPreferences) -> Unit,
) {
    val channel = preferences.channelOverrides[id]
    val until = activeChannelPause(channel?.mutedUntilEpochMillis)
    if (!preferences.enabled) {
        VerbatimText(strings.string(R.string.drawer_notifications_off),
            Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.bodyMedium)
        return
    }
    SettingsSwitchRow(
        title = strings.string(R.string.drawer_notifications),
        description = if (channel?.enabled != false && until != null) strings.pauseUntilLabel(until) else "",
        checked = channel?.enabled != false,
        onCheckedChange = { enabled ->
            onChange(preferences.withChannelEnabled(id, enabled).withChannelMutedUntil(id, null))
        },
    )
    if (channel?.enabled == false) return
    if (until != null) {
        TextButton(onClick = { onChange(preferences.withChannelMutedUntil(id, null)) }, Modifier.fillMaxWidth()) {
            VerbatimText(strings.string(R.string.drawer_mute_resume))
        }
    } else {
        Row(Modifier.fillMaxWidth().padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            VerbatimText(strings.string(R.string.drawer_mute_pause), style = MaterialTheme.typography.bodyMedium)
            listOf(R.string.drawer_mute_hour to 1, R.string.drawer_mute_hours to 8, R.string.drawer_mute_day to 24)
                .forEach { (label, hours) ->
                    TextButton(
                        onClick = { onChange(preferences.withChannelMutedUntil(id, System.currentTimeMillis() + hours * 3_600_000L)) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(0.dp),
                    ) { VerbatimText(strings.string(label)) }
                }
        }
    }
}

internal fun streamDuration(startedAt: String, nowMillis: Long): String? {
    val start = runCatching { Instant.parse(startedAt).toEpochMilli() }.getOrNull() ?: return null
    val seconds = (nowMillis - start).coerceAtLeast(0) / 1000
    return String.format(Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StreamDetailsSheet(
    channel: ChatChannel,
    strings: AppResourceStrings,
    accountId: String?,
    load: suspend () -> TwitchStreamInfo?,
    onSignIn: () -> Unit,
    onDismiss: () -> Unit,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val uriHandler = LocalUriHandler.current
    var refresh by remember { mutableIntStateOf(0) }
    var stream by remember(channel.id, accountId) { mutableStateOf<TwitchStreamInfo?>(null) }
    var loading by remember(channel.id, accountId) { mutableStateOf(true) }
    var failed by remember(channel.id, accountId) { mutableStateOf(false) }
    val fetch by rememberUpdatedState(load)
    LaunchedEffect(channel.id, accountId, refresh, lifecycle) {
        if (accountId == null) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                loading = true
                try {
                    stream = fetch()
                    failed = false
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    failed = true
                } finally {
                    loading = false
                }
                delay(60_000)
            }
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VerbatimText("#${channel.displayName}", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold)
                if (accountId != null) {
                    IconButton(onClick = { refresh++ }, enabled = !loading) {
                        Icon(Icons.Default.Refresh, strings.string(R.string.stream_refresh))
                    }
                }
            }
            val live = stream
            when {
                accountId == null -> {
                    VerbatimText(strings.string(R.string.stream_sign_in_hint))
                    Button(onClick = onSignIn, modifier = Modifier.fillMaxWidth()) {
                        VerbatimText(strings.string(R.string.stream_sign_in))
                    }
                }
                loading && live == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
                failed -> {
                    VerbatimText(strings.string(R.string.stream_failed))
                    TextButton(onClick = { refresh++ }) { VerbatimText(strings.string(R.string.stream_retry)) }
                }
                live == null -> VerbatimText(strings.string(R.string.stream_offline))
                else -> StreamDetails(live, strings)
            }
            OutlinedButton(
                onClick = { runCatching { uriHandler.openUri("https://www.twitch.tv/${channel.login}") } },
                modifier = Modifier.fillMaxWidth(),
            ) { VerbatimText(strings.string(R.string.stream_open)) }
        }
    }
}

@Composable
private fun StreamDetails(stream: TwitchStreamInfo, strings: AppResourceStrings) {
    val uptime by produceState<String?>(null, stream.startedAt) {
        while (true) {
            value = streamDuration(stream.startedAt, System.currentTimeMillis()) ?: break
            delay(1000)
        }
    }
    var unavailable by remember(stream.thumbnailUrl) { mutableStateOf(stream.thumbnailUrl.isNullOrBlank()) }
    Surface(
        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
    ) {
        if (unavailable) {
            Box(contentAlignment = Alignment.Center) { VerbatimText(strings.string(R.string.stream_no_preview)) }
        } else {
            AsyncImage(model = stream.thumbnailUrl, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(), onError = { unavailable = true })
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(color = MaterialTheme.colorScheme.primary, shape = MaterialTheme.shapes.small) {
            VerbatimText(strings.string(R.string.stream_live), Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
        VerbatimText(strings.string(R.string.stream_viewers, stream.viewerCount), Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium)
        uptime?.let { VerbatimText(it, style = MaterialTheme.typography.labelLarge) }
    }
    if (stream.title.isNotBlank()) {
        VerbatimText(stream.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
    VerbatimText(stream.gameName.ifBlank { strings.string(R.string.stream_no_category) },
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}
