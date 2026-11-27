package com.hash.home.ui.eye.adapter.item

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.chad.library.adapter4.BaseMultiItemAdapter.OnMultiItemAdapterListener
import com.hash.common.utils.image.ImageLoader
import com.hash.home.databinding.ItemEyeVideoSmallBinding
import com.hash.home.ui.eye.model.EyeFeedItem

/** 紧凑横向小视频条目，对应 `videoSmallCard`。 */
class EyeVideoSmallItem : OnMultiItemAdapterListener<EyeFeedItem, EyeVideoSmallItem.Holder> {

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
            ImageLoader.load(coverView, item.video.cover.feed ?: item.video.cover.detail, eyeCoverOptions)
            titleView.text = item.video.title
            metaView.text = item.video.metaText()
            durationView.text = item.video.durationSeconds.toDurationText()
        }
    }
}
