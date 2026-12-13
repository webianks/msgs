package com.webianks.msgs.ui

import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.webianks.msgs.R
import com.webianks.msgs.data.Conversation
import com.webianks.msgs.databinding.ItemConversationBinding

class ConversationAdapter(
    private val onClick: (Conversation) -> Unit,
    private val onLongClick: (Conversation) -> Unit,
) : ListAdapter<Conversation, ConversationAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemConversationBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    inner class Holder(private val b: ItemConversationBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(c: Conversation) {
            val ctx = b.root.context
            val unread = c.unreadCount > 0
            b.avatar.setImageDrawable(AvatarDrawable(c.displayName))
            b.name.text = c.displayName
            b.snippet.text = if (c.lastIsOutgoing) ctx.getString(R.string.snippet_you, c.snippet) else c.snippet
            b.time.text = ctx.shortTime(c.date)
            val style = if (unread) Typeface.BOLD else Typeface.NORMAL
            b.name.setTypeface(null, style)
            b.snippet.setTypeface(null, style)
            b.time.setTypeface(null, style)
            b.unreadBadge.isVisible = unread
            b.unreadBadge.text = if (c.unreadCount > 99) "99+" else c.unreadCount.toString()
            b.root.setOnClickListener { onClick(c) }
            b.root.setOnLongClickListener { onLongClick(c); true }
        }
    }

    private object Diff : DiffUtil.ItemCallback<Conversation>() {
        override fun areItemsTheSame(a: Conversation, b: Conversation) = a.threadId == b.threadId
        override fun areContentsTheSame(a: Conversation, b: Conversation) = a == b
    }
}
