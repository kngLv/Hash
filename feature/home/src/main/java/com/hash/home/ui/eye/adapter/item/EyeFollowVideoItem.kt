package com.hash.home.ui.eye.adapter.item

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.chad.library.adapter4.BaseMultiItemAdapter.OnMultiItemAdapterListener
import com.hash.common.utils.image.ImageLoader
import com.hash.home.databinding.ItemEyeFollowVideoBinding
import com.hash.home.ui.eye.model.EyeFeedItem

/** 带作者或栏目资料的大视频条目，对应 `followCard`。 */
class EyeFollowVideoItem : OnMultiItemAdapterListener<EyeFeedItem, EyeFollowVideoItem.Holder> {

    override fun onCreate(context: Context, parent: ViewGroup, viewType: Int) = Holder(
        ItemEyeFollowVideoBinding.inflate(LayoutInflater.from(context), parent, false),
    )

    override fun onBind(holder: Holder, position: Int, item: EyeFeedItem?) {
        (item as? EyeFeedItem.FollowVideo)?.let(holder::bind)
    }

    class Holder(
        private val binding: ItemEyeFollowVideoBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: EyeFeedItem.FollowVideo) = with(binding) {
            ImageLoader.load(coverView, item.video.cover.feed ?: item.video.cover.detail, eyeCoverOptions)
            titleView.text = item.video.title
            metaView.text = item.byline
            bylineRow.isVisible = !metaView.text.isNullOrBlank()
            val avatar = if (item.video.author?.name.isNullOrBlank()) {
                item.publisher.avatarUrl
            } else {
                item.video.author?.avatarUrl
            }
            avatarView.isVisible = bylineRow.isVisible && !avatar.isNullOrBlank()
            if (avatarView.isVisible) ImageLoader.load(avatarView, avatar, eyeAvatarOptions)
            durationView.text = item.video.durationSeconds.toDurationText()
            durationView.isVisible = item.video.durationSeconds > 0
            adLabel.isVisible = item.video.isAd
        }
    }
}
