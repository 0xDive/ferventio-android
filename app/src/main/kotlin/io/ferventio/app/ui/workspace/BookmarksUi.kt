package io.ferventio.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.ferventio.app.R
import io.ferventio.app.data.MessageBookmarks
import io.ferventio.app.data.bookmarkId
import io.ferventio.app.domain.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal val LocalBookmarks = compositionLocalOf<BookmarkLibrary?> { null }

internal class BookmarkLibrary(
    private val store: MessageBookmarks,
    private val owner: String?,
    val messages: List<ChatMessage>,
    private val strings: AppResourceStrings,
    private val snackbar: SnackbarHostState,
    private val scope: CoroutineScope,
) {
    private fun savedMessage(message: ChatMessage) = messages.firstOrNull {
        it.bookmarkId == message.bookmarkId || it.id == message.id
    }

    fun contains(message: ChatMessage) = savedMessage(message) != null
    fun actionLabel(saved: Boolean) = strings.string(if (saved) R.string.bookmark_remove else R.string.bookmark_save)

    fun toggle(message: ChatMessage) {
        val saved = savedMessage(message)
        if (saved != null) store.remove(owner, saved) else store.save(owner, message)
        scope.launch {
            val current = snackbar.currentSnackbarData
            if (current?.visuals?.message in listOf(strings.string(R.string.bookmark_saved), strings.string(R.string.bookmark_removed))) {
                current?.dismiss()
            }
            snackbar.showSnackbar(strings.string(if (saved != null) R.string.bookmark_removed else R.string.bookmark_saved))
        }
    }
}

@Composable
internal fun rememberBookmarks(
    store: MessageBookmarks,
    owner: String?,
    snackbar: SnackbarHostState,
    language: AppLanguage,
): BookmarkLibrary? = key(store, owner) {
    val scope = rememberCoroutineScope()
    val strings = rememberAppResourceStrings(language)
    val rows by remember { store.observe(owner) }.collectAsStateWithLifecycle(initialValue = null)
    remember(rows, strings, snackbar) { rows?.let { BookmarkLibrary(store, owner, it, strings, snackbar, scope) } }
}

internal fun filterBookmarks(
    messages: List<ChatMessage>, channel: String?, query: String, alias: (String) -> String? = { null },
): List<ChatMessage> {
    val scoped = if (channel == null) messages else messages.filter { it.channelLogin == channel }
    val term = query.trim()
    if (term.isEmpty()) return scoped
    return searchWithLayoutFallback(term) { text ->
        scoped.filter {
            it.text.contains(text, true) || ("@" + it.userLogin).contains(text, true) ||
                it.userDisplayName.contains(text, true) || alias(it.userId)?.contains(text, true) == true ||
                ("#" + it.channelLogin).contains(text, true)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BookmarkScreen(
    state: FerventioUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onOpen: suspend (ChatMessage) -> Boolean,
) = key(state.session?.userId) {
    val library = LocalBookmarks.current
    val strings = rememberAppResourceStrings(state.appLanguage)
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val notes = LocalViewerNotes.current
    LaunchedEffect(snackbarHostState) {
        val current = snackbarHostState.currentSnackbarData
        if (current?.visuals?.message == strings.string(R.string.bookmark_saved)) current.dismiss()
    }
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    var opening by remember { mutableStateOf(false) }
    val rows = remember(library, state.ignoreRules) {
        val rules = MessageRuleEvaluator.compile(emptyList(), state.ignoreRules, null)
        library?.messages.orEmpty().filterNot { rules.evaluate(it).isIgnored }
    }
    val channels = remember(rows) { rows.map { it.channelLogin }.distinct() }
    val active = selected?.takeIf { it in channels }
    val matches = remember(rows, active, query, notes) {
        filterBookmarks(rows, active, query) { notes?.get(it)?.alias }
    }
    val list = rememberLazyListState()
    LaunchedEffect(query, active) {
        list.scrollToItem(0)
        expanded = null
    }
    val format = remember(strings) {
        DateTimeFormatter.ofPattern("d MMMM yyyy", strings.configuration.locales[0]).withZone(ZoneId.systemDefault())
    }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState, Modifier.navigationBarsPadding().imePadding()) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                modifier = Modifier.statusBarsPadding(),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, strings.string(R.string.bookmark_back_to_chats))
                    }
                },
                title = { VerbatimText(strings.string(R.string.bookmark_title), fontWeight = FontWeight.Bold) },
                actions = {
                    if (rows.isNotEmpty()) VerbatimText(matches.size.toString(), Modifier.padding(end = 16.dp),
                        style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp).navigationBarsPadding().imePadding()) {
            if (library == null) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                return@Column
            }
            if (rows.isEmpty()) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.BookmarkBorder, null, Modifier.size(36.dp))
                    VerbatimText(strings.string(R.string.bookmark_empty), style = MaterialTheme.typography.titleMedium)
                    VerbatimText(strings.string(R.string.bookmark_hint), style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                return@Column
            }
            OutlinedTextField(
                value = query, onValueChange = { query = it.take(160) }, singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("bookmark-query"), shape = MaterialTheme.shapes.large,
                placeholder = { VerbatimText(strings.string(R.string.bookmark_search)) },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                        Icon(Icons.Default.Close, localizedString("Очистить поиск"))
                    }
                },
            )
            if (channels.size > 1) LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(selected = active == null, onClick = { selected = null },
                        label = { VerbatimText(strings.string(R.string.drawer_show_all)) })
                }
                items(channels, key = { it }) { login ->
                    FilterChip(modifier = Modifier.testTag("bookmark-channel-$login"), selected = active == login, onClick = { selected = if (active == login) null else login },
                        label = { VerbatimText("#$login") })
                }
            }
            if (matches.isEmpty()) EmptySection("Ничего не найдено")
            LazyColumn(state = list, modifier = Modifier.fillMaxWidth().testTag("bookmarks"),
                verticalArrangement = Arrangement.spacedBy(5.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                itemsIndexed(matches, key = { _, m -> m.bookmarkId }) { index, message ->
                    val date = format.format(Instant.ofEpochMilli(message.timestampMillis))
                    val previous = matches.getOrNull(index - 1)
                    Column {
                        if (previous == null || format.format(Instant.ofEpochMilli(previous.timestampMillis)) != date) {
                            VerbatimText(date, Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        BookmarkRow(message, strings, expanded == message.bookmarkId, opening,
                            onToggle = {
                                keyboard?.hide()
                                focus.clearFocus(force = true)
                                expanded = if (expanded == message.bookmarkId) null else message.bookmarkId
                            },
                            onRemove = { library.toggle(message) },
                            onJump = {
                                if (!opening) scope.launch {
                                    opening = true
                                    val found = try {
                                        onOpen(message)
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (_: Exception) {
                                        false
                                    } finally {
                                        opening = false
                                    }
                                    if (!found) {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar(strings.string(R.string.bookmark_unavailable))
                                    }
                                }
                            })
                    }
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun BookmarkRow(
    message: ChatMessage,
    strings: AppResourceStrings,
    expanded: Boolean,
    opening: Boolean,
    onToggle: () -> Unit,
    onRemove: () -> Unit,
    onJump: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val note = LocalViewerNotes.current?.get(message.userId)
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                VerbatimText(note?.alias?.takeIf(String::isNotBlank) ?: message.userDisplayName.ifBlank { message.userLogin },
                    Modifier.widthIn(max = 130.dp), style = MaterialTheme.typography.bodyMedium,
                    color = twitchUserColor(message.color, message.userId), fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                VerbatimText("#${message.channelLogin}", Modifier.weight(1f), maxLines = 1,
                    overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                VerbatimText(formatChatTimestamp(message.timestampMillis), style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Icon(if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, null, Modifier.size(16.dp))
            }
            VerbatimText(message.text, style = MaterialTheme.typography.bodyMedium,
                maxLines = if (expanded) Int.MAX_VALUE else 3, overflow = TextOverflow.Ellipsis)
            if (expanded) Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onJump, enabled = !opening) {
                    VerbatimText(strings.string(R.string.bookmark_jump))
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(16.dp))
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { clipboard.setText(AnnotatedString(message.text)) }) {
                    Icon(Icons.Default.ContentCopy, strings.string(R.string.logs_copy), Modifier.size(20.dp))
                }
                IconButton(onClick = onRemove) {
                    Icon(Icons.Default.BookmarkRemove, strings.string(R.string.bookmark_remove), Modifier.size(22.dp))
                }
            }
        }
    }
}
