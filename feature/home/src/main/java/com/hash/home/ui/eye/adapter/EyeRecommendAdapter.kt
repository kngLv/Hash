package com.hash.home.ui.eye.adapter

import android.content.Context
import android.view.ViewGroup
import androidx.recyclerview.widget.AsyncDifferConfig
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.chad.library.adapter4.BaseMultiItemAdapter.OnMultiItemAdapterListener
import com.chad.library.adapter4.BaseQuickAdapter
import com.hash.home.ui.eye.adapter.item.EyeEditorCollectionItem
import com.hash.home.ui.eye.adapter.item.EyeFollowVideoItem
import com.hash.home.ui.eye.adapter.item.EyeSectionFooterItem
import com.hash.home.ui.eye.adapter.item.EyeSectionHeaderItem
import com.hash.home.ui.eye.adapter.item.EyeVideoSmallItem
import com.hash.home.ui.eye.model.EyeFeedItem
import com.hash.home.ui.eye.model.EyeVideo

/** 开眼推荐流的多类型 Adapter。使用 Diff 仅刷新实际变化的条目。 */
class EyeRecommendAdapter(
    flatVideoRows: Boolean = false,
    onEditorVideoClick: (EyeVideo) -> Unit = {},
) :
    BaseQuickAdapter<EyeFeedItem, RecyclerView.ViewHolder>(config = ASYNC_DIFF_CONFIG) {

    private val editorCollectionItem = EyeEditorCollectionItem(onEditorVideoClick)
    private val sectionHeaderItem = EyeSectionHeaderItem()
    private val followVideoItem = EyeFollowVideoItem()
    private val videoSmallItem = EyeVideoSmallItem(flatVideoRows)
    private val sectionFooterItem = EyeSectionFooterItem()

    override fun onCreateViewHolder(
        context: Context,
        parent: ViewGroup,
        viewType: Int,
    ): RecyclerView.ViewHolder = listenerFor(viewType).onCreate(context, parent, viewType)

    override fun onBindViewHolder(
        holder: RecyclerView.ViewHolder,
        position: Int,
        item: EyeFeedItem?,
    ) {
        listenerFor(getItemViewType(position, items)).onBind(holder, position, item)
    }

    override fun getItemViewType(position: Int, list: List<EyeFeedItem>): Int = itemTypeOf(list[position])

    /**
     * AdapterHelper 的多类型接口包含 ViewHolder 泛型，在此处统一做类型擦除，
     * 其他代码保持各自 Holder 的具体类型。
     */
    @Suppress("UNCHECKED_CAST")
    private fun listenerFor(viewType: Int): OnMultiItemAdapterListener<EyeFeedItem, RecyclerView.ViewHolder> =
        when (viewType) {
            EyeItemViewType.EDITOR_COLLECTION -> editorCollectionItem
            EyeItemViewType.SECTION_HEADER -> sectionHeaderItem
            EyeItemViewType.FOLLOW_VIDEO -> followVideoItem
            EyeItemViewType.VIDEO_SMALL -> videoSmallItem
            EyeItemViewType.SECTION_FOOTER -> sectionFooterItem
            else -> error("未注册开眼列表 ViewType: $viewType")
        } as OnMultiItemAdapterListener<EyeFeedItem, RecyclerView.ViewHolder>

    private fun itemTypeOf(item: EyeFeedItem): Int = when (item) {
        is EyeFeedItem.EditorCollection -> EyeItemViewType.EDITOR_COLLECTION
        is EyeFeedItem.SectionHeader -> EyeItemViewType.SECTION_HEADER
        is EyeFeedItem.FollowVideo -> EyeItemViewType.FOLLOW_VIDEO
        is EyeFeedItem.VideoSmall -> EyeItemViewType.VIDEO_SMALL
        is EyeFeedItem.SectionFooter -> EyeItemViewType.SECTION_FOOTER
    }

    private companion object {
        val ASYNC_DIFF_CONFIG = AsyncDifferConfig.Builder(EYE_FEED_DIFF_CALLBACK).build()
    }
}

/** 仅将同一展示类型且具备稳定业务标识的卡片视为同一项。 */
private val EYE_FEED_DIFF_CALLBACK = object : DiffUtil.ItemCallback<EyeFeedItem>() {
    override fun areItemsTheSame(oldItem: EyeFeedItem, newItem: EyeFeedItem): Boolean {
        if (oldItem::class != newItem::class) return false
        return oldItem.diffKey() == newItem.diffKey()
    }

    override fun areContentsTheSame(oldItem: EyeFeedItem, newItem: EyeFeedItem): Boolean = oldItem == newItem
}

private fun EyeFeedItem.diffKey(): String = when (this) {
    is EyeFeedItem.EditorCollection -> "editor:${actionUrl ?: title}"
    is EyeFeedItem.SectionHeader -> "header:${actionUrl ?: text}"
    is EyeFeedItem.FollowVideo -> "follow:${video.id}"
    is EyeFeedItem.VideoSmall -> "small:${video.id}"
    is EyeFeedItem.SectionFooter -> "footer:${actionUrl ?: text}"
}

/** 推荐流 5 种顶层条目的 ViewType。 */
internal object EyeItemViewType {
    /** squareCardCollection（编辑精选） */
    const val EDITOR_COLLECTION = 0

    /** textCard/header5（分区标题） */
    const val SECTION_HEADER = 1

    /** followCard（关注视频） */
    const val FOLLOW_VIDEO = 2

    /** videoSmallCard（小视频） */
    const val VIDEO_SMALL = 3

    /** textCard/footer2（分区底部） */
    const val SECTION_FOOTER = 4
}
