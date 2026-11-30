package com.hash.home.ui.eye.adapter.item

import android.content.Context
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.RecyclerView
import com.chad.library.adapter4.BaseMultiItemAdapter.OnMultiItemAdapterListener
import com.hash.common.utils.image.ImageLoader
import com.hash.home.databinding.ItemEyeVideoSmallBinding
import com.hash.home.ui.eye.model.EyeFeedItem

/** 紧凑横向小视频条目，对应 `videoSmallCard`。 */
class EyeVideoSmallItem(private val flatRow: Boolean = false) :
    OnMultiItemAdapterListener<EyeFeedItem, EyeVideoSmallItem.Holder> {

    override fun onCreate(context: Context, parent: ViewGroup, viewType: Int) = Holder(
        ItemEyeVideoSmallBinding.inflate(LayoutInflater.from(context), parent, false),
        flatRow,
    )

    override fun onBind(holder: Holder, position: Int, item: EyeFeedItem?) {
        (item as? EyeFeedItem.VideoSmall)?.let(holder::bind)
    }

    class Holder(
        private val binding: ItemEyeVideoSmallBinding,
        private val flatRow: Boolean,
    ) : RecyclerView.ViewHolder(binding.root) {
        init {
            if (flatRow) {
                binding.root.updatePadding(left = 0, right = 0)
                val ripple = TypedValue()
                if (binding.root.context.theme.resolveAttribute(android.R.attr.selectableItemBackground, ripple, true)) {
                    binding.root.setBackgroundResource(ripple.resourceId)
                } else {
                    binding.root.background = null
                }
            }
        }

        fun bind(item: EyeFeedItem.VideoSmall) = with(binding) {
            val coverOptions = if (flatRow) eyeDetailCoverOptions else eyeCoverOptions
            ImageLoader.load(coverView, item.video.cover.feed ?: item.video.cover.detail, coverOptions)
            titleView.text = item.video.title
            metaView.text = item.video.metaText(item.video.author?.name.takeIf { flatRow })
            durationView.text = item.video.durationSeconds.toDurationText()
        }
    }
}
