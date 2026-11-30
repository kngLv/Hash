package com.hash.home.ui.eye.adapter.item

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.AsyncDifferConfig
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.chad.library.adapter4.BaseMultiItemAdapter.OnMultiItemAdapterListener
import com.chad.library.adapter4.BaseQuickAdapter
import com.hash.common.ext.dp2px
import com.hash.common.ext.showToast
import com.hash.common.utils.image.ImageLoader
import com.hash.home.databinding.ItemEyeEditorCollectionBinding
import com.hash.home.databinding.ItemEyeEditorVideoBinding
import com.hash.home.ui.eye.model.EyeFeedItem
import com.hash.home.ui.eye.model.EyeVideo

/** 编辑精选集合条目，对应 `squareCardCollection`，内部横向展示关注视频。 */
class EyeEditorCollectionItem(
    private val onVideoClick: (EyeVideo) -> Unit,
) :
    OnMultiItemAdapterListener<EyeFeedItem, EyeEditorCollectionItem.Holder> {

    override fun onCreate(context: Context, parent: ViewGroup, viewType: Int) = Holder(
        ItemEyeEditorCollectionBinding.inflate(LayoutInflater.from(context), parent, false),
        onVideoClick,
    )

    override fun onBind(holder: Holder, position: Int, item: EyeFeedItem?) {
        (item as? EyeFeedItem.EditorCollection)?.let(holder::bind)
    }

    class Holder(
        private val binding: ItemEyeEditorCollectionBinding,
        onVideoClick: (EyeVideo) -> Unit,
    ) : RecyclerView.ViewHolder(binding.root) {
        private val videoAdapter = EditorVideoAdapter()

        init {
            videoAdapter.setOnItemClickListener { adapter, _, position ->
                adapter.getItemOrNull(position)?.video?.let(onVideoClick)
            }
            binding.videoRecycler.layoutManager =
                LinearLayoutManager(binding.root.context, LinearLayoutManager.HORIZONTAL, false)
            binding.videoRecycler.adapter = videoAdapter
        }

        fun bind(item: EyeFeedItem.EditorCollection) = with(binding) {
            titleView.text = item.title
            subtitleView.text = item.subtitle
            subtitleView.visibility = item.subtitle.isNullOrBlank().not().toVisibility()
            rightTextView.text = item.rightText
            rightTextView.visibility = item.rightText.isNullOrBlank().not().toVisibility()
            actionIcon.visibility = item.actionUrl.isNullOrBlank().not().toVisibility()
            videoAdapter.submitList(item.videos)
        }
    }
}

/** 编辑精选集合内部的一条横向视频卡片。 */
private class EditorVideoAdapter :
    BaseQuickAdapter<EyeFeedItem.FollowVideo, EditorVideoAdapter.Holder>(config = ASYNC_DIFF_CONFIG) {

    init {
        setOnItemLongClickListener { _, _, _ ->
            "开眼卡片：squareCardCollection 内 followCard（编辑精选视频）".showToast()
            true
        }
    }

    override fun onCreateViewHolder(context: Context, parent: ViewGroup, viewType: Int) = Holder(
        ItemEyeEditorVideoBinding.inflate(LayoutInflater.from(context), parent, false),
    )

    override fun onBindViewHolder(holder: Holder, position: Int, item: EyeFeedItem.FollowVideo?) {
        item?.let { holder.bind(it, isSingleItem = items.size == 1) }
    }

    override fun onCurrentListChanged(
        previousList: List<EyeFeedItem.FollowVideo>,
        currentList: List<EyeFeedItem.FollowVideo>,
    ) {
        super.onCurrentListChanged(previousList, currentList)
        // 第一项的数据未变时，Diff 不会重新绑定；列表由单条与多条之间切换时需刷新它的宽度。
        if ((previousList.size == 1) != (currentList.size == 1) && currentList.isNotEmpty()) {
            notifyItemChanged(0)
        }
    }

    class Holder(
        private val binding: ItemEyeEditorVideoBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: EyeFeedItem.FollowVideo, isSingleItem: Boolean) = with(binding) {
            updateCardWidth(isSingleItem)
            ImageLoader.load(coverView, item.video.cover.feed ?: item.video.cover.detail, eyeCoverOptions)
            titleView.text = item.video.title
            metaView.text = item.video.metaText(item.publisher.title)
            durationView.text = item.video.durationSeconds.toDurationText()
        }

        /** 单条视频占满横向列表；多条视频保留固定宽度以便横向浏览。 */
        private fun updateCardWidth(isSingleItem: Boolean) {
            val params = binding.root.layoutParams as ViewGroup.MarginLayoutParams
            val targetWidth = if (isSingleItem) {
                ViewGroup.LayoutParams.MATCH_PARENT
            } else {
                EDITOR_CARD_WIDTH_DP.dp2px()
            }
            val targetEndMargin = if (isSingleItem) 0 else EDITOR_CARD_END_MARGIN_DP.dp2px()
            if (params.width == targetWidth && params.marginEnd == targetEndMargin) return

            params.width = targetWidth
            params.marginEnd = targetEndMargin
            binding.root.layoutParams = params
        }
    }

    private companion object {
        val ASYNC_DIFF_CONFIG = AsyncDifferConfig.Builder(
            object : DiffUtil.ItemCallback<EyeFeedItem.FollowVideo>() {
                override fun areItemsTheSame(
                    oldItem: EyeFeedItem.FollowVideo,
                    newItem: EyeFeedItem.FollowVideo,
                ): Boolean = oldItem.video.id == newItem.video.id

                override fun areContentsTheSame(
                    oldItem: EyeFeedItem.FollowVideo,
                    newItem: EyeFeedItem.FollowVideo,
                ): Boolean = oldItem == newItem
            },
        ).build()

        private const val EDITOR_CARD_WIDTH_DP = 288f
        private const val EDITOR_CARD_END_MARGIN_DP = 10f
    }
}
