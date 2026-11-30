package com.hash.home.ui.eye.adapter.item

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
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
            binding.videoRecycler.layoutManager = EditorVideoLayoutManager(binding.root.context)
            binding.videoRecycler.adapter = videoAdapter
        }

        fun bind(item: EyeFeedItem.EditorCollection) = with(binding) {
            headingRow.isVisible = item.title.isNotBlank() || !item.subtitle.isNullOrBlank()
            titleView.text = item.title
            subtitleView.text = item.subtitle
            subtitleView.isVisible = !item.subtitle.isNullOrBlank()
            videoAdapter.submitList(item.videos)
        }
    }
}

/** 单条封面铺满内容宽度，多条时露出下一张封面。 */
private class EditorVideoLayoutManager(context: Context) : LinearLayoutManager(context, HORIZONTAL, false) {
    private val gap = 10f.dp2px()
    private val peek = 24f.dp2px()

    override fun measureChildWithMargins(child: View, widthUsed: Int, heightUsed: Int) {
        val params = child.layoutParams as RecyclerView.LayoutParams
        val contentWidth = width - paddingLeft - paddingRight
        params.width = if (itemCount > 1 && contentWidth > 0) {
            (contentWidth - gap - peek).coerceAtLeast(1)
        } else {
            ViewGroup.LayoutParams.MATCH_PARENT
        }
        params.marginEnd = if (getPosition(child) in 0 until itemCount - 1) gap else 0
        params.resolveLayoutDirection(layoutDirection)
        super.measureChildWithMargins(child, widthUsed, heightUsed)
    }
}

/** 编辑精选集合中的横向视频。 */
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
        item?.let(holder::bind)
    }

    class Holder(
        private val binding: ItemEyeEditorVideoBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: EyeFeedItem.FollowVideo) = with(binding) {
            ImageLoader.load(coverView, item.video.cover.feed ?: item.video.cover.detail, eyeCoverOptions)
            titleView.text = item.video.title
            metaView.text = item.byline
            metaView.isVisible = !metaView.text.isNullOrBlank()
            durationView.text = item.video.durationSeconds.toDurationText()
            durationView.isVisible = item.video.durationSeconds > 0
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
    }
}
