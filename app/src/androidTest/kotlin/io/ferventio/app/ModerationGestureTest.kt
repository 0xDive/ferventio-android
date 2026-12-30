package io.ferventio.app

import androidx.activity.compose.setContent
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import io.ferventio.app.ui.replySwipe
import io.ferventio.app.domain.ChatAuthor
import io.ferventio.app.domain.ChatMessage
import io.ferventio.shared.settings.ModerationSwipes
import io.ferventio.shared.settings.SwipeAction
import io.ferventio.shared.ui.chat.AutoModSwipeRow
import io.ferventio.shared.ui.chat.ModerationSwipeRow
import io.ferventio.shared.ui.chat.QuickModerationButtons
import io.ferventio.shared.ui.theme.FerventioTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ModerationGestureTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun moderationConsumesOnlyItsOwnDragInsideChannelPager() {
        var replies = 0
        val actions = mutableListOf<SwipeAction>()
        val decisions = mutableListOf<Boolean>()
        val message = ChatMessage(
            id = "message", channelId = "channel", channelLogin = "channel",
            author = ChatAuthor(id = "author", login = "login", displayName = "Author"),
            text = "Hello", timestamp = "2026-01-01T00:00:00Z",
        )
        compose.runOnUiThread {
            compose.activity.setContent {
                FerventioTheme {
                    HorizontalPager(state = rememberPagerState { 2 }) { page ->
                        Column {
                            ModerationSwipeRow(
                                message, "moderator", true, ModerationSwipes(enabled = true),
                                confirm = false, onAction = { actions.add(it) },
                            ) {
                                Text(
                                    "Message",
                                    Modifier.fillMaxWidth().height(40.dp).testTag("message-$page")
                                        .replySwipe(message.id, "Reply") { replies++ }
                                        .pointerInput(Unit) { detectTapGestures(onLongPress = {}, onTap = {}) },
                                )
                            }
                            AutoModSwipeRow(true, onDecision = { decisions.add(it) }) {
                                Text("AutoMod", Modifier.fillMaxWidth().height(52.dp).testTag("hold-$page"))
                            }
                            Row(Modifier.testTag("buttons-$page")) {
                                QuickModerationButtons("Ban", "Delete", {}, {})
                                Text("Short text", Modifier.height(24.dp))
                            }
                            Text("Short text", Modifier.height(24.dp).testTag("plain-$page"))
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(
            compose.onNodeWithTag("plain-0").fetchSemanticsNode().size.height,
            compose.onNodeWithTag("buttons-0").fetchSemanticsNode().size.height,
        )
        val row = compose.onNodeWithTag("message-0")
        row.performTouchInput { swipeRight(startX = width * 0.3f) }
        compose.runOnIdle {
            assertEquals(1, replies)
            assertEquals(0, actions.size)
        }
        row.performTouchInput {
            down(center)
            advanceEventTime(200)
            moveTo(center + Offset(60.dp.toPx(), 0f))
            up()
        }
        row.performTouchInput {
            down(center)
            advanceEventTime(200)
            moveTo(center - Offset(90.dp.toPx(), 0f))
            moveTo(center)
            up()
        }
        compose.onNodeWithTag("hold-0").performTouchInput { swipeRight(startX = centerX) }
        compose.onNodeWithTag("hold-0").performTouchInput { swipeLeft(startX = centerX) }
        compose.runOnIdle {
            assertEquals(listOf(SwipeAction.Timeout(1)), actions)
            assertEquals(listOf(true, false), decisions)
        }
        row.performTouchInput { swipeLeft(startX = width * 0.8f) }
        compose.onNodeWithTag("message-1").assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(1, actions.size)
            assertEquals(1, replies)
        }
    }
}
