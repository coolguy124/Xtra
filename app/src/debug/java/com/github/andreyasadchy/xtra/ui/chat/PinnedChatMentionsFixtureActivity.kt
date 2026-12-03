package com.github.andreyasadchy.xtra.ui.chat

import android.os.Bundle
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.github.andreyasadchy.xtra.R
import com.github.andreyasadchy.xtra.databinding.ActivityPinnedMentionsFixtureBinding
import com.github.andreyasadchy.xtra.databinding.ViewPinnedMentionsBinding
import com.github.andreyasadchy.xtra.ui.chat.v2.domain.ChatMessage
import com.github.andreyasadchy.xtra.ui.chat.v2.domain.ChatMessageId
import com.github.andreyasadchy.xtra.ui.chat.v2.domain.ChatMessageKind
import com.github.andreyasadchy.xtra.ui.chat.v2.domain.ChatSegment
import com.github.andreyasadchy.xtra.ui.chat.v2.domain.ChatUser
import com.google.android.material.color.MaterialColors

/** Debug-only, deterministic preview that drives the production pinned-mention controller. */
class PinnedChatMentionsFixtureActivity : AppCompatActivity() {
    private lateinit var binding: ActivityPinnedMentionsFixtureBinding
    private lateinit var controller: PinnedChatMentionsController
    private val messages = ArrayList<ChatMessage>()
    private var mentionNumber = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.DarkTheme)
        super.onCreate(savedInstanceState)
        binding = ActivityPinnedMentionsFixtureBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val settings = ChatHighlightSettings(viewerId = "fixture-viewer-id", viewerLogin = "viewer")
        controller = PinnedChatMentionsController { settings }
        controller.attach(
            this,
            ViewPinnedMentionsBinding.bind(binding.root.findViewById(R.id.pinnedMentionsOverlay)),
        )
        controller.restore(savedInstanceState)
        controller.onPinSettingChanged(true)
        addChatLine("Chat continues to move below while unread mentions stay here.")
        // Start empty so the first live append also exercises the production empty-chat path.
        controller.onChatMessages(messages, appendedCount = 0)
        repeat(4) { addSampleMention() }
        binding.addMention.setOnClickListener { addSampleMention() }
    }

    private fun addSampleMention() {
        mentionNumber++
        val message = message(
            id = "fixture-mention-$mentionNumber",
            sender = "Viewer$mentionNumber",
            text = "Hey @viewer, can you check this out? Mention $mentionNumber.",
            timestampMs = System.currentTimeMillis() + mentionNumber,
        )
        messages += message
        addChatLine("${message.user?.displayName}: ${message.rawText}")
        controller.onChatMessages(messages, appendedCount = 1)
    }

    private fun addChatLine(text: String) {
        binding.chatTimeline.addView(TextView(this).apply {
            this.text = text
            setTextSize(14f)
            setTextColor(
                MaterialColors.getColor(
                    binding.root,
                    com.google.android.material.R.attr.colorOnSurfaceVariant,
                ),
            )
            setPadding(0, dp(8), 0, dp(8))
        }, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }

    private fun message(id: String, sender: String, text: String, timestampMs: Long) = ChatMessage(
        id = ChatMessageId(id),
        channelId = "fixture-channel",
        timestampMs = timestampMs,
        user = ChatUser("${sender}-id", sender.lowercase(), sender, null),
        badges = emptyList(),
        segments = listOf(ChatSegment.Text(text)),
        rawText = text,
        kind = ChatMessageKind.CHAT,
    )

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
