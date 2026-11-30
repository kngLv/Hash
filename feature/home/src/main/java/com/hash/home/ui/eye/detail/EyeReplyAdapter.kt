package com.hash.home.ui.eye.detail

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.hash.common.utils.image.ImageLoader
import com.hash.home.R
import com.hash.home.data.model.EyeReply
import com.hash.home.databinding.ItemEyeReplyBinding
import com.hash.home.ui.eye.adapter.item.eyeAvatarOptions

internal class EyeReplyAdapter : ListAdapter<EyeReply, EyeReplyAdapter.Holder>(Diff) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        ItemEyeReplyBinding.inflate(LayoutInflater.from(parent.context), parent, false),
    )

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    class Holder(private val binding: ItemEyeReplyBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(reply: EyeReply) = with(binding) {
            val context = root.context
            author.text = reply.user?.nickname?.takeIf(String::isNotBlank)
                ?: context.getString(R.string.eye_reply_anonymous)
            ImageLoader.load(avatar, reply.user?.avatar, eyeAvatarOptions)
            message.text = reply.message
            date.isVisible = reply.createTime > 0
            if (date.isVisible) {
                date.text = DateUtils.getRelativeTimeSpanString(
                    reply.createTime, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS,
                )
            }
            likes.isVisible = reply.likeCount > 0
            likes.text = context.getString(R.string.eye_reply_likes, reply.likeCount)
        }
    }

    private object Diff : DiffUtil.ItemCallback<EyeReply>() {
        override fun areItemsTheSame(oldItem: EyeReply, newItem: EyeReply) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: EyeReply, newItem: EyeReply) = oldItem == newItem
    }
}
