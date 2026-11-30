package com.hash.home.ui.eye.adapter.item

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.chad.library.adapter4.BaseMultiItemAdapter.OnMultiItemAdapterListener
import com.hash.common.utils.image.ImageLoader
import com.hash.home.databinding.ItemEyeVideoSmallBinding
import com.hash.home.ui.eye.model.EyeFeedItem

/** 紧凑横向小视频条目，对应 `videoSmallCard`。 */
class EyeVideoSmallItem :
    OnMultiItemAdapterListener<EyeFeedItem, EyeVideoSmallItem.Holder> {

    override fun onCreate(context: Context, parent: ViewGroup, viewType: Int) = Holder(
        ItemEyeVideoSmallBinding.inflate(LayoutInflater.from(context), parent, false),
    )

    override fun onBind(holder: Holder, position: Int, item: EyeFeedItem?) {
        (item as? EyeFeedItem.VideoSmall)?.let(holder::bind)
    }

    class Holder(
        private val binding: ItemEyeVideoSmallBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: EyeFeedItem.VideoSmall) = with(binding) {
            val video = item.video
            ImageLoader.load(coverView, video.cover.feed ?: video.cover.detail, eyeCoverOptions)
            titleView.text = video.title
            metaView.text = video.author?.name?.takeIf(String::isNotBlank) ?: video.category
            metaView.isVisible = metaView.text.isNotBlank()
            durationView.isVisible = video.durationSeconds > 0
            if (durationView.isVisible) durationView.text = video.durationSeconds.toDurationText()
        }
    }
}
