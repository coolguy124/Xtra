package com.github.andreyasadchy.xtra.ui.chat

import com.github.andreyasadchy.xtra.ui.chat.v2.domain.ChatMessage
import com.github.andreyasadchy.xtra.ui.chat.v2.domain.ChatSegment

internal data class PinnedChatMention(
    val id: String,
    val sender: String,
    val text: String,
    val timestampMs: Long,
)

internal fun ChatMessage.toPinnedChatMention(): PinnedChatMention? {
    val messageText = rawText ?: segments.joinToString(separator = "") { segment ->
        when (segment) {
            is ChatSegment.Text -> segment.text
            is ChatSegment.Mention -> segment.text
            is ChatSegment.Emote -> segment.fallbackText
            is ChatSegment.Gif -> segment.fallbackText
            is ChatSegment.Cheermote -> segment.text
        }
    }
    if (messageText.isBlank()) return null
    val sender = user?.displayName?.takeIf { it.isNotBlank() }
        ?: user?.login?.takeIf { it.isNotBlank() }
        ?: return null
    return PinnedChatMention(
        id = id.value,
        sender = sender,
        text = messageText,
        timestampMs = timestampMs,
    )
}
