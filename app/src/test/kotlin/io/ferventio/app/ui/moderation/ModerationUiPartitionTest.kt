package io.ferventio.app.ui

import io.ferventio.app.domain.AutoModHeldMessage
import io.ferventio.app.domain.ChatChannel
import io.ferventio.app.domain.AutoModMessageStatus
import io.ferventio.app.domain.ModerationUser
import io.ferventio.app.domain.ModerationUserGroup
import kotlin.test.Test
import kotlin.test.assertEquals

class ModerationUiPartitionTest {
    @Test
    fun prioritizesOldestPendingMessageInAnotherModeratedChannel() {
        val channels = listOf("a", "b", "c").map { ChatChannel(it, it, it) }
        fun held(id: String, channel: String, seconds: String) =
            autoMod(id, channel, AutoModMessageStatus.HELD).copy(heldAt = "2026-09-20T10:00:${seconds}Z")
        val queue = listOf(
            held("current", "a", "01"),
            held("no-access", "d", "02"),
            held("recent", "b", "20"),
            held("older", "c", "10"),
            held("oldest", "c", "05"),
            held("done", "b", "03").copy(status = AutoModMessageStatus.APPROVED),
        )
        assertEquals("c", nextAutoModChannel(channels, "a", queue)?.id)
        assertEquals(null, nextAutoModChannel(channels.take(1), "a", queue))
        assertEquals(2, heldCountsByChannel(queue)["c"])
        assertEquals(1, heldCountsByChannel(queue)["b"])
        assertEquals(listOf("oldest", "older"), partitionAutoModQueue(queue, "c").held.map { it.messageId })
    }

    @Test
    fun autoModPartitionFiltersChannelInOnePassAndCapsRecentItems() {
        val queue = listOf(
            autoMod("held-1", "channel", AutoModMessageStatus.HELD),
            autoMod("other", "other", AutoModMessageStatus.HELD),
            autoMod("approved", "channel", AutoModMessageStatus.APPROVED),
            autoMod("denied", "channel", AutoModMessageStatus.DENIED),
            autoMod("expired", "channel", AutoModMessageStatus.EXPIRED),
        )

        val partition = partitionAutoModQueue(
            queue = queue,
            channelId = "channel",
            recentLimit = 2,
        )

        assertEquals(listOf("held-1"), partition.held.map(AutoModHeldMessage::messageId))
        assertEquals(
            listOf("approved", "denied"),
            partition.recent.map(AutoModHeldMessage::messageId),
        )
    }

    @Test
    fun chatterGroupingPreservesPriorityAndInputOrderInsideGroups() {
        val users = listOf(
            user("viewer-1", ModerationUserGroup.VIEWER),
            user("mod-1", ModerationUserGroup.MODERATOR),
            user("owner", ModerationUserGroup.BROADCASTER),
            user("viewer-2", ModerationUserGroup.VIEWER),
            user("vip", ModerationUserGroup.VIP),
        )

        val grouped = groupModerationChatters(users)

        assertEquals(
            listOf(
                ModerationUserGroup.BROADCASTER,
                ModerationUserGroup.MODERATOR,
                ModerationUserGroup.VIP,
                ModerationUserGroup.VIEWER,
            ),
            grouped.map { it.first },
        )
        assertEquals(
            listOf("viewer-1", "viewer-2"),
            grouped.last().second.map(ModerationUser::id),
        )
    }

    private fun autoMod(
        messageId: String,
        channelId: String,
        status: AutoModMessageStatus,
    ) = AutoModHeldMessage(
        channelId = channelId,
        channelLogin = channelId,
        channelName = channelId,
        userId = "user-$messageId",
        userLogin = "user_$messageId",
        userName = "User $messageId",
        messageId = messageId,
        text = messageId,
        status = status,
    )

    private fun user(
        id: String,
        group: ModerationUserGroup,
    ) = ModerationUser(
        id = id,
        login = id.replace('-', '_'),
        displayName = id,
        group = group,
    )
}
