package io.ferventio.app.push

import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NotificationDeliveryTest {
    private val reply = PushNotificationPayload(
        type = "reply", body = "hello", channelId = "42", messageId = "msg",
    )
    private val push = reply.copy(type = "mention", eventId = "event")

    @Test
    fun chatRulesAndPushShareOneAlertInEitherOrder() {
        val arrivals = listOf(reply, reply.copy(type = "highlight"), push, push.copy(
            type = "selected_user", eventId = "another",
        ))
        for (order in listOf(arrivals, arrivals.reversed())) {
            val delivery = NotificationDelivery()
            val posted = mutableListOf<PushNotificationPayload>()
            order.forEach { delivery.show(it, posted::add) }
            delivery.playSound(reply) { error("Repeated sound") }
            assertEquals(listOf(order.first()), posted)
        }
    }

    @Test
    fun soundOnlyRuleDoesNotHideLaterNotification() {
        val delivery = NotificationDelivery()
        var sounds = 0
        repeat(2) { delivery.playSound(reply) { sounds++ } }
        val posted = mutableListOf<PushNotificationPayload>()
        delivery.show(push, posted::add)
        assertEquals(1, sounds)
        assertEquals(listOf(push.copy(silent = true)), posted)
    }

    @Test
    fun unsuccessfulPostCanRetryAndSuccessfulPostSurvivesRestart() {
        var saved = emptyList<String>()
        val delivery = NotificationDelivery { saved = it }
        delivery.show(reply) { false }
        delivery.show(push) { true }
        assertEquals(1, saved.size)
        NotificationDelivery(saved).show(reply) { error("Replayed after restart") }
        repeat(150) { index -> delivery.show(reply.copy(messageId = "m$index")) { true } }
        assertEquals(128, saved.size)
        assertTrue(reply.deliveryKey() !in saved)
    }

    @Test
    fun sameTextDoesNotMergeDifferentMessagesChannelsOrEvents() {
        val delivery = NotificationDelivery()
        val posted = mutableListOf<PushNotificationPayload>()
        val hold = reply.copy(type = "automod_hold")
        val alerts = listOf(
            reply, reply.copy(channelId = "43"), reply.copy(messageId = "other"), hold,
            push.copy(type = "timeout"), push.copy(type = "timeout", eventId = "next"),
            reply.copy(messageId = null), reply.copy(messageId = ""),
        )
        alerts.forEach { delivery.show(it, posted::add) }
        delivery.show(hold.copy(eventId = "hold"), posted::add)
        assertEquals(alerts, posted)
    }

    @Test
    fun concurrentDeliveriesPostOnce() {
        val delivery = NotificationDelivery()
        val start = CountDownLatch(1)
        val count = AtomicInteger()
        listOf(reply, push).map { payload ->
            thread {
                start.await()
                delivery.show(payload) { count.incrementAndGet(); true }
            }
        }.also { start.countDown() }.forEach { it.join() }
        assertEquals(1, count.get())
    }

    @Test
    fun socketEnvelopeSuppliesMissingEventId() {
        val frame = PushSocketServerMessage(type = "notification", eventId = "outer", payload = reply)
        assertEquals("outer", frame.notificationPayload()?.eventId)
        assertEquals(push, frame.copy(payload = push).notificationPayload())
    }
}
