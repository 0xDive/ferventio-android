package io.ferventio.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.ferventio.app.R
import io.ferventio.app.domain.AppLanguage
import io.ferventio.app.domain.ChatChannel
import io.ferventio.app.domain.TwitchSession
import io.ferventio.app.domain.TwitchStreamInfo
import io.ferventio.app.domain.twitch.twitchChannelLogin
import io.ferventio.app.twitch.ChannelSuggestionPage
import io.ferventio.app.twitch.FOLLOWED_CHANNELS_SCOPE
import kotlinx.coroutines.CancellationException

@Composable
internal fun FollowingScreen(
    appLanguage: AppLanguage,
    session: TwitchSession?,
    openChannels: List<ChatChannel>,
    showAvatars: Boolean,
    authorizing: Boolean,
    onAuthorize: () -> Unit,
    loadPage: suspend (String?) -> ChannelSuggestionPage,
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val strings = rememberAppResourceStrings(appLanguage)
    val follows = session?.scopes?.contains(FOLLOWED_CHANNELS_SCOPE) == true
    var query by rememberSaveable { mutableStateOf("") }
    val login = twitchChannelLogin(query)
    var page by remember(session?.userId, follows) { mutableStateOf(ChannelSuggestionPage()) }
    var cursor by remember(session?.userId, follows) { mutableStateOf<String?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(session != null) }
    val list = rememberLazyListState()
    LaunchedEffect(session?.userId, follows, cursor, revision) {
        if (session == null) return@LaunchedEffect
        loading = true
        failed = false
        try {
            val next = loadPage(cursor)
            page = if (cursor == null) next else page.append(next)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true
        } finally {
            loading = false
        }
    }
    LaunchedEffect(query) { list.scrollToItem(0) }
    val (live, others) = remember(page, openChannels, session, query) {
        val source = if (session == null) ChannelSuggestionPage(openChannels) else page
        source.suggestions(emptyList(), query).partition { it.id in source.streams }
    }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.safeDrawingPadding().imePadding().wrapContentWidth().widthIn(max = 760.dp).fillMaxHeight(),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp).heightIn(min = 52.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, localizedString("Назад"))
                }
                VerbatimText(
                    if (session == null) localizedString("Добавить канал") else strings.string(R.string.following_title),
                    modifier = Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                )
                if (session != null) {
                    IconButton(enabled = !loading, onClick = { cursor = null; revision++ }) {
                        Icon(Icons.Default.Refresh, strings.string(R.string.following_refresh))
                    }
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(512) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag(ADD_CHANNEL_INPUT_TEST_TAG),
                shape = MaterialTheme.shapes.medium,
                placeholder = {
                    VerbatimText(
                        strings.string(if (session == null) R.string.workspace_channel_login else R.string.following_query),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    Row {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, localizedString("Очистить поиск"))
                            }
                        }
                        if (session == null || login != null) {
                            IconButton(
                                enabled = login != null,
                                modifier = Modifier.testTag(ADD_CHANNEL_CONFIRM_TEST_TAG),
                                onClick = { login?.let(onAdd) },
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, strings.string(R.string.following_open))
                            }
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { login?.let(onAdd) }),
            )
            LazyColumn(
                state = list,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
            ) {
                if (!follows) item {
                    TextButton(onClick = onAuthorize, enabled = !authorizing, modifier = Modifier.padding(horizontal = 8.dp)) {
                        VerbatimText(strings.string(
                            if (session == null) R.string.channel_sign_in_follows else R.string.channel_enable_follows,
                        ))
                    }
                }
                if (live.isNotEmpty()) {
                    item { FollowingHeading(strings.string(R.string.following_live), live.size) }
                    items(live, key = { it.id }, contentType = { "live" }) { channel ->
                        LiveAuthor(channel, page.streams.getValue(channel.id), showAvatars, strings) { onAdd(channel.login) }
                    }
                }
                if (others.isNotEmpty()) {
                    item {
                        val label = when {
                            session == null -> localizedString("Каналы")
                            !follows -> strings.string(R.string.channel_managed)
                            live.isEmpty() -> strings.string(R.string.channel_followed)
                            else -> strings.string(R.string.following_other)
                        }
                        FollowingHeading(label, others.size)
                    }
                    items(others, key = { it.id }, contentType = { "author" }) { channel ->
                        Row(
                            Modifier.fillMaxWidth().clickable(role = Role.Button) { onAdd(channel.login) }
                                .heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (showAvatars) AuthorAvatar(channel, Modifier.size(36.dp))
                            Column(Modifier.weight(1f)) {
                                VerbatimText(channel.displayName, style = MaterialTheme.typography.titleMedium)
                                if (!channel.login.equals(channel.displayName, true)) {
                                    VerbatimText(channel.login, style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                when {
                    loading -> item { LinearProgressIndicator(Modifier.fillMaxWidth().padding(16.dp)) }
                    failed -> item {
                        Column(Modifier.padding(horizontal = 16.dp)) {
                            VerbatimText(strings.string(R.string.channel_suggestions_failed))
                            TextButton(onClick = { revision++ }) { LocalizedText("Повторить") }
                        }
                    }
                    page.cursor != null -> item {
                        Spacer(Modifier.height(1.dp))
                        LaunchedEffect(page.cursor) { cursor = page.cursor }
                    }
                    live.isEmpty() && others.isEmpty() && (query.isNotBlank() || follows) -> item {
                        VerbatimText(
                            strings.string(if (query.isBlank()) R.string.following_empty else R.string.channel_no_matches),
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FollowingHeading(title: String, count: Int) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp).semantics { heading() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        VerbatimText(title, style = MaterialTheme.typography.titleMedium)
        VerbatimText(count.toString(), color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun AuthorAvatar(channel: ChatChannel, modifier: Modifier) {
    UserAvatar(channel.profileImageUrl, channel.displayName, MaterialTheme.colorScheme.primary, modifier.clip(CircleShape))
}

@Composable
private fun LiveAuthor(
    channel: ChatChannel,
    stream: TwitchStreamInfo,
    showAvatars: Boolean,
    strings: AppResourceStrings,
    onClick: () -> Unit,
) {
    BoxWithConstraints(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        val largeText = LocalDensity.current.fontScale > 1.3f || MaterialTheme.typography.bodyMedium.fontSize.value > 18f
        val previewWidth = (maxWidth * if (largeText) 0.35f else 0.41f).coerceAtMost(228.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.width(previewWidth).aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
            ) {
                VerbatimText(channel.displayName.take(1), modifier = Modifier.align(Alignment.Center),
                    style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                AsyncImage(
                    model = stream.thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Row(
                    Modifier.align(Alignment.BottomStart).padding(4.dp)
                        .background(Color.Black.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(7.dp).background(Color(0xFFFF4055), CircleShape))
                    VerbatimText(strings.string(R.string.following_viewers, stream.viewerCount),
                        color = Color.White, style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (showAvatars) AuthorAvatar(channel, Modifier.size(22.dp))
                    VerbatimText(channel.displayName, style = MaterialTheme.typography.titleMedium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (stream.title.isNotBlank()) {
                    VerbatimText(stream.title, style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (stream.gameName.isNotBlank()) {
                    VerbatimText(stream.gameName, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
