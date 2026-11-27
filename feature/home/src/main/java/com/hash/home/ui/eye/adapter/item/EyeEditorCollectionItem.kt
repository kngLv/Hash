package com.hash.home.ui.eye.adapter.item

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.chad.library.adapter4.BaseMultiItemAdapter.OnMultiItemAdapterListener
import com.chad.library.adapter4.BaseQuickAdapter
import com.hash.common.utils.image.ImageLoader
import com.hash.home.databinding.ItemEyeEditorCollectionBinding
import com.hash.home.databinding.ItemEyeEditorVideoBinding
import com.hash.home.ui.eye.model.EyeFeedItem

/** 编辑精选集合条目，对应 `squareCardCollection`，内部横向展示关注视频。 */
class EyeEditorCollectionItem :
    OnMultiItemAdapterListener<EyeFeedItem, EyeEditorCollectionItem.Holder> {

    override fun onCreate(context: Context, parent: ViewGroup, viewType: Int) = Holder(
        ItemEyeEditorCollectionBinding.inflate(LayoutInflater.from(context), parent, false),
    )

    override fun onBind(holder: Holder, position: Int, item: EyeFeedItem?) {
        (item as? EyeFeedItem.EditorCollection)?.let(holder::bind)
    }

    class Holder(
        private val binding: ItemEyeEditorCollectionBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        private val videoAdapter = EditorVideoAdapter()

        init {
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
    BaseQuickAdapter<EyeFeedItem.FollowVideo, EditorVideoAdapter.Holder>() {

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
            metaView.text = item.video.metaText(item.publisher.title)
            durationView.text = item.video.durationSeconds.toDurationText()
        }
    }
}
