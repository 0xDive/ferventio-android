package io.ferventio.app

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.rememberDrawerState
import io.ferventio.app.ui.ChannelDrawerContent
import io.ferventio.app.ui.LocalMediaPreviewLoader
import io.ferventio.app.ui.UserCardSheet
import io.ferventio.app.ui.VIEWER_PUBLIC_ARCHIVE
import io.ferventio.app.domain.UserCardData
import io.ferventio.app.domain.UserCardUiState
import io.ferventio.app.domain.TwitchUser
import androidx.compose.ui.test.performTextReplacement
import io.ferventio.app.ui.CHAT_LINK_PREVIEWS
import io.ferventio.app.ui.CHAT_REPLY_SWIPE
import io.ferventio.shared.settings.MODERATION_SWIPES_KEY
import io.ferventio.shared.settings.ModerationSwipes
import io.ferventio.shared.settings.SwipeAction
import io.ferventio.app.twitch.*
import io.ferventio.app.ui.StreamDetailsSheet
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsOff
import io.ferventio.app.ui.rememberAppResourceStrings
import io.ferventio.app.domain.ThirdPartyEmoteAsset
import io.ferventio.app.domain.usageKey
import io.ferventio.app.ui.ChannelChatContent
import io.ferventio.app.ui.ChannelAppearance
import io.ferventio.app.ui.ChannelAppearanceStore
import io.ferventio.app.domain.MessageDensity
import io.ferventio.app.ui.LocalViewerNotes
import io.ferventio.app.ui.ViewerNotes
import android.graphics.Bitmap
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import io.ferventio.app.domain.AppLanguage
import io.ferventio.app.domain.AppThemeMode
import io.ferventio.app.data.ViewerNote
import io.ferventio.app.data.ViewerNotesStore
import io.ferventio.app.domain.ChatAuthor
import io.ferventio.app.domain.ChatMessage
import io.ferventio.app.domain.ReplyContext
import io.ferventio.app.domain.ChannelAttention
import io.ferventio.app.domain.NotificationPreferences
import io.ferventio.app.push.PushNotificationPayload
import io.ferventio.app.domain.ChatChannel
import io.ferventio.app.domain.TwitchSession
import io.ferventio.app.domain.TwitchStreamInfo
import io.ferventio.app.twitch.ChannelSuggestionPage
import io.ferventio.app.twitch.FOLLOWED_CHANNELS_SCOPE
import io.ferventio.app.ui.FollowingScreen
import io.ferventio.app.ui.FerventioTheme
import io.ferventio.app.ui.ProvideAppResourceStrings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.ferventio.app.crash.CrashReporter
import io.ferventio.app.data.SecureTokenStore
import io.ferventio.app.data.SettingsStore
import io.ferventio.app.domain.ChatNameStyle
import io.ferventio.app.domain.MentionColors
import io.ferventio.app.domain.FerventioUiState
import io.ferventio.app.ui.ADD_CHANNEL_CONFIRM_TEST_TAG
import io.ferventio.app.ui.ADD_CHANNEL_INPUT_TEST_TAG
import io.ferventio.app.ui.PRIVACY_POLICY_EFFECTIVE_DATE
import io.ferventio.app.ui.SETTINGS_HOME_LIST_TEST_TAG
import io.ferventio.app.ui.SETTINGS_PAGE_LIST_TEST_TAG
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FerventioComposeUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val application: FerventioApplication
        get() = context.applicationContext as FerventioApplication
    private val controller
        get() = application.container.controller

    @Before
    fun resetBeforeTest() {
        resetToAnonymous(emptyList())
        CrashReporter.clearLocalReports()
        composeRule.waitForIdle()
    }

    @After
    fun resetAfterTest() {
        CrashReporter.clearLocalReports()
        resetToAnonymous(emptyList())
    }

    @Test
    fun quickModerationSettingsPersistAndPracticeDoesNotModerate() {
        openSettings()
        openSettingsPage("Быстрая модерация")
        captureIfRequested("moderation-gestures")
        composeRule.onNodeWithText("Модерация свайпом").assertIsOff().performClick()
        composeRule.onNodeWithText("240 мс").performClick()
        val practice = composeRule.onNodeWithTag("moderation-practice")
        practice.performTouchInput {
            down(center)
            advanceEventTime(260)
            moveTo(center + Offset(120.dp.toPx(), 0f))
            up()
        }
        composeRule.onNodeWithText("Выбрано · Тайм-аут · 1 мин").assertIsDisplayed()
        captureIfRequested("moderation-practice")
        practice.performTouchInput {
            down(center)
            advanceEventTime(260)
            moveTo(center - Offset(100.dp.toPx(), 0f))
            moveTo(center)
            up()
        }
        composeRule.onNodeWithText("Попробуйте свайп здесь").assertIsDisplayed()
        composeRule.onNodeWithText("Влево").performClick()
        captureIfRequested("moderation-steps")
        composeRule.onNodeWithText("+ 1 мин").performClick()
        composeRule.onNodeWithText("Сохранить").performClick()
        val prefs = context.getSharedPreferences(SETTINGS_FILE_NAME, Context.MODE_PRIVATE)
        val saved = ModerationSwipes.decode(prefs.getString(MODERATION_SWIPES_KEY, null))
        assertEquals(240L, saved.holdMillis)
        assertEquals(true, saved.enabled)
        assertEquals(listOf(SwipeAction.Delete, SwipeAction.Ban, SwipeAction.Timeout(60)), saved.left)
        composeRule.onNodeWithContentDescription("Назад").performClick()
        openSettingsPage("Быстрая модерация")
        composeRule.onNodeWithText("Модерация свайпом").assertIsOn()
        composeRule.onNodeWithText("Удалить → Забанить → 1 мин").assertIsDisplayed()
        composeRule.onNodeWithText("Влево").performClick()
        composeRule.onNodeWithText("Сбросить").performClick()
        composeRule.onNodeWithText("Отмена").performClick()
        assertEquals(saved, ModerationSwipes.decode(prefs.getString(MODERATION_SWIPES_KEY, null)))
    }

    @Test
    fun heldChatGesturesRespectConfirmationAndRoles() {
        val prefs = context.getSharedPreferences(SETTINGS_FILE_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(MODERATION_SWIPES_KEY, ModerationSwipes(enabled = true, holdMillis = 240L).encode()).commit()
        val channel = ChatChannel("7", "northernlight", "NorthernLight")
        val chat = listOf(
            "Mira" to "Какой сегодня режим?",
            "Nord" to "Начинаем с разминки",
            "SkyWalk" to "Я готов!",
            "Luna" to "Сколько ещё мест осталось?",
            "PixelGarden" to "Заходите ко мне на стрим!",
            "Mira" to "Вроде ещё два места",
        ).mapIndexed { i, (name, body) ->
            ChatMessage("gesture-$i", channelId = channel.id, channelLogin = channel.login,
                author = ChatAuthor("author-$name", name.lowercase(), name), text = body,
                timestamp = java.time.Instant.ofEpochSecond(1_790_000_000L + i * 57).toString())
        }
        val state = mutableStateOf(FerventioUiState(
            isBootstrapping = false, session = TwitchSession("demo", "12", "alex", emptySet(), 3600),
            appLanguage = AppLanguage.RUSSIAN, channels = listOf(channel), selectedChannelId = channel.id,
            moderatedChannelIds = setOf(channel.id), messagesByChannel = mapOf(channel.id to chat),
        ))
        val actions = mutableListOf<String>()
        composeRule.runOnUiThread {
            val host = ComposeView(composeRule.activity)
            composeRule.activity.addContentView(host, ViewGroup.LayoutParams(-1, -1))
            host.setContent {
                ProvideAppResourceStrings(AppLanguage.RUSSIAN) {
                    FerventioTheme {
                        Surface(Modifier.fillMaxSize().systemBarsPadding()) {
                            ChannelChatContent(
                                onAuthenticate = {}, state = state.value, channelId = channel.id,
                                onSend = { _, _ -> error("must not send") },
                                onDeleteMessage = { actions += "delete-${it.id}" },
                                onQuickBan = { actions += "ban-${it.userLogin}" },
                                onQuickTimeout = { m, seconds -> actions += "timeout-${m.userLogin}-$seconds" },
                                onOpenUser = {}, onScrollPositionChanged = { _, _, _, _, _ -> }, onUserInteraction = {},
                            )
                        }
                    }
                }
            }
        }
        fun drag(distance: Int) {
            composeRule.onNodeWithText("Заходите ко мне", substring = true).performTouchInput {
                down(Offset(width * 0.45f, centerY))
                advanceEventTime(260)
                moveTo(Offset(width * 0.45f + distance.dp.toPx(), centerY))
            }
            if (distance == 120) captureIfRequested("moderation-swipe")
            composeRule.onNodeWithText("Заходите ко мне", substring = true).performTouchInput { up() }
        }
        drag(120)
        captureIfRequested("moderation-confirm")
        composeRule.onNode(hasText("Тайм-аут · 1 мин") and hasClickAction()).performClick()
        assertEquals(listOf("timeout-pixelgarden-60"), actions)
        drag(-60)
        composeRule.onNode(hasText("Удалить") and hasClickAction()).performClick()
        drag(-110)
        composeRule.onNodeWithText("Отмена").performClick()
        assertEquals(listOf("timeout-pixelgarden-60", "delete-gesture-4"), actions)
        drag(-110)
        composeRule.onNode(hasText("Забанить") and hasClickAction()).performClick()
        assertEquals("ban-pixelgarden", actions.last())
        drag(-110)
        composeRule.runOnIdle { state.value = state.value.copy(moderatedChannelIds = emptySet()) }
        composeRule.onNodeWithText("Отмена").assertDoesNotExist()
        drag(-110)
        composeRule.onNodeWithText("Отмена").assertDoesNotExist()
        assertEquals(3, actions.size)
    }

    @Test
    fun bookmarksFromChatFilterByChannelAndJumpToOriginal() {
        val channel = resetToAnonymous(listOf("northernlight")).channels.single()
        val store = controller.bookmarks
        fun line(i: Int, login: String, name: String, body: String, timestamp: String) = ChatMessage(
            id = "test-saved-$i", channelId = if (login == channel.login) channel.id else "irc:$login",
            channelLogin = login, author = ChatAuthor("9999999999$i", name.lowercase(), name),
            text = body, timestamp = timestamp,
        )
        val target = line(1, channel.login, "Mira", "Встречаемся в субботу у моста в 9 утра", "2026-12-27T15:40:00Z")
        val saved = listOf(
            line(2, "pixelgarden", "Luna", "Для ночной съёмки возьми небольшой штатив", "2026-12-25T18:12:00Z"),
            line(3, channel.login, "Alex", "С тропы у озера видно всю долину", "2026-12-26T14:35:00Z"),
            line(4, "pixelgarden", "Nord", "Разбор фотографий будет в пятницу", "2026-12-26T15:02:00Z"),
            line(5, channel.login, "SkyWalk", "Карту маршрута скину после стрима", "2026-12-27T15:15:00Z"),
        )
        fun openBookmarks() {
            composeRule.onNodeWithContentDescription("Меню").performClick()
            composeRule.onNodeWithText("Закладки").performClick()
            composeRule.onNodeWithTag("bookmarks").assertIsDisplayed()
        }
        try {
            for (row in saved) store.save(null, row)
            composeRule.runOnIdle { controller.openSearchResult(target) }
            composeRule.waitUntil(timeoutMillis = 5000) {
                composeRule.onAllNodes(hasText(target.text, substring = true)).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText(target.text, substring = true).performTouchInput { longClick() }
            composeRule.onNodeWithText("Добавить в закладки").assertIsDisplayed()
            captureIfRequested("bookmark-save")
            composeRule.onNodeWithText("Добавить в закладки").performClick()
            composeRule.waitUntil(timeoutMillis = 5000) { store.load(null).any { it.id == target.id } }
            openBookmarks()
            composeRule.onNodeWithText(target.text).performClick()
            composeRule.onNodeWithText("Перейти в чат").assertIsDisplayed()
            captureIfRequested("bookmarks")
            composeRule.onNodeWithText("Перейти в чат").performClick()
            composeRule.onNodeWithTag("bookmarks").assertDoesNotExist()
            composeRule.onNodeWithText(target.text, substring = true).assertIsDisplayed()
            openBookmarks()
            composeRule.onNodeWithTag("bookmark-channel-pixelgarden").performClick()
            composeRule.onNodeWithText(target.text).assertDoesNotExist()
            composeRule.onNodeWithTag("bookmark-query").performTextInput("@luna")
            composeRule.onNodeWithText(saved.first().text).assertIsDisplayed()
            composeRule.onNodeWithText(saved[2].text).assertDoesNotExist()
            composeRule.onNodeWithText(saved.first().text).performClick()
            captureIfRequested("bookmarks-filter")
            composeRule.onNodeWithText("Перейти в чат").performClick()
            composeRule.onNodeWithText("Оригинала уже нет", substring = true).assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Убрать из закладок").performClick()
            composeRule.waitUntil(timeoutMillis = 5000) { store.load(null).none { it.id == saved.first().id } }
        } finally {
            (saved + target).forEach { store.remove(null, it) }
        }
    }

    @Test
    fun viewerNoteIsPrivateAndKeepsRealLogin() {
        val channel = resetToAnonymous(listOf("northernlight")).channels.single()
        val userId = "999999999911"
        val store = ViewerNotesStore(context, null)
        val message = ChatMessage(
            id = "test-note", channelId = channel.id, channelLogin = channel.login,
            author = ChatAuthor(userId, "mira_tv", "Mira"),
            text = "Всем привет!", timestamp = "2026-12-01T10:00:00Z",
        )
        try {
            composeRule.runOnIdle { controller.openUserCard(message) }
            composeRule.onNodeWithText("Заметка и оформление").performClick()
            composeRule.onNodeWithTag("viewer-alias").performTextInput("Мира")
            composeRule.onNodeWithTag("viewer-note").performTextInput("Рисует пейзажи по пятницам")
            composeRule.onNodeWithContentDescription("Зелёный").performClick()
            composeRule.onNodeWithText("Сохранить").performClick()
            composeRule.onNodeWithText("Мира").assertIsDisplayed()
            composeRule.onNodeWithText("@mira_tv").assertIsDisplayed()
            composeRule.onNodeWithText("Рисует пейзажи по пятницам").assertDoesNotExist()
            captureIfRequested("viewer-card")
            assertEquals(ViewerNote("Мира", "Рисует пейзажи по пятницам", MentionColors.GREEN), store.load()[userId])
            assertEquals(null, ViewerNotesStore(context, "12").load()[userId])
            composeRule.onNodeWithText("Изменить заметку и оформление").performClick()
            captureIfRequested("viewer-note")
            composeRule.onNodeWithContentDescription("Сбросить").performClick()
            composeRule.onNodeWithText("Отмена").performClick()
            composeRule.onNodeWithText("Мира").assertIsDisplayed()
            composeRule.onNodeWithText("Изменить заметку и оформление").performClick()
            composeRule.onNodeWithContentDescription("Сбросить").performClick()
            composeRule.onNodeWithText("Сохранить").performClick()
            composeRule.onNodeWithText("Mira").assertIsDisplayed()
            assertEquals(null, store.load()[userId])
        } finally {
            store.save(userId, ViewerNote())
            composeRule.runOnIdle { controller.closeUserCard() }
        }
    }

    @Test
    fun previewsAndSwipeReplyKeepDraftAndRespectSettings() {
        val channel = ChatChannel("7", "northernlight", "NorthernLight")
        val messages = listOf(
            "Кто был в Альпах зимой?",
            "Вот запись похода youtu.be/AbC_def-123",
            "Какие виды!",
            "А вот и момент со стрима",
            "clips.twitch.tv/MountainSunset",
            "Это у озера?",
            "Да, вот мой снимок https://example.com/lake.jpg",
            "Когда следующий поход?",
        ).mapIndexed { i, body ->
            val login = listOf("Mira", "PixelGarden", "Alex", "SkyWalk")[i % 4]
            ChatMessage("preview-$i", channelId = channel.id, channelLogin = channel.login,
                author = ChatAuthor(login, login.lowercase(), login), text = body,
                timestamp = java.time.Instant.ofEpochSecond(1_790_000_000L + i * 57).toString())
        }
        val state = mutableStateOf(FerventioUiState(
            isBootstrapping = false, session = TwitchSession("demo", "12", "alex", emptySet(), 3600),
            appLanguage = AppLanguage.RUSSIAN, channels = listOf(channel), selectedChannelId = channel.id,
            messagesByChannel = mapOf(channel.id to messages), draftsByChannel = mapOf(channel.id to "В субботу"),
        ))
        var loads = 0
        var replies = 0
        composeRule.runOnUiThread {
            val host = ComposeView(composeRule.activity)
            composeRule.activity.addContentView(host, ViewGroup.LayoutParams(-1, -1))
            host.setContent {
                ProvideAppResourceStrings(AppLanguage.RUSSIAN) {
                    FerventioTheme {
                        CompositionLocalProvider(LocalMediaPreviewLoader provides { media ->
                            val (name, title) = when (media.kind) {
                                MediaKind.YOUTUBE -> "mountain" to "Пешком через Альпы за три дня"
                                MediaKind.CLIP -> "forest" to "Поворот на лесную тропу"
                                MediaKind.IMAGE -> {
                                    loads++
                                    "sea" to ""
                                }
                            }
                            val file = context.filesDir.resolve("samples/$name.jpg")
                            MediaPreview(if (file.isFile) file else R.drawable.ic_stat_ferventio, title)
                        }) {
                            Surface(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
                                ChannelChatContent(
                                    onAuthenticate = {}, state = state.value, channelId = channel.id,
                                    onSend = { _, _ -> error("Swipe should not send") },
                                    onReplyTargetChange = {
                                        replies++
                                        state.value = state.value.copy(replyComposerTargets =
                                            if (it == null) emptyMap() else mapOf(channel.id to it))
                                    },
                                    onOpenUser = {}, onScrollPositionChanged = { _, _, _, _, _ -> }, onUserInteraction = {},
                                )
                            }
                        }
                    }
                }
            }
        }
        composeRule.onNodeWithText("Показать изображение").assertIsDisplayed()
        assertEquals(0, loads)
        composeRule.onNodeWithText("Показать изображение").performClick()
        composeRule.onNodeWithText("Увеличить изображение").assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodes(hasText("Пешком через Альпы за три дня")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Поворот на лесную тропу").assertIsDisplayed()
        assertEquals(1, loads)
        captureIfRequested("chat-media")
        val row = composeRule.onNodeWithText("Когда следующий поход?", substring = true)
        row.performTouchInput {
            val start = Offset(width * 0.3f, centerY)
            down(start)
            moveTo(start + Offset(70.dp.toPx(), 0f))
            moveTo(start)
            up()
        }
        composeRule.runOnIdle { assertEquals(0, replies) }
        row.performTouchInput { swipe(Offset(width * 0.3f, centerY), Offset(width * 0.65f, centerY), 190) }
        composeRule.onNodeWithContentDescription("Отменить ответ").assertIsDisplayed()
        composeRule.onNodeWithText("В субботу").assertIsDisplayed()
        composeRule.runOnIdle {
            assertEquals(1, replies)
            assertEquals(messages.last().id, state.value.replyComposerTargets[channel.id]?.id)
        }
        captureIfRequested("chat-swipe")
        composeRule.onNodeWithContentDescription("Отменить ответ").performClick()
        composeRule.runOnIdle {
            context.getSharedPreferences(SETTINGS_FILE_NAME, Context.MODE_PRIVATE).edit()
                .putBoolean(CHAT_LINK_PREVIEWS, false).putBoolean(CHAT_REPLY_SWIPE, false).apply()
        }
        composeRule.onNodeWithText("Увеличить изображение").assertDoesNotExist()
        row.performTouchInput { swipe(Offset(width * 0.3f, centerY), Offset(width * 0.65f, centerY), 190) }
        composeRule.runOnIdle { assertEquals(2, replies) }
    }

    @Test
    fun tappingQuoteOpensFullThreadAndRepliesWithoutLosingDraft() {
        val channel = ChatChannel("7", "northernlight", "NorthernLight")
        fun line(i: Int, name: String, body: String, parent: ChatMessage? = null) =
            ChatMessage("m$i", channelId = channel.id, channelLogin = channel.login,
                author = ChatAuthor(name, name.lowercase(), name), text = body,
                timestamp = java.time.Instant.ofEpochSecond(1_790_000_000L + i * 57).toString(),
                reply = parent?.let { ReplyContext(it.id, it.text, it.userId, it.userLogin, it.userDisplayName) })
        val root = line(1, "Mira", "Кто идёт к озеру в субботу?")
        val first = line(2, "Nord", "Я за! Где встречаемся?", root)
        val nested = line(3, "Alex", "У старого моста в девять", first)
        val last = line(4, "Luna", "Буду там. Возьму термос", nested)
        val other = line(5, "Max", "Какой сегодня режим?")
        val state = FerventioUiState(
            isBootstrapping = false, session = TwitchSession("demo", "12", "alex", emptySet(), 3600),
            appLanguage = AppLanguage.RUSSIAN, channels = listOf(channel), selectedChannelId = channel.id,
            messagesByChannel = mapOf(channel.id to listOf(nested, last, other)), localHistoryEnabled = true,
            draftsByChannel = mapOf(channel.id to "Захвачу чай"),
        )
        var replied: String? = null
        composeRule.runOnUiThread {
            val host = ComposeView(composeRule.activity)
            composeRule.activity.addContentView(host, ViewGroup.LayoutParams(-1, -1))
            host.setContent {
                ProvideAppResourceStrings(AppLanguage.RUSSIAN) {
                    FerventioTheme {
                        Surface(Modifier.fillMaxSize().systemBarsPadding()) {
                            ChannelChatContent(
                                onAuthenticate = {}, state = state, channelId = channel.id,
                                onSend = { _, _ -> error("must not send") },
                                onReplyTargetChange = { replied = it?.id },
                                loadThread = { listOf(root, first, nested) },
                                onOpenUser = {}, onScrollPositionChanged = { _, _, _, _, _ -> }, onUserInteraction = {},
                            )
                        }
                    }
                }
            }
        }
        composeRule.onNodeWithText("Ответ для @Nord", substring = true).performTouchInput { click() }
        composeRule.onNodeWithText("Кто идёт к озеру в субботу?").assertIsDisplayed()
        composeRule.onNodeWithText("4 сообщения · 4 участника").assertIsDisplayed()
        captureIfRequested("chat-reply-thread")
        composeRule.onNodeWithContentDescription("Ответить @mira").performClick()
        composeRule.onNodeWithTag("reply-thread").assertDoesNotExist()
        composeRule.onNodeWithText("Захвачу чай").assertIsDisplayed()
        assertEquals(root.id, replied)
    }

    @Test
    fun guestCanReadLocalMessagesInProfileWithArchiveDisabled() {
        val channel = resetToAnonymous(listOf("northernlight")).channels.single()
        composeRule.runOnIdle {
            controller.openUserCard(ChatMessage(
                id = "history-test", channelId = channel.id, channelLogin = channel.login,
                author = ChatAuthor("999999999911", "mira_tv", "Mira"), text = "Всем привет!",
                timestamp = "2026-12-01T10:00:00Z",
            ))
        }
        composeRule.onNodeWithTag("viewer-card-list").performScrollToNode(hasText("Последние сообщения"))
        composeRule.onNodeWithText("История чата").assertDoesNotExist()
        composeRule.onNodeWithText("Мод-лог Twitch").assertDoesNotExist()
        composeRule.onNodeWithText("Всем привет!", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Всем привет!", substring = true).performTouchInput { click() }
        composeRule.onNodeWithContentDescription("Скопировать сообщение").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Ответить на выбранное сообщение").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("К истории зрителя").performClick()
        composeRule.onNodeWithText("Всем привет!", substring = true).assertIsDisplayed()
    }

    @Test
    fun viewerLogsMergeInProfileAndRespectRolesSearchAndHiddenMessages() {
        val time = java.time.Instant.parse("2026-12-27T15:40:00Z").toEpochMilli()
        val rows = listOf(
            ViewerLogRow("1", time, "Играем ещё одну?"),
            ViewerLogRow("2", time - 60000, "Mira timed out Alex for 60 seconds. Reason: повтор сообщений", LogKind.ACTION),
            ViewerLogRow("3", time - 120000, "Заходите ко мне на стрим!", LogKind.DELETED),
            ViewerLogRow("4", time - 180000, "Какой сегодня режим?"),
            ViewerLogRow("5", time - 240000, "Что за подбор игроков", LogKind.AUTOMOD, "ALLOWED · Mira"),
            ViewerLogRow("6", time - 86400000, "Всем добрый вечер!"),
        ) + listOf("Ого!", "Это финал?", "Хорошая игра", "Какой счёт?", "Спасибо за игру", "Всем привет!").mapIndexed { i, text ->
            ViewerLogRow("old-$i", time - 86500000 - i * 60000L, text)
        }
        val profile = context.filesDir.resolve("samples/mountain.jpg").takeIf { it.isFile }?.toURI()?.toString()
        val card = UserCardData(
            channelId = "7", user = TwitchUser("42", "alex", "Alex", profile), canModerate = true,
            recentMessages = listOf(rows[2], rows[0]).map { row ->
                ChatMessage(row.id, channelId = "7", channelLogin = "northernlight",
                    author = ChatAuthor("42", "alex", "Alex"), text = row.text,
                    timestamp = java.time.Instant.ofEpochMilli(row.time).toString())
            },
        )
        fun neighbor(offset: Int, name: String, text: String) = ChatMessage(
            id = "other-$offset", channelId = "7", channelLogin = "northernlight",
            author = ChatAuthor("user-$name", name.lowercase(), name), text = text,
            timestamp = java.time.Instant.ofEpochMilli(time + offset * 24000L).toString(),
        )
        val conversation = listOf(
            neighbor(-3, "Mira", "Вот это концовка!"),
            neighbor(-2, "Nord", "Чуть-чуть не хватило"),
            neighbor(-1, "Mira", "У нас есть ещё минут двадцать"),
            card.recentMessages.last(),
            neighbor(1, "Nord", "Да, давайте реванш"),
            neighbor(2, "Luna", "Я с вами"),
            neighbor(3, "Mira", "Тогда собираемся в лобби"),
        )
        val olderParent = neighbor(-7201, "Mira", "Как насчёт ещё одной карты?")
        val olderReply = card.recentMessages.last().copy(id = "older-reply", text = "Давайте сыграем!",
            fragments = listOf(io.ferventio.app.domain.ChatFragment.Text("Давайте сыграем!")),
            timestampMillis = time - 2 * 86400000L,
            reply = ReplyContext(olderParent.id, olderParent.text, olderParent.userId, "mira", "Mira"))
        var repliedTo: String? = null
        var archives = 0
        var modRequests = 0
        val roles = mutableStateOf(true)
        val showDeleted = mutableStateOf(true)
        context.getSharedPreferences(SETTINGS_FILE_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(VIEWER_PUBLIC_ARCHIVE, true).commit()
        composeRule.runOnUiThread {
            val host = ComposeView(composeRule.activity)
            composeRule.activity.addContentView(host, ViewGroup.LayoutParams(-1, -1))
            host.setContent {
                ProvideAppResourceStrings(AppLanguage.RUSSIAN) {
                    FerventioTheme {
                        UserCardSheet(
                            cardState = UserCardUiState(data = card.copy(canModerate = roles.value)), accountId = "12",
                            channelLogin = "northernlight", canReadModLog = roles.value, isAuthenticated = true,
                            channelMessages = conversation.takeLast(4), ignoreRules = emptyList(),
                            loadStored = { id -> if (id == "1") conversation.take(4) else emptyList() },
                            loadViewer = { listOf(olderReply, card.recentMessages.last()) },
                            loadThread = { listOf(olderParent, olderReply) },
                            onReplyToMessage = { repliedTo = it.id },
                            loadLogs = { source, cursor ->
                                if (source == LogSource.MODERATOR) {
                                    modRequests++
                                    if (cursor == null) ViewerLogPage(rows, "older", "Twitch")
                                    else ViewerLogPage(listOf(rows.last(), ViewerLogRow("7", time - 90000000, "До завтра!")), null, "Twitch")
                                } else {
                                    archives++
                                    ViewerLogPage(listOf(rows.first(), ViewerLogRow("8", time - 60000, "", LogKind.TIMEOUT, "60"),
                                        rows[2], rows[3], rows.last()), null, "logs.twitchmetrics.xyz")
                                }
                            },
                            showTimestamp = true, showBadges = true, showDeletedMessageContent = showDeleted.value,
                            animateEmotes = false, emoteScalePercent = 100, messageDensity = MessageDensity.NORMAL,
                            chatNameStyle = ChatNameStyle.DISPLAY_NAME, wrapMessageLines = true, mentionColorArgb = MentionColors.GOLD,
                            badgeAssetsByChannel = emptyMap(), frankerFaceZBadgesByUserId = emptyMap(),
                            frankerFaceZChannelBadgesByChannel = emptyMap(), cheermoteAssetsByChannel = emptyMap(),
                            emoteCatalogByChannel = emptyMap(), timeoutPresetsSeconds = listOf(60, 300),
                            showBanAction = true, moderationActionOrder = emptyList(), appLanguage = AppLanguage.RUSSIAN,
                            onDismiss = {}, onReply = {}, onMention = {}, onTimeout = { _, _, _, _ -> },
                            onBan = { _, _, _ -> }, onUnban = { _, _, _ -> }, onWarn = { _, _, _, _ -> }, onBlock = { _, _, _ -> },
                        )
                    }
                }
            }
        }
        composeRule.onNodeWithText("Последние сообщения").assertIsDisplayed()
        composeRule.onNodeWithText("История чата").assertDoesNotExist()
        composeRule.onNodeWithText("Играем ещё одну?", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Удалено").assertIsDisplayed()
        composeRule.onNodeWithText("Заходите ко мне на стрим!").assertIsDisplayed()
        composeRule.onNodeWithText("Мод-лог Twitch").assertDoesNotExist()
        captureIfRequested("profile-history")
        composeRule.onNodeWithContentDescription("Активность по дням").performClick()
        composeRule.onNodeWithText("25 декабря 2026").assertIsDisplayed()
        composeRule.onNodeWithText("10 сообщений · 3 дня").assertIsDisplayed()
        captureIfRequested("profile-activity")
        composeRule.onNodeWithText("25 декабря 2026").performClick()
        composeRule.onNodeWithText("Играем ещё одну?", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Ответ для @Mira", substring = true).performClick()
        composeRule.onNodeWithText("2 сообщения · 2 участника").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Вернуться к сообщению").performClick()
        composeRule.onNodeWithContentDescription("Активность по дням").performClick()
        composeRule.onNodeWithText("27 декабря 2026").performClick()
        composeRule.onNodeWithText("Всем добрый вечер!", substring = true).assertDoesNotExist()
        captureIfRequested("profile-day")
        composeRule.onNodeWithContentDescription("Только события модерации").performClick()
        composeRule.onNodeWithText("Играем ещё одну?", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("повтор сообщений", substring = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Только события модерации").performClick()
        composeRule.onNodeWithContentDescription("Поиск по истории").performClick()
        composeRule.onNodeWithTag("viewer-log-query").performTextInput("вечер")
        composeRule.onNodeWithText("За этот день совпадений нет").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Закрыть поиск по истории").performClick()
        composeRule.onNodeWithContentDescription("Показать все дни").performClick()
        composeRule.onNodeWithText("Играем ещё одну?", substring = true).performTouchInput { longClick() }
        composeRule.onNodeWithText("Вот это концовка!", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Тогда собираемся", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Ответить").assertDoesNotExist()
        captureIfRequested("profile-context")
        composeRule.onNodeWithContentDescription("Открыть ветку ответов").performClick()
        composeRule.onNodeWithText("1 сообщение · 1 участник").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Вернуться к сообщению").performClick()
        composeRule.onNodeWithContentDescription("Скопировать сообщение").performClick()
        composeRule.onNodeWithContentDescription("Сообщение скопировано").assertExists()
        composeRule.onNodeWithContentDescription("Ответить на выбранное сообщение").performClick()
        assertEquals("1", repliedTo)
        composeRule.onNodeWithContentDescription("К истории зрителя").performClick()
        composeRule.onNodeWithContentDescription("Только события модерации").performClick()
        composeRule.onNodeWithText("Играем ещё одну?", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("повтор сообщений", substring = true).assertIsDisplayed()
        captureIfRequested("profile-events")
        composeRule.onNodeWithContentDescription("Только события модерации").performClick()
        composeRule.runOnIdle { showDeleted.value = false }
        composeRule.onNodeWithText("Заходите ко мне на стрим!", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Содержимое скрыто").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Поиск по истории").performClick()
        composeRule.onNodeWithTag("viewer-log-query").performTextInput("стрим")
        composeRule.onNodeWithText("В загруженных записях совпадений нет").assertExists()
        composeRule.onNodeWithTag("viewer-log-query").performTextReplacement("gjdnjh")
        composeRule.onNodeWithText("повтор сообщений", substring = true).assertExists()
        composeRule.onNodeWithTag("viewer-log-query").performTextReplacement("повтор")
        composeRule.onNodeWithText("повтор сообщений", substring = true).assertIsDisplayed()
        captureIfRequested("profile-search")
        composeRule.onNodeWithTag("viewer-log-query").performTextReplacement("играем")
        composeRule.onNodeWithText("Играем ещё одну?").performClick()
        composeRule.onNodeWithText("Да, давайте реванш", substring = true).assertIsDisplayed()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        composeRule.onNodeWithText("играем").assertIsDisplayed()
        composeRule.onNodeWithTag("viewer-log-query").performTextReplacement("режим")
        composeRule.onNodeWithText("Какой сегодня режим?").performClick()
        composeRule.onNodeWithText("Соседних сообщений на устройстве нет").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Ответить на выбранное сообщение").assertDoesNotExist()
        captureIfRequested("profile-context-archive")
        composeRule.onNodeWithContentDescription("К истории зрителя").performClick()
        composeRule.onNodeWithContentDescription("Закрыть поиск по истории").performClick()
        val history = composeRule.onNodeWithTag("viewer-history")
        history.performTouchInput { swipeDown() }
        // A short history can fit entirely in the sheet, leaving no scroll to trigger pagination.
        if (modRequests == 1) {
            history.performScrollToNode(hasText("Показать более ранние") or hasText("До завтра!", substring = true))
            if (modRequests == 1) composeRule.onNodeWithText("Показать более ранние").performClick()
        }
        composeRule.waitUntil(timeoutMillis = 5000) { modRequests == 2 }
        composeRule.onNodeWithTag("viewer-history").performScrollToNode(hasText("До завтра!", substring = true))
        composeRule.onNodeWithText("Всем привет!", substring = true).assertExists()
        composeRule.onNodeWithText("До завтра!", substring = true).performClick()
        composeRule.onNodeWithContentDescription("К истории зрителя").performClick()
        composeRule.onNodeWithText("До завтра!", substring = true).assertIsDisplayed()
        assertEquals(2, modRequests)
        assertEquals(0, archives)
        composeRule.runOnIdle { roles.value = false }
        composeRule.onNodeWithText("Мод-лог Twitch").assertDoesNotExist()
        composeRule.onNodeWithText("повтор сообщений", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Тайм-аут на 60 с").assertIsDisplayed()
        assertEquals(1, archives)
        composeRule.onNodeWithText("logs.twitchmetrics.xyz", substring = true).assertDoesNotExist()
        captureIfRequested("profile-archive")
    }

    @Test
    fun chatAppliesAliasSwitchesDraftAndFavoritesEmote() {
        val channel = ChatChannel("7", "northernlight", "NorthernLight")
        val author = ChatAuthor("42", "mira_tv", "Mira")
        val message = ChatMessage(
            id = "note-demo", channelId = channel.id, channelLogin = channel.login,
            author = author, text = "Сегодня рисуем северное сияние!", timestamp = "2026-12-01T10:00:00Z",
        )
        val notes = ViewerNotes(ViewerNotesStore(context, "12"), mapOf(
            author.id to ViewerNote("Мира", "Личная пометка", MentionColors.GREEN),
        ))
        val url = "android.resource://${context.packageName}/${R.drawable.ic_stat_ferventio}"
        val asset = ThirdPartyEmoteAsset("demo", "WaveHello", "7tv", "png", false, url, url, url)
        val state = mutableStateOf(FerventioUiState(
            isBootstrapping = false,
            session = TwitchSession("demo", "12", "alex", emptySet(), 3600),
            appLanguage = AppLanguage.RUSSIAN,
            channels = listOf(channel), selectedChannelId = channel.id,
            messagesByChannel = mapOf(channel.id to listOf(message)),
            draftsByChannel = mapOf(channel.id to "Ghbdtn"),
            emoteCatalogByChannel = mapOf(channel.id to listOf(asset)),
        ))
        composeRule.runOnUiThread {
            val host = ComposeView(composeRule.activity)
            composeRule.activity.addContentView(host, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            host.setContent {
                ProvideAppResourceStrings(AppLanguage.RUSSIAN) {
                    FerventioTheme {
                        CompositionLocalProvider(LocalViewerNotes provides notes) {
                            Surface(Modifier.fillMaxSize().systemBarsPadding()) {
                                ChannelChatContent(
                                    onAuthenticate = {}, state = state.value, channelId = channel.id,
                                    onSend = { _, _ -> error("Editing should never send") },
                                    onDraftChange = { state.value = state.value.copy(draftsByChannel = mapOf(channel.id to it)) },
                                    onToggleFavoriteEmote = {
                                        assertEquals(asset, it)
                                        val keys = state.value.favoriteEmoteKeys
                                        state.value = state.value.copy(favoriteEmoteKeys =
                                            if (it.usageKey in keys) keys - it.usageKey else keys + it.usageKey)
                                    },
                                    onOpenUser = {}, onScrollPositionChanged = { _, _, _, _, _ -> }, onUserInteraction = {},
                                )
                            }
                        }
                    }
                }
            }
        }
        composeRule.onNodeWithText("Мира", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Личная пометка", substring = true).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Сменить раскладку").performClick()
        composeRule.onNodeWithText("Привет").assertIsDisplayed()
        captureIfRequested("composer-layout")
        composeRule.runOnIdle {
            assertEquals("mira_tv", state.value.messagesByChannel.getValue(channel.id).single().userLogin)
            state.value = state.value.copy(draftsByChannel = mapOf(channel.id to "Wave"))
        }
        composeRule.onNodeWithText("WaveHello").performTouchInput { longClick() }
        composeRule.onNodeWithContentDescription("В избранное").performClick()
        composeRule.onNodeWithContentDescription("Убрать из избранного").performClick()
        composeRule.runOnIdle { assertEquals(emptySet<String>(), state.value.favoriteEmoteKeys) }
    }

    @Test
    fun channelStyleOverridesOnlyChosenChannelAndResets() {
        val state = resetToAnonymous(listOf("northernlight", "pixelgarden"))
        fun openStyle() {
            composeRule.onNodeWithContentDescription("Каналы").performClick()
            composeRule.onNode(hasText("#pixelgarden") and hasAnyAncestor(hasScrollToIndexAction()))
                .performTouchInput { longClick() }
            composeRule.onNodeWithText("Оформление чата").performClick()
        }
        openStyle()
        composeRule.onNodeWithText("115%").performClick()
        composeRule.onNodeWithText("Плотно").performClick()
        composeRule.onNodeWithText("125%").performClick()
        composeRule.onNodeWithContentDescription("Голубой").performClick()
        captureIfRequested("channel-style")
        composeRule.onNodeWithText("Сохранить").performClick()
        composeRule.waitForIdle()
        val store = ChannelAppearanceStore(context, "PixelGarden")
        assertEquals(ChannelAppearance(115, 125, MessageDensity.COMPACT, MentionColors.BLUE), store.load())
        assertEquals(ChannelAppearance(), ChannelAppearanceStore(context, "northernlight").load())
        assertEquals(state.fontScalePercent, controller.state.value.fontScalePercent)
        openStyle()
        composeRule.onNodeWithText("Сбросить").performClick()
        composeRule.onNodeWithText("Сохранить").performClick()
        composeRule.waitForIdle()
        assertEquals(ChannelAppearance(), store.load())
    }

    @Test
    fun emptyStateValidatesFollowingScreenAndAddsNormalizedChannel() {
        composeRule.onNodeWithText("Откройте чат Twitch").assertIsDisplayed()
        composeRule.onNodeWithText("Добавить канал").performClick()
        captureIfRequested("add-channel")

        composeRule.onNodeWithTag(ADD_CHANNEL_INPUT_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(ADD_CHANNEL_CONFIRM_TEST_TAG).performClick()
        composeRule.onNodeWithTag(ADD_CHANNEL_INPUT_TEST_TAG).assertIsDisplayed()

        composeRule.onNodeWithTag(ADD_CHANNEL_INPUT_TEST_TAG)
            .performTextInput(" https://twitch.tv/TwitchDev ")
        composeRule.onNodeWithTag(ADD_CHANNEL_CONFIRM_TEST_TAG).performClick()

        composeRule.waitUntil(timeoutMillis = STATE_TIMEOUT_MILLIS) {
            controller.state.value.channels.singleOrNull()?.login == "twitchdev"
        }
        composeRule.onNodeWithTag(ADD_CHANNEL_INPUT_TEST_TAG).assertDoesNotExist()
        composeRule.onNodeWithText("Откройте чат Twitch").assertDoesNotExist()
        assertEquals("irc:twitchdev", controller.state.value.channels.single().id)
    }

    @Test
    fun appearanceUpdatesPreviewAndPersistsChoicesAtLargeScale() {
        openSettings()
        openSettingsPage("Сообщения и внешний вид")
        val list = composeRule.onNodeWithTag(SETTINGS_PAGE_LIST_TEST_TAG)
        composeRule.onNodeWithText("130%").performClick()
        captureIfRequested("appearance")
        list.performScrollToNode(hasText("Имя и логин"))
        composeRule.onNodeWithText("Имя и логин").performClick()
        list.performScrollToNode(hasContentDescription("Голубой"))
        composeRule.onNodeWithContentDescription("Голубой").performClick()
        list.performScrollToNode(hasText("Mira (mira_tv)", substring = true))
        composeRule.onNodeWithText("Mira (mira_tv)", substring = true).assertIsDisplayed()
        val settings = SettingsStore(context)
        composeRule.waitUntil(timeoutMillis = STATE_TIMEOUT_MILLIS) {
            settings.fontScalePercent == 130 &&
                settings.chatNameStyle == ChatNameStyle.DISPLAY_AND_LOGIN &&
                settings.mentionColorArgb == MentionColors.presets[2]
        }
    }

    @Test
    fun appearancePageExposesPersistentSystemMessagesToggle() {
        openSettings()

        openSettingsPage("Сообщения и внешний вид")
        captureIfRequested("appearance-default")

        composeRule.onNodeWithTag(SETTINGS_PAGE_LIST_TEST_TAG)
            .performScrollToNode(hasText("Системные сообщения в чате"))
        composeRule.onNodeWithText("Системные сообщения в чате").assertIsDisplayed()
        assertEquals(true, controller.state.value.showSystemMessages)

        composeRule.onNode(
            hasText("Системные сообщения в чате") and hasClickAction(),
        ).performClick()
        composeRule.waitUntil(timeoutMillis = STATE_TIMEOUT_MILLIS) {
            !controller.state.value.showSystemMessages
        }
        assertEquals(false, SettingsStore(context).showSystemMessages)
    }

    @Test
    fun settingsLanguageOpensFromRootAndDiagnosticsIsHidden() {
        openSettings()
        captureIfRequested("settings")

        composeRule.onNodeWithText("Диагностика").assertDoesNotExist()
        openSettingsPage("Язык приложения")

        composeRule.onNodeWithText("Поиск языка").assertIsDisplayed()
        composeRule.onNodeWithText("Системный").assertIsDisplayed()
        composeRule.onNodeWithText("Русский").assertIsDisplayed()
        composeRule.onNodeWithText("English").assertIsDisplayed()
        captureIfRequested("language")
        composeRule.onNodeWithText("English").performClick()
        composeRule.onNodeWithText("Search languages").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()
        openSettingsPage("Quick moderation")
        composeRule.onNodeWithText("Swipe to moderate").assertIsDisplayed()
    }

    @Test
    fun quietHoursAndFavoriteAlertsPersistOnDevice() {
        val state = resetToAnonymous(listOf("northernlight", "pixelgarden", "midnightcafe"))
        controller.togglePinnedChannel(state.channels[1].id)
        composeRule.onNodeWithContentDescription("Меню").performClick()
        composeRule.onNodeWithText("Настройки").performClick()
        composeRule.onNodeWithTag(SETTINGS_HOME_LIST_TEST_TAG).assertExists()
        openSettingsPage("Уведомления")
        captureIfRequested("notifications")
        if (InstrumentationRegistry.getArguments().getString("screenshots") == "true") {
            controller.setThemeMode(AppThemeMode.LIGHT)
            captureIfRequested("notifications-light", themeChanged = true)
            controller.setThemeMode(AppThemeMode.AMOLED)
            captureIfRequested("notifications-amoled", themeChanged = true)
            controller.setThemeMode(AppThemeMode.DARK)
        }
        composeRule.onNodeWithText("Тихие часы и избранное").performClick()
        composeRule.onNodeWithText("Тихие часы").performClick()
        composeRule.onNodeWithText("Начало эфира только у избранных").performClick()
        composeRule.onNodeWithText("С 22:00").assertIsDisplayed()
        composeRule.onNodeWithText("До 08:00").assertIsDisplayed()
        val saved = SettingsStore(context).deviceAlerts
        assertEquals(true, saved.quietEnabled)
        assertEquals(true, saved.favoritesOnly)
        val store = SettingsStore(context)
        assertEquals(true, store.notificationEnabled("stream_online", state.channels[1].id))
        assertEquals(false, store.notificationEnabled("stream_online", state.channels[0].id))
        assertEquals(true, store.notificationEnabled("mention", state.channels[0].id))
        captureIfRequested("quiet-hours")
        composeRule.onNodeWithText("Тихие часы").performClick()
        composeRule.onNodeWithText("С 22:00").assertDoesNotExist()
        assertEquals(false, SettingsStore(context).deviceAlerts.quietEnabled)
        composeRule.onNodeWithText("Скрыть дополнительные настройки").performClick()
        composeRule.onNodeWithText("Каналы").performClick()
        composeRule.onNodeWithText("#pixelgarden: индивидуальные настройки").performClick()
        composeRule.onNodeWithText("Скрыть настройки").assertExists()
        composeRule.onNodeWithText("Снять паузу").assertDoesNotExist()
        composeRule.onNodeWithText("1 ч").performScrollTo().performClick()
        composeRule.onNodeWithText("Снять паузу").performScrollTo().assertIsDisplayed()
        captureIfRequested("channel-rules")
    }

    @Test
    fun favoriteDrawerShowsOnlyPinnedChannels() {
        val state = resetToAnonymous(listOf("northernlight", "pixelgarden", "midnightcafe", "rainyday"))
        controller.setShowAvatars(true)
        controller.togglePinnedChannel(state.channels.first().id)
        controller.togglePinnedChannel(state.channels[2].id)
        composeRule.onNodeWithContentDescription("Каналы").performClick()
        captureIfRequested("drawer")
        composeRule.onNodeWithText("Избранное").performClick()
        val inDrawerList = hasAnyAncestor(hasScrollToIndexAction())
        composeRule.onNode(hasText("#northernlight") and inDrawerList).assertIsDisplayed()
        composeRule.onNode(hasText("#pixelgarden") and inDrawerList).assertDoesNotExist()
        captureIfRequested("favorites")
        composeRule.onNodeWithText("Избранное").performClick()
        composeRule.onNode(hasText("#pixelgarden") and inDrawerList).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Поиск каналов").performClick()
        composeRule.onNodeWithText("Поиск").performTextInput("#ьшв")
        composeRule.onNode(hasText("#pixelgarden") and inDrawerList).assertDoesNotExist()
        composeRule.onNode(hasText("#midnightcafe") and inDrawerList).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Очистить поиск").performClick()
        composeRule.onNode(hasText("#pixelgarden") and inDrawerList).assertIsDisplayed()
    }

    @Test
    fun drawerClearsStaleQueryAndKeepsSearchWhenOneChannelRemains() {
        val state = resetToAnonymous(listOf("northernlight", "pixelgarden"))
        composeRule.onNodeWithContentDescription("Каналы").performClick()
        composeRule.onNodeWithContentDescription("Поиск каналов").performClick()
        composeRule.onNodeWithText("Поиск").performTextInput("pixel")
        composeRule.runOnIdle { controller.removeChannel(state.channels.last().id) }
        composeRule.waitUntil(timeoutMillis = STATE_TIMEOUT_MILLIS) { controller.state.value.channels.size == 1 }
        composeRule.onNodeWithContentDescription("Поиск каналов").assertIsDisplayed()
        composeRule.onNode(hasText("#northernlight") and hasAnyAncestor(hasScrollToIndexAction())).assertIsDisplayed()
        composeRule.onNodeWithText("Избранное").performClick()
        composeRule.onNodeWithText("Все каналы").performClick()
        composeRule.onNodeWithContentDescription("Поиск каналов").performClick()
        composeRule.onNodeWithText("Поиск").performTextInput("light")
        composeRule.onNodeWithContentDescription("Назад").performClick()
        composeRule.onNodeWithContentDescription("Поиск каналов").assertIsDisplayed()
    }

    @Test
    fun drawerDragReordersDifferentHeightRowsAndHidesHandlesInFavorites() {
        val state = resetToAnonymous(listOf("northernlight", "pixelgarden", "midnightcafe", "rainyday"))
        controller.renameChannelTab(state.channels[1].id, "Рисование")
        composeRule.onNodeWithContentDescription("Каналы").performClick()
        val handle = composeRule.onNodeWithTag("channel-drag-northernlight", useUnmergedTree = true)
        handle.assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
        handle.performTouchInput { swipe(center, center + Offset(0f, height * 2.25f), 400) }
        composeRule.waitForIdle()
        assertEquals(listOf("pixelgarden", "midnightcafe", "northernlight", "rainyday"),
            controller.state.value.channels.map { it.login })
        controller.togglePinnedChannel(state.channels[0].id)
        composeRule.onNodeWithText("Избранное").performClick()
        handle.assertDoesNotExist()
    }

    @Test
    fun channelMenuControlsMuteAndPinnedOrder() {
        val state = resetToAnonymous(listOf("northernlight", "pixelgarden", "midnightcafe"))
        val id = state.channels[2].id
        controller.togglePinnedChannel(id)
        controller.setNotificationPreferences(state.notificationPreferences.withChannelEvent(id, "reply", false))
        val store = SettingsStore(context)
        fun row(login: String) = composeRule.onNode(hasText("#$login") and hasAnyAncestor(hasScrollToIndexAction()))
        composeRule.onNodeWithContentDescription("Каналы").performClick()
        assertEquals(true, row("midnightcafe").fetchSemanticsNode().boundsInRoot.top <
            row("northernlight").fetchSemanticsNode().boundsInRoot.top)
        row("midnightcafe").performTouchInput { longClick() }
        composeRule.onNodeWithText("Закреплённые сверху").assertIsOn().performClick()
        composeRule.onNodeWithText("Закреплённые сверху").assertIsOff()
        composeRule.onNodeWithText("1 ч").performClick()
        composeRule.onNodeWithText("Снять паузу").assertIsDisplayed()
        assertEquals(false, store.notificationEnabled("mention", id))
        assertEquals(true, store.notificationEnabled("mention", state.channels[1].id))
        captureIfRequested("channel-muted")
        composeRule.onNodeWithText("Снять паузу").performClick()
        assertEquals(true, store.notificationEnabled("mention", id))
        assertEquals(false, store.notificationEnabled("reply", id))
        composeRule.onNodeWithText("Уведомления канала").performClick()
        assertEquals(false, store.notificationEnabled("mention", id))
        composeRule.onNodeWithText("Уведомления канала").performClick()
        assertEquals(false, store.notificationEnabled("reply", id))
        composeRule.onNodeWithText("Закреплённые сверху").performClick()
        captureIfRequested("channel-menu")
        composeRule.onNodeWithText("Закреплённые сверху").performClick()
        composeRule.onNodeWithText("Оформление чата").performClick()
        composeRule.onNodeWithText("115%").performClick()
        composeRule.onNodeWithText("Сохранить").performClick()
        composeRule.onNodeWithContentDescription("Каналы").performClick()
        assertEquals(true, row("midnightcafe").fetchSemanticsNode().boundsInRoot.top >
            row("northernlight").fetchSemanticsNode().boundsInRoot.top)
        assertEquals(state.channels.map { it.login }, controller.state.value.channels.map { it.login })
    }

    @Test
    fun channelTitleOpensSignInForGuest() {
        resetToAnonymous(listOf("northernlight"))
        composeRule.onNodeWithTag("channel-title").performClick()
        composeRule.onNodeWithText("Войти через Twitch").assertIsDisplayed()
        composeRule.onNodeWithText("Открыть в Twitch").assertIsDisplayed()
    }

    @Test
    fun streamPreviewHandlesRetryAndOffline() {
        var calls = 0
        val channel = ChatChannel("310", "northernlight", "NorthernLight")
        val preview = context.filesDir.resolve("samples/mountain.jpg").takeIf { it.isFile }?.toURI()?.toString()
        val live = TwitchStreamInfo("test", java.time.Instant.now().minusSeconds(4940).toString(),
            1532, "Прогулка по Альпам", "Travel & Outdoors", preview)
        composeRule.runOnUiThread {
            val host = ComposeView(composeRule.activity)
            composeRule.activity.addContentView(host, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            host.setContent {
                ProvideAppResourceStrings(AppLanguage.RUSSIAN) {
                    FerventioTheme {
                        StreamDetailsSheet(
                            channel, rememberAppResourceStrings(AppLanguage.RUSSIAN), "42",
                            load = {
                                when (++calls) {
                                    1 -> error("Test connection failure")
                                    2 -> live
                                    else -> null
                                }
                            },
                            onSignIn = {}, onDismiss = {},
                        )
                    }
                }
            }
        }
        composeRule.onNodeWithText("Повторить").performClick()
        composeRule.onNodeWithText(live.title).assertIsDisplayed()
        composeRule.onNodeWithText(live.gameName).assertIsDisplayed()
        composeRule.onNodeWithText("1:22:", substring = true).assertIsDisplayed()
        captureIfRequested("stream-details")
        composeRule.onNodeWithContentDescription("Обновить").performClick()
        composeRule.onNodeWithText("Сейчас не в эфире").assertIsDisplayed()
        composeRule.onNodeWithText(live.title).assertDoesNotExist()
    }

    @Test
    fun firstUnreadSurvivesReadAndJumpsToBoundary() {
        val channel = ChatChannel("7", "northernlight", "NorthernLight")
        val lines = listOf("Какой красивый вид!", "Привет из Минска!", "Где проходит маршрут?",
            "А мы уже почти на вершине", "Очень красиво", "Всем привет!", "Вижу облака над озером")
        val names = listOf("Мира", "Alex", "SkyWalk", "Nika", "PixelGarden")
        val messages = (0..60).map { i ->
            ChatMessage(
                id = "m$i", channelId = channel.id, channelLogin = channel.login,
                author = ChatAuthor("${i % names.size + 1}", "author${i % names.size}", names[i % names.size]),
                text = if (i == 24) "Начинаем спуск к озеру!" else lines[i % lines.size],
                timestamp = java.time.Instant.ofEpochSecond(1_790_000_000L + i * 19).toString(),
            )
        }
        val state = mutableStateOf(FerventioUiState(
            isBootstrapping = false, appLanguage = AppLanguage.RUSSIAN,
            channels = listOf(channel), selectedChannelId = channel.id,
            messagesByChannel = mapOf(channel.id to messages),
            channelAttention = mapOf(channel.id to ChannelAttention(37, 0, "m24")),
        ))
        composeRule.runOnUiThread {
            val host = ComposeView(composeRule.activity)
            composeRule.activity.addContentView(host, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            host.setContent {
                ProvideAppResourceStrings(AppLanguage.RUSSIAN) {
                    FerventioTheme {
                        Surface(Modifier.fillMaxSize().systemBarsPadding()) {
                            ChannelChatContent(
                                onAuthenticate = {}, state = state.value, channelId = channel.id,
                                onSend = { _, _ -> false }, onOpenUser = {},
                                onScrollPositionChanged = { _, _, _, _, _ -> }, onUserInteraction = {},
                                unreadCount = state.value.channelAttention[channel.id]?.unreadCount ?: 0,
                                onMarkRead = { state.value = state.value.copy(channelAttention = emptyMap()) },
                            )
                        }
                    }
                }
            }
        }
        composeRule.onNodeWithText("К новым · 37").assertIsDisplayed()
        composeRule.runOnIdle { assertEquals(true, state.value.channelAttention.isEmpty()) }
        val chat = composeRule.onNodeWithTag(io.ferventio.app.ui.CHAT_LIST_TEST_TAG)
        val chatHeight = chat.fetchSemanticsNode().size.height
        val live = composeRule.onNodeWithText("К актуальному чату")
        live.assertDoesNotExist()
        captureIfRequested("unread-jump")
        composeRule.onNodeWithText("К новым · 37").performClick()
        composeRule.onNodeWithText("Новые сообщения").assertIsDisplayed()
        composeRule.onNodeWithText("Начинаем спуск к озеру!", substring = true).assertIsDisplayed()
        live.assertIsDisplayed().assertTouchHeightIsEqualTo(48.dp)
        assertEquals(chatHeight, chat.fetchSemanticsNode().size.height)
        captureIfRequested("unread-divider")
        live.performClick()
        live.assertDoesNotExist()
        assertEquals(chatHeight, chat.fetchSemanticsNode().size.height)
        composeRule.onNodeWithText("К новым · 37").assertDoesNotExist()
        composeRule.onNodeWithText("Новые сообщения").assertDoesNotExist()
        composeRule.runOnIdle { state.value = state.value.copy(autoScrollEnabled = false) }
        chat.performTouchInput { swipeDown() }
        live.assertIsDisplayed().performClick()
        live.assertDoesNotExist()
        assertEquals(chatHeight, chat.fetchSemanticsNode().size.height)
    }

    private class DrawerFixture(channels: List<ChatChannel>) {
        val avatars = mutableStateOf(true)
        val pinsFirst = mutableStateOf(false)
        val attention = mutableStateOf(emptyMap<String, ChannelAttention>())
        val notifications = mutableStateOf(NotificationPreferences())
        val drafts = mutableStateOf(emptyMap<String, String>())
        var selectedId = ""
        var unreadId = ""
        val order = mutableStateOf(channels)
    }

    private fun openDrawerFixture(): DrawerFixture {
        val names = listOf("NorthernLight", "PixelGarden", "MidnightCafe", "RainyDay", "SkyWalk", "ChessClub")
        val images = listOf("mountain", "forest", "music", "sea", "city", "chess")
        val channels = names.mapIndexed { i, name ->
            val image = context.filesDir.resolve("samples/${images[i]}.jpg").takeIf { it.isFile }?.toURI()?.toString()
            ChatChannel("$i", name.lowercase(), name, image)
        } + (6..19).map { ChatChannel("$it", "studio$it", "Studio$it") }
        val fixture = DrawerFixture(channels)
        composeRule.runOnUiThread {
            val host = ComposeView(composeRule.activity)
            composeRule.activity.addContentView(host, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            host.setContent {
                ProvideAppResourceStrings(AppLanguage.RUSSIAN) {
                    FerventioTheme {
                        ModalNavigationDrawer(
                            drawerState = rememberDrawerState(DrawerValue.Open),
                            drawerContent = {
                                ChannelDrawerContent(
                                    isOpen = true, liveCounts = mapOf("0" to 1532, "2" to 418, "5" to 87),
                                    canShowLive = true, showAvatars = fixture.avatars.value,
                                    strings = rememberAppResourceStrings(AppLanguage.RUSSIAN),
                                    channels = fixture.order.value, selectedChannelId = "0", pinnedChannelIds = listOf("0", "2"), pinnedFirst = fixture.pinsFirst.value,
                                    tabTitles = emptyMap(), attention = fixture.attention.value,
                                    notifications = fixture.notifications.value, drafts = fixture.drafts.value,
                                    onSelectUnread = { fixture.unreadId = it; fixture.selectedId = it },
                                    onDismiss = {}, onAddChannel = {}, onSelectChannel = { fixture.selectedId = it }, onManageChannel = {},
                                    onMoveChannel = { id, target ->
                                        fixture.order.value = fixture.order.value.toMutableList().apply { add(target, removeAt(indexOfFirst { it.id == id })) }
                                    },
                                )
                            },
                        ) { Surface(Modifier.fillMaxSize()) {} }
                    }
                }
            }
        }
        return fixture
    }

    @Test
    fun drawerFiltersAllUnreadAndPreservesSearchAndFavorites() {
        val fixture = openDrawerFixture()
        composeRule.runOnIdle {
            fixture.attention.value = mapOf(
                "1" to ChannelAttention(mentionCount = 1),
                "2" to ChannelAttention(unreadCount = 27, mentionCount = 2),
                "3" to ChannelAttention(unreadCount = 8),
                "5" to ChannelAttention(unreadCount = 1305),
                "removed" to ChannelAttention(unreadCount = 2),
            )
            fixture.drafts.value = mapOf("1" to "Private text", "2" to "  ")
            fixture.notifications.value = NotificationPreferences()
                .withChannelEnabled("3", false)
                .withChannelMutedUntil("5", System.currentTimeMillis() + 3600000L)
                .withChannelMutedUntil("0", System.currentTimeMillis() - 1L)
        }
        composeRule.onNodeWithContentDescription("Есть черновик").assertIsDisplayed()
        composeRule.onNodeWithText("Private text").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Уведомления канала отключены").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Пауза до", substring = true).assertIsDisplayed()
        captureIfRequested("drawer-status")
        composeRule.onNodeWithText("Избранное").performClick()
        composeRule.onNodeWithContentDescription("Каналов с непрочитанными сообщениями: 4").performClick()
        composeRule.onNodeWithText("#NorthernLight").assertDoesNotExist()
        composeRule.onNodeWithText("#PixelGarden").assertIsDisplayed()
        composeRule.onNodeWithText("#RainyDay").assertIsDisplayed()
        composeRule.onNodeWithText("#ChessClub").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Сначала в эфире").performClick()
        assertEquals(true, composeRule.onNodeWithText("#MidnightCafe").fetchSemanticsNode().boundsInRoot.top <
            composeRule.onNodeWithText("#PixelGarden").fetchSemanticsNode().boundsInRoot.top)
        composeRule.onNodeWithContentDescription("Сначала в эфире").performClick()
        composeRule.onNodeWithTag("channel-drag-pixelgarden", useUnmergedTree = true).assertDoesNotExist()
        captureIfRequested("drawer-new")
        composeRule.onNodeWithText("#MidnightCafe").performClick()
        composeRule.runOnIdle { assertEquals("2", fixture.unreadId) }
        composeRule.onNodeWithContentDescription("Упоминания: 3").performClick()
        composeRule.onNodeWithText("#RainyDay").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Каналов с непрочитанными сообщениями: 4").performClick()
        composeRule.onNodeWithText("#RainyDay").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Поиск каналов").performClick()
        composeRule.onNodeWithText("Поиск").performTextInput("rain")
        composeRule.onNodeWithText("#PixelGarden").assertDoesNotExist()
        composeRule.onNodeWithText("#RainyDay").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Назад").performClick()
        composeRule.runOnIdle { fixture.attention.value = emptyMap() }
        composeRule.onNodeWithText("#NorthernLight").assertIsDisplayed()
        composeRule.onNodeWithText("#PixelGarden").assertDoesNotExist()
    }

    @Test
    fun channelMenuMarksOnlyRequestedChannelWithoutOpeningIt() {
        val state = resetToAnonymous(listOf("morninglight", "riverstudio", "cafejazz"))
        val target = state.channels[1]
        val other = state.channels[2]
        val id = System.nanoTime().toString()
        composeRule.runOnIdle {
            for (channel in listOf(target, other)) {
                controller.ingestPushNotification(
                    PushNotificationPayload(
                        type = "mention", messageId = "$id-${channel.id}", channelId = channel.id,
                        channelLogin = channel.login, body = "Привет!",
                    ),
                )
            }
            controller.markChannelRead(target.id)
        }
        val before = controller.state.value
        val targetUnread = before.attentionEntries.count { it.channelLogin == target.login && !it.isRead }
        val otherUnread = before.attentionEntries.count { it.channelLogin == other.login && !it.isRead }
        composeRule.onNodeWithContentDescription("Меню").performClick()
        val inMenu = hasAnyAncestor(isPopup())
        composeRule.onNode(hasText("Настройки") and inMenu).assertIsDisplayed()
        composeRule.onNode(hasText("К непрочитанным", substring = true) and inMenu).assertDoesNotExist()
        captureIfRequested("chat-overflow")
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        composeRule.onNodeWithContentDescription("Каналы").performClick()
        composeRule.onNodeWithContentDescription("Каналов с непрочитанными сообщениями: 2").performClick()
        composeRule.onNodeWithContentDescription("Поиск каналов").performClick()
        composeRule.onNodeWithText("Поиск").performTextInput("river")
        composeRule.onNodeWithText("#riverstudio").performTouchInput { longClick() }
        composeRule.onNodeWithText("Отметить прочитанным").assertIsDisplayed()
        captureIfRequested("drawer-read-action")
        composeRule.onNodeWithText("Отметить прочитанным").performClick()
        composeRule.onNodeWithText("Ничего не найдено").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Очистить поиск").performClick()
        composeRule.onNodeWithText("#cafejazz").assertIsDisplayed()
        composeRule.onNodeWithText("#riverstudio").assertDoesNotExist()
        composeRule.runOnIdle {
            val result = controller.state.value
            // Twitch may resolve temporary IRC ids while the sheet is open.
            fun currentId(channel: ChatChannel) = result.channels.single { it.login == channel.login }.id
            assertEquals(currentId(state.channels.first()), result.selectedChannelId)
            assertEquals(before.mentionUnreadCount - targetUnread, result.mentionUnreadCount)
            assertEquals(null, result.channelAttention[currentId(target)])
            assertEquals(otherUnread, result.channelAttention[currentId(other)]?.mentionCount)
            assertEquals(false, result.attentionEntries.single { it.messageId == "$id-${other.id}" }.isRead)
            assertEquals(true, result.attentionEntries.single { it.messageId == "$id-${target.id}" }.isRead)
            controller.markChannelReadFromMenu(currentId(other))
        }
    }

    @Test
    fun drawerClearsIndicatorsWhenDraftAndPauseEnd() {
        val fixture = openDrawerFixture()
        composeRule.runOnIdle {
            fixture.drafts.value = mapOf("3" to "A draft")
            fixture.notifications.value = NotificationPreferences().withChannelMutedUntil("3", System.currentTimeMillis() + 1500L)
        }
        composeRule.onNodeWithContentDescription("Есть черновик").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Пауза до", substring = true).assertIsDisplayed()
        composeRule.runOnIdle { fixture.drafts.value = emptyMap() }
        composeRule.onNodeWithContentDescription("Есть черновик").assertDoesNotExist()
        composeRule.waitUntil(timeoutMillis = STATE_TIMEOUT_MILLIS) {
            composeRule.onAllNodes(hasContentDescription("Пауза до", substring = true)).fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun drawerMentionsRespectSearchAndRestoreFavoritesAfterReading() {
        val fixture = openDrawerFixture()
        composeRule.runOnIdle {
            fixture.attention.value = mapOf(
                "1" to ChannelAttention(mentionCount = 1),
                "2" to ChannelAttention(unreadCount = 27, mentionCount = 2),
                "3" to ChannelAttention(unreadCount = 8),
                "5" to ChannelAttention(unreadCount = 1305),
                "removed" to ChannelAttention(mentionCount = 10),
            )
        }
        composeRule.onNodeWithContentDescription("Непрочитанных: 1305").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Непрочитанных: 27, из них упоминаний: 2").assertIsDisplayed()
        composeRule.onNodeWithText("К непрочитанным · #PixelGarden").performClick()
        composeRule.runOnIdle { assertEquals("1", fixture.selectedId) }
        captureIfRequested("drawer-unread")
        composeRule.onNodeWithText("Избранное").performClick()
        composeRule.onNodeWithText("К непрочитанным · #MidnightCafe").performClick()
        composeRule.runOnIdle { assertEquals("2", fixture.selectedId) }
        composeRule.onNodeWithContentDescription("Упоминания: 3").performClick()
        composeRule.onNodeWithText("#NorthernLight").assertDoesNotExist()
        composeRule.onNodeWithText("#PixelGarden").assertIsDisplayed()
        composeRule.onNodeWithText("#MidnightCafe").assertIsDisplayed()
        composeRule.onNodeWithText("#RainyDay").assertDoesNotExist()
        captureIfRequested("drawer-mentions")
        composeRule.onNodeWithContentDescription("Поиск каналов").performClick()
        composeRule.onNodeWithText("Поиск").performTextInput("mid")
        composeRule.onNodeWithText("#PixelGarden").assertDoesNotExist()
        composeRule.onNodeWithText("#MidnightCafe").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Назад").performClick()
        composeRule.runOnIdle { fixture.attention.value = emptyMap() }
        composeRule.onNodeWithContentDescription("Упоминания: 3").assertDoesNotExist()
        composeRule.onNodeWithText("#NorthernLight").assertIsDisplayed()
        composeRule.onNodeWithText("#PixelGarden").assertDoesNotExist()
    }

    @Test
    fun longDrawerWithAvatarsSearchAndFavorites() {
        val fixture = openDrawerFixture()
        composeRule.onNodeWithText("#NorthernLight").assertIsDisplayed()
        captureIfRequested("drawer-avatars")
        composeRule.runOnIdle { fixture.pinsFirst.value = true }
        captureIfRequested("drawer-sorted")
        composeRule.runOnIdle { fixture.pinsFirst.value = false }
        composeRule.onNodeWithText("Избранное").performClick()
        composeRule.onNodeWithText("#PixelGarden").assertDoesNotExist()
        captureIfRequested("drawer-pinned")
        composeRule.onNodeWithText("Избранное").performClick()
        composeRule.onNodeWithContentDescription("Поиск каналов").performClick()
        composeRule.onNodeWithText("Поиск").performTextInput("ight")
        composeRule.onNodeWithText("#NorthernLight").assertIsDisplayed()
        composeRule.onNodeWithText("#MidnightCafe").assertIsDisplayed()
        composeRule.onNodeWithText("#PixelGarden").assertDoesNotExist()
        captureIfRequested("drawer-search")
        composeRule.onNodeWithContentDescription("Назад").performClick()
        composeRule.runOnIdle { fixture.avatars.value = false }
        composeRule.onNodeWithText("#PixelGarden").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Аватар NorthernLight").assertDoesNotExist()

        val list = composeRule.onNode(hasScrollToIndexAction() and hasAnyDescendant(hasText("#NorthernLight")))
        val handle = composeRule.onNodeWithTag("channel-drag-northernlight", useUnmergedTree = true)
        val start = handle.fetchSemanticsNode().boundsInRoot.center - list.fetchSemanticsNode().boundsInRoot.topLeft
        composeRule.mainClock.autoAdvance = false
        try {
            list.performTouchInput {
                down(start)
                moveTo(Offset(start.x, height - 4f), delayMillis = 80)
            }
            composeRule.waitUntil(timeoutMillis = 6000) {
                composeRule.mainClock.advanceTimeBy(50)
                fixture.order.value.last().id == "0"
            }
            list.performTouchInput { up() }
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
        composeRule.waitForIdle()
        assertEquals("NorthernLight", fixture.order.value.last().displayName)
    }

    @Test
    fun followedChannelCanBeOpenedByGame() {
        fun sample(name: String) = context.filesDir.resolve("samples/$name.jpg")
            .takeIf { it.isFile }?.toURI()?.toString()
        val page = ChannelSuggestionPage(
            channels = listOf(
                ChatChannel("1", "pixelgarden", "PixelGarden", sample("forest")),
                ChatChannel("2", "midnightcafe", "MidnightCafe", sample("music")),
                ChatChannel("3", "northernlight", "NorthernLight", sample("mountain")),
                ChatChannel("4", "rainyday", "RainyDay", sample("sea")),
                ChatChannel("5", "skywalk", "SkyWalk", sample("city")),
                ChatChannel("6", "mira_tv", "Mira", sample("forest")),
                ChatChannel("7", "riverside", "RiverSide", sample("sea")),
                ChatChannel("8", "afterhours", "AfterHours"),
            ),
            streams = mapOf(
                "1" to TwitchStreamInfo("a", "", 1532, "Прогулка по Альпам", "Travel & Outdoors", sample("mountain")),
                "2" to TwitchStreamInfo("b", "", 418, "Вечерний джаз на пианино", "Music", sample("music")),
                "3" to TwitchStreamInfo("c", "", 87, "Финал турнира", "Chess", sample("chess")),
                "5" to TwitchStreamInfo("d", "", 241, "Нью-Йорк с высоты", "Just Chatting", sample("city")),
                "6" to TwitchStreamInfo("e", "", 119, "Рисуем лес на закате", "Art", sample("forest")),
            ),
        )
        var opened = ""
        var loadedNext = false
        composeRule.runOnUiThread {
            val host = ComposeView(composeRule.activity)
            composeRule.activity.addContentView(host, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            host.setContent {
                ProvideAppResourceStrings(AppLanguage.RUSSIAN) {
                    FerventioTheme {
                        FollowingScreen(
                            appLanguage = AppLanguage.RUSSIAN,
                            session = TwitchSession("test", "5", "test", setOf(FOLLOWED_CHANNELS_SCOPE), 3600),
                            openChannels = listOf(page.channels.first()),
                            showAvatars = true,
                            authorizing = false,
                            onAuthorize = {},
                            loadPage = { cursor ->
                                if (cursor == null) page.copy(cursor = "next") else {
                                    loadedNext = true
                                    ChannelSuggestionPage(listOf(ChatChannel("9", "chessclub", "ChessClub")))
                                }
                            },
                            onDismiss = {},
                            onAdd = { opened = it },
                        )
                    }
                }
            }
        }
        composeRule.onNodeWithText("PixelGarden").assertIsDisplayed()
        captureIfRequested("suggestions")
        composeRule.onNodeWithTag(ADD_CHANNEL_INPUT_TEST_TAG).performTextInput("сруыы")
        composeRule.onNodeWithText("PixelGarden").assertDoesNotExist()
        composeRule.waitUntil(timeoutMillis = STATE_TIMEOUT_MILLIS) { loadedNext }
        composeRule.onNodeWithText("ChessClub").assertIsDisplayed()
        captureIfRequested("layout-search")
        composeRule.onNodeWithText("NorthernLight").performClick()
        composeRule.runOnIdle { assertEquals("northernlight", opened) }
    }

    private fun captureIfRequested(name: String, themeChanged: Boolean = false) {
        if (InstrumentationRegistry.getArguments().getString("screenshots") != "true") return
        composeRule.waitForIdle()
        // System bars animate separately from Compose after theme changes.
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        automation.waitForIdle(if (themeChanged) 2000L else 800L, 5000)
        val screenshot = requireNotNull(automation.takeScreenshot())
        context.filesDir.resolve("$name.png").outputStream().use {
            check(screenshot.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
        screenshot.recycle()
    }

    @Test
    fun notificationsPageUsesAutomaticRegistrationWithoutServerEditor() {
        openSettings()

        openSettingsPage("Уведомления")

        val automaticRegistrationText =
            "Уведомления подключаются автоматически после входа в Twitch. " +
                "Вводить адрес сервера или отдельно включать push не нужно."
        composeRule.onNodeWithTag(SETTINGS_PAGE_LIST_TEST_TAG)
            .performScrollToNode(hasText(automaticRegistrationText))
        composeRule.onNodeWithText(automaticRegistrationText).assertIsDisplayed()
        composeRule.onNodeWithTag(SETTINGS_PAGE_LIST_TEST_TAG)
            .performScrollToNode(hasText("Настройки уведомлений Android"))
        composeRule.onNodeWithText("Настройки уведомлений Android").assertIsDisplayed()
        composeRule.onNodeWithText("Сервер Ferventio").assertDoesNotExist()
        composeRule.onNodeWithText("Подключить push").assertDoesNotExist()
    }

    @Test
    fun aboutPageExposesOnlyFlavorAppropriateCrashUi() {
        openSettings()

        openSettingsPage("О приложении")

        val versionText = "Версия ${BuildConfig.VERSION_NAME}"
        composeRule.onNodeWithTag(SETTINGS_PAGE_LIST_TEST_TAG)
            .performScrollToNode(hasText(versionText))
        composeRule.onNodeWithText(versionText).assertIsDisplayed()

        if (BuildConfig.LOCAL_CRASH_REPORTING) {
            composeRule.onNodeWithTag(SETTINGS_PAGE_LIST_TEST_TAG)
                .performScrollToNode(hasText("Локальные отчёты о сбоях"))
            composeRule.onNodeWithText("Локальные отчёты о сбоях").assertIsDisplayed()
            composeRule.onNodeWithTag(SETTINGS_PAGE_LIST_TEST_TAG)
                .performScrollToNode(hasText("Удалить локальные отчёты"))
            composeRule.onNodeWithText("Экспортировать отчёты").assertIsDisplayed()
            composeRule.onNodeWithText("Удалить локальные отчёты").performClick()
            composeRule.onNodeWithText("Удалить локальные отчёты?").assertIsDisplayed()
            composeRule.onNodeWithText("Отмена").performClick()
            composeRule.onNodeWithText("Удалить локальные отчёты?").assertDoesNotExist()
        } else {
            composeRule.onNodeWithText("Локальные отчёты о сбоях").assertDoesNotExist()
            composeRule.onNodeWithText("Экспортировать отчёты").assertDoesNotExist()
            composeRule.onNodeWithText("Удалить локальные отчёты").assertDoesNotExist()
        }
    }


    @Test
    fun aboutPageRespectsPrivacyVisibilityAndOpensFlavorAwareOpenSourceLicenses() {
        openSettings()

        openSettingsPage("О приложении")

        if (BuildConfig.SHOW_PRIVACY_POLICY_IN_APP) {
            composeRule.onNodeWithTag(SETTINGS_PAGE_LIST_TEST_TAG)
                .performScrollToNode(hasText("Политика конфиденциальности"))
            composeRule.onNodeWithText("Политика конфиденциальности").performClick()
            composeRule.onNodeWithText("Действует с $PRIVACY_POLICY_EFFECTIVE_DATE").assertIsDisplayed()
            composeRule.onNodeWithTag(SETTINGS_PAGE_LIST_TEST_TAG)
                .performScrollToNode(hasText("4. Передача третьим сторонам"))
            composeRule.onNodeWithText("4. Передача третьим сторонам").assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Назад").performClick()
            composeRule.onNodeWithText("О приложении").assertIsDisplayed()
        } else {
            composeRule.onNodeWithText("Политика конфиденциальности").assertDoesNotExist()
            composeRule.onNodeWithText("Открыть опубликованную web-версию").assertDoesNotExist()
        }

        composeRule.onNodeWithTag(SETTINGS_PAGE_LIST_TEST_TAG)
            .performScrollToNode(hasText("Лицензии open-source"))
        composeRule.onNodeWithText("Лицензии open-source").performClick()
        composeRule.onNodeWithText("AndroidX / Jetpack / Compose / Room").assertIsDisplayed()
        composeRule.onNodeWithTag(SETTINGS_PAGE_LIST_TEST_TAG)
            .performScrollToNode(hasText("Apache License 2.0"))
        composeRule.onNodeWithText("Apache License 2.0").assertIsDisplayed()

        if (BuildConfig.PUSH_TRANSPORT == "fcm") {
            composeRule.onNodeWithTag(SETTINGS_PAGE_LIST_TEST_TAG)
                .performScrollToNode(hasText("Firebase Android SDK"))
            composeRule.onNodeWithText("Firebase Android SDK").assertIsDisplayed()
        } else {
            composeRule.onNodeWithText("Firebase Android SDK").assertDoesNotExist()
            composeRule.onNodeWithText("Protocol Buffers Lite").assertDoesNotExist()
        }
    }

    private fun openSettingsPage(title: String) {
        composeRule.onNodeWithTag(SETTINGS_HOME_LIST_TEST_TAG)
            .performScrollToNode(hasText(title))
        composeRule.onNode(hasText(title) and hasClickAction()).performClick()
        composeRule.waitUntil(timeoutMillis = STATE_TIMEOUT_MILLIS) {
            runCatching {
                composeRule.onNodeWithTag(SETTINGS_PAGE_LIST_TEST_TAG).fetchSemanticsNode()
            }.isSuccess
        }
        composeRule.onNodeWithTag(SETTINGS_PAGE_LIST_TEST_TAG).assertExists()
    }

    private fun openSettings() {
        composeRule.onNodeWithContentDescription("Настройки").performClick()
        composeRule.waitUntil(timeoutMillis = STATE_TIMEOUT_MILLIS) {
            runCatching {
                composeRule.onNodeWithTag(SETTINGS_HOME_LIST_TEST_TAG).fetchSemanticsNode()
            }.isSuccess
        }
        composeRule.onNodeWithTag(SETTINGS_HOME_LIST_TEST_TAG).assertExists()
    }

    private fun resetToAnonymous(channelLogins: List<String>): FerventioUiState {
        check(
            context.getSharedPreferences(SETTINGS_FILE_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .putBoolean(VIEWER_PUBLIC_ARCHIVE, false)
                .commit(),
        ) { "Unable to clear Compose UI test settings" }
        SecureTokenStore(context).clear()

        val settings = SettingsStore(context)
        settings.channelLogins = channelLogins
        settings.selectedChannelLogin = channelLogins.firstOrNull()
        settings.markChannelsExplicitlyEmpty(channelLogins.isEmpty())

        controller.bootstrap()
        composeRule.waitUntil(timeoutMillis = STATE_TIMEOUT_MILLIS) {
            val state = controller.state.value
            !state.isBootstrapping &&
                state.isAnonymous &&
                state.channels.map { it.login } == channelLogins
        }
        controller.openChats()
        composeRule.waitUntil(timeoutMillis = STATE_TIMEOUT_MILLIS) {
            controller.state.value.requestedMainSection == null
        }
        composeRule.waitForIdle()
        return controller.state.value
    }

    private companion object {
        const val SETTINGS_FILE_NAME = "ferventio_settings"
        const val STATE_TIMEOUT_MILLIS = 10_000L
    }
}
