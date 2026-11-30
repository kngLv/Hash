package com.hash.home.ui.eye.detail

import android.content.Context
import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.AsyncDifferConfig
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.chad.library.adapter4.BaseQuickAdapter
import com.hash.common.utils.image.ImageLoader
import com.hash.home.R
import com.hash.home.data.model.EyeReply
import com.hash.home.databinding.ItemEyeReplyBinding
import com.hash.home.ui.eye.adapter.item.eyeAvatarOptions

internal class EyeReplyAdapter :
    BaseQuickAdapter<EyeReply, EyeReplyAdapter.Holder>(config = AsyncDifferConfig.Builder(Diff).build()) {
    override fun onCreateViewHolder(context: Context, parent: ViewGroup, viewType: Int) = Holder(
        ItemEyeReplyBinding.inflate(LayoutInflater.from(context), parent, false),
    )

    override fun onBindViewHolder(holder: Holder, position: Int, item: EyeReply?) {
        item?.let(holder::bind)
    }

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
            replyMeta.isVisible = date.isVisible || likes.isVisible
            likes.text = context.getString(R.string.eye_reply_likes, reply.likeCount)
        }
    }

    private object Diff : DiffUtil.ItemCallback<EyeReply>() {
        override fun areItemsTheSame(oldItem: EyeReply, newItem: EyeReply) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: EyeReply, newItem: EyeReply) = oldItem == newItem
    }
}
