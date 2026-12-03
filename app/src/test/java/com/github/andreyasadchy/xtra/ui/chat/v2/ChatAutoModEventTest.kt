package com.github.andreyasadchy.xtra.ui.chat.v2

import com.github.andreyasadchy.xtra.ui.chat.v2.domain.ChatAutoModStatus
import com.github.andreyasadchy.xtra.ui.chat.v2.domain.ChatEvent
import com.github.andreyasadchy.xtra.ui.chat.v2.domain.ChatMessage
import com.github.andreyasadchy.xtra.ui.chat.v2.domain.ChatMessageId
import com.github.andreyasadchy.xtra.ui.chat.v2.domain.ChatMessageKind
import com.github.andreyasadchy.xtra.ui.chat.v2.domain.ChatSegment
import com.github.andreyasadchy.xtra.ui.chat.v2.domain.ChatSessionKey
import com.github.andreyasadchy.xtra.ui.chat.v2.presentation.ChatEventKind
import com.github.andreyasadchy.xtra.ui.chat.v2.presentation.ChatPiece
import com.github.andreyasadchy.xtra.ui.chat.v2.presentation.ChatRowCompiler
import com.github.andreyasadchy.xtra.ui.chat.v2.session.ChatEventProcessor
import com.github.andreyasadchy.xtra.ui.chat.v2.session.ChatTimelineStore
import com.github.andreyasadchy.xtra.ui.chat.v2.transport.TwitchChatEventParser
import com.github.andreyasadchy.xtra.ui.chat.v2.transport.eventSubSubscriptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class ChatAutoModEventTest {
    @Test
    fun senderAutoModSubscriptionsAreOptInAndRequireAUserId() {
        val withoutAutoMod = eventSubSubscriptions(
            channelId = "channel",
            userId = "user",
            enableRewardRedemptions = false,
            enableModerationActionNotices = false,
        )
        val withoutUser = eventSubSubscriptions(
            channelId = "channel",
            userId = null,
            enableRewardRedemptions = false,
            enableModerationActionNotices = false,
            enableAutoModUserEvents = true,
        )
        val withAutoMod = eventSubSubscriptions(
            channelId = "channel",
            userId = "user",
            enableRewardRedemptions = false,
            enableModerationActionNotices = false,
            enableAutoModUserEvents = true,
        )

        assertFalse(withoutAutoMod.any { it.type in AUTO_MOD_SUBSCRIPTIONS })
        assertFalse(withoutUser.any { it.type in AUTO_MOD_SUBSCRIPTIONS })
        assertEquals(AUTO_MOD_SUBSCRIPTIONS, withAutoMod.filter { it.type in AUTO_MOD_SUBSCRIPTIONS }.map { it.type }.toSet())
        assertTrue(withAutoMod.all { it.condition["user_id"] == "user" })
    }

    @Test
    fun heldAndDeniedEventsRenderTheSenderMessageAndUpdateOneTimelineRow() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val store = ChatTimelineStore(scope)
        val processor = ChatEventProcessor(scope, store)
        val key = ChatSessionKey("channel", 1)
        try {
            processor.activate(key)
            val held = TwitchChatEventParser.fromEventSubAutoModHold(autoModEvent(), TIMESTAMP)
            checkNotNull(held)
            processor.submit(key, held)

            val row = ChatRowCompiler().compile(held.message)
            assertEquals(ChatEventKind.MODERATION, row.eventPresentation?.kind)
            assertEquals(
                "AutoMod is reviewing your message",
                (row.eventPresentation?.titlePieces?.single() as ChatPiece.Text).value,
            )
            assertEquals("This is my message", (held.message.segments.single() as ChatSegment.Text).text)

            val denied = TwitchChatEventParser.fromEventSubAutoModUpdate(
                autoModEvent(status = "denied"),
                TIMESTAMP,
            )
            checkNotNull(denied)
            processor.submit(key, denied)

            val messages = store.snapshot()
            assertEquals(1, messages.size)
            assertEquals(ChatAutoModStatus.DENIED, messages.single().autoModStatus)
            assertEquals("user-id", messages.single().user?.id)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun publicMessageAfterApprovalReplacesHeldBodyAndKeepsApprovalState() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val store = ChatTimelineStore(scope)
        val processor = ChatEventProcessor(scope, store)
        val key = ChatSessionKey("channel", 2)
        try {
            processor.activate(key)
            val held = checkNotNull(TwitchChatEventParser.fromEventSubAutoModHold(autoModEvent(), TIMESTAMP))
            val approved = checkNotNull(
                TwitchChatEventParser.fromEventSubAutoModUpdate(
                    autoModEvent(status = "approved", text = "This is my message!"),
                    TIMESTAMP,
                ),
            )
            processor.submit(key, held)
            processor.submit(key, approved)

            val publicMessage = (TwitchChatEventParser.fromEventSub(
                JSONObject(
                    """
                    {
                      "broadcaster_user_id":"channel",
                      "chatter_user_id":"user-id",
                      "chatter_user_login":"viewer",
                      "chatter_user_name":"Viewer",
                      "message_id":"message-id",
                      "message":{"text":"This is my message!","fragments":[{"type":"text","text":"This is my message!"}]},
                      "message_type":"text"
                    }
                    """.trimIndent(),
                ),
                TIMESTAMP,
            ))
            processor.submit(key, publicMessage)

            val messages = store.snapshot()
            assertEquals(1, messages.size)
            assertEquals(ChatAutoModStatus.APPROVED, messages.single().autoModStatus)
            assertEquals("This is my message!", messages.single().rawText)
            assertEquals(ChatMessageKind.CHAT, messages.single().kind)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun senderAutoModEventReplacesTheLocalRejectionFallback() = runBlocking {
        listOf(
            "automod_held" to "Your message has been held for review by Automod.",
            "msg_rejected" to "Hey! Your message is being checked by mods and has not been sent.",
        ).forEachIndexed { index, (noticeType, noticeText) ->
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
            val store = ChatTimelineStore(scope)
            val processor = ChatEventProcessor(scope, store)
            val key = ChatSessionKey("channel", 3L + index)
            try {
                processor.activate(key)
                val timestampMs = Instant.parse(TIMESTAMP).toEpochMilli()
                val notice = ChatMessage(
                    id = ChatMessageId("local-notice-$noticeType"),
                    channelId = "channel",
                    timestampMs = timestampMs,
                    user = null,
                    badges = emptyList(),
                    segments = emptyList(),
                    kind = ChatMessageKind.NOTICE,
                    systemText = noticeText,
                    noticeType = noticeType,
                )
                processor.submit(key, ChatEvent.Notice(notice, notice.id.value, timestampMs))
                val held = checkNotNull(TwitchChatEventParser.fromEventSubAutoModHold(autoModEvent(), TIMESTAMP))
                processor.submit(key, held)

                val messages = store.snapshot()
                assertEquals(1, messages.size)
                assertEquals(ChatAutoModStatus.HELD, messages.single().autoModStatus)
                assertEquals("This is my message", messages.single().rawText)

                val lateNotice = notice.copy(id = ChatMessageId("late-notice-$noticeType"), timestampMs = timestampMs + 1_000)
                processor.submit(key, ChatEvent.Notice(lateNotice, lateNotice.id.value, lateNotice.timestampMs))
                val afterLateNotice = store.snapshot()
                assertEquals(1, afterLateNotice.size)
                assertEquals(ChatAutoModStatus.HELD, afterLateNotice.single().autoModStatus)
            } finally {
                scope.cancel()
            }
        }
    }

    private fun autoModEvent(
        status: String? = null,
        text: String = "This is my message",
    ): JSONObject = JSONObject(
        buildString {
            append(
                """
                {
                  "broadcaster_user_id":"channel",
                  "user_id":"user-id",
                  "user_login":"viewer",
                  "user_name":"Viewer",
                  "message_id":"message-id",
                  "message":{"text":"$text","fragments":[{"type":"text","text":"$text"}]}
                """.trimIndent(),
            )
            if (status != null) append(",\"status\":\"$status\"")
            append("}")
        },
    )

    private companion object {
        const val TIMESTAMP = "2026-12-03T12:00:00Z"
        val AUTO_MOD_SUBSCRIPTIONS = setOf(
            "channel.chat.user_message_hold",
            "channel.chat.user_message_update",
        )
    }
}
