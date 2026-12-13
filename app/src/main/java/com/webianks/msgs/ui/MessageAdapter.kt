package com.webianks.msgs.ui

import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.color.MaterialColors
import com.webianks.msgs.R
import com.webianks.msgs.data.Message
import com.webianks.msgs.databinding.ItemMessageBinding

/** Chat bubbles: incoming on the start side, outgoing on the end side. */
class MessageAdapter(private val onLongClick: (Message) -> Unit) :
    ListAdapter<Message, MessageAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemMessageBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    inner class Holder(private val b: ItemMessageBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(m: Message) {
            val ctx = b.root.context
            b.body.text = m.body
            b.meta.text = when {
                m.isFailed -> ctx.getString(R.string.status_failed)
                m.isPending -> ctx.getString(R.string.status_sending)
                else -> ctx.messageTime(m.date)
            }
            (b.bubble.layoutParams as FrameLayout.LayoutParams).gravity =
                if (m.isIncoming) Gravity.START else Gravity.END
            val bg = if (m.isIncoming) com.google.android.material.R.attr.colorSurfaceContainerHighest
            else com.google.android.material.R.attr.colorPrimaryContainer
            val fg = if (m.isIncoming) com.google.android.material.R.attr.colorOnSurface
            else com.google.android.material.R.attr.colorOnPrimaryContainer
            b.bubble.backgroundTintList = android.content.res.ColorStateList.valueOf(MaterialColors.getColor(b.bubble, bg))
            b.body.setTextColor(MaterialColors.getColor(b.body, fg))
            b.meta.setTextColor(
                if (m.isFailed) MaterialColors.getColor(b.meta, androidx.appcompat.R.attr.colorError)
                else MaterialColors.getColor(b.meta, fg)
            )
            b.bubble.setOnLongClickListener { onLongClick(m); true }
        }
    }

    private object Diff : DiffUtil.ItemCallback<Message>() {
        override fun areItemsTheSame(a: Message, b: Message) = a.id == b.id
        override fun areContentsTheSame(a: Message, b: Message) = a == b
    }
}
