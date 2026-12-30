package io.ferventio.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ReplyThreadResolverTest {
    @Test
    fun resolvesRootDirectReplyAndNestedReplyChronologically() {
        val root = message("root", 1)
        val child = message("child", 2, ReplyContext(parentMessageId = "root", threadMessageId = "root"))
        val nested = message("nested", 3, ReplyContext(parentMessageId = "child", threadMessageId = "root"))
        val unrelated = message("other", 4)

        val result = ReplyThreadResolver.resolve(child, listOf(unrelated, nested, root, child))

        assertEquals(listOf("root", "child", "nested"), result.map(ChatMessage::id))
    }

    @Test
    fun rootMessageIdFallsBackToParentForLegacyReplies() {
        val reply = message("reply", 2, ReplyContext(parentMessageId = "root"))

        assertEquals("root", ReplyThreadResolver.rootMessageId(reply))
    }

    @Test
    fun legacyLeafFindsAncestorsSiblingsAndLocalAliasesAcrossOutOfOrderPages() {
        val root = message("local", 1).copy(serverMessageId = "root")
        val child = message("child", 2, ReplyContext("root"))
        val leaf = message("leaf", 4, ReplyContext("child"))
        val sibling = message("sibling", 3, ReplyContext("root"))
        val other = message("foreign", 5, ReplyContext("child")).copy(channelId = "elsewhere")
        val rows = ReplyThreadResolver.resolve(leaf, listOf(leaf, sibling, child, other, message("root", 1), root))
        assertEquals(listOf("local", "child", "sibling", "leaf"), rows.map { it.id })
    }

    @Test
    fun cyclicAndMissingParentsCannotLoopOrMergeUnrelatedReplies() {
        val first = message("a", 1, ReplyContext("b"))
        val second = message("b", 2, ReplyContext("a"))
        val other = message("c", 3, ReplyContext("missing"))
        assertEquals(listOf(first, second), ReplyThreadResolver.resolve(second, listOf(other, second, first)))
        assertEquals(setOf("c", "missing", "extra"), ReplyThreadResolver.connectedIds(other, emptyList(),
            listOf(ReplyLink("extra", "missing", null))))
    }

    @Test
    fun staleCopyCannotUndoDeletion() {
        val root = message("a", 1)
        val deleted = root.copy(flags = MessageFlags(isDeleted = true))
        assertEquals(listOf(deleted), ReplyThreadResolver.resolve(root, listOf(deleted, root)))
    }

    private fun message(id: String, second: Long, reply: ReplyContext? = null) = ChatMessage(
        id = id,
        channelId = "channel",
        channelLogin = "channel",
        author = ChatAuthor("user-$id", id, id),
        text = id,
        timestamp = "2026-07-22T10:00:0${second}Z",
        timestampMillis = second * 1_000L,
        reply = reply,
    )
}
