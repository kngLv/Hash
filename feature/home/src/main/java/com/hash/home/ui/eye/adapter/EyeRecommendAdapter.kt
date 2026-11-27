package com.hash.home.ui.eye.adapter

import com.chad.library.adapter4.BaseMultiItemAdapter
import com.hash.home.ui.eye.adapter.item.EyeEditorCollectionItem
import com.hash.home.ui.eye.adapter.item.EyeFollowVideoItem
import com.hash.home.ui.eye.adapter.item.EyeSectionFooterItem
import com.hash.home.ui.eye.adapter.item.EyeSectionHeaderItem
import com.hash.home.ui.eye.adapter.item.EyeVideoSmallItem
import com.hash.home.ui.eye.model.EyeFeedItem

/** 仅负责注册开眼推荐流的 item 类型与分发 ViewType。 */
class EyeRecommendAdapter : BaseMultiItemAdapter<EyeFeedItem>() {

    init {
        addItemType(EyeItemViewType.EDITOR_COLLECTION, EyeEditorCollectionItem())
            .addItemType(EyeItemViewType.SECTION_HEADER, EyeSectionHeaderItem())
            .addItemType(EyeItemViewType.FOLLOW_VIDEO, EyeFollowVideoItem())
            .addItemType(EyeItemViewType.VIDEO_SMALL, EyeVideoSmallItem())
            .addItemType(EyeItemViewType.SECTION_FOOTER, EyeSectionFooterItem())
            .onItemViewType { position, list -> itemTypeOf(list[position]) }
    }

    private fun itemTypeOf(item: EyeFeedItem): Int = when (item) {
        is EyeFeedItem.EditorCollection -> EyeItemViewType.EDITOR_COLLECTION
        is EyeFeedItem.SectionHeader -> EyeItemViewType.SECTION_HEADER
        is EyeFeedItem.FollowVideo -> EyeItemViewType.FOLLOW_VIDEO
        is EyeFeedItem.VideoSmall -> EyeItemViewType.VIDEO_SMALL
        is EyeFeedItem.SectionFooter -> EyeItemViewType.SECTION_FOOTER
    }
}

/** 推荐流 5 种顶层条目的 ViewType。 */
internal object EyeItemViewType {
    const val EDITOR_COLLECTION = 0
    const val SECTION_HEADER = 1
    const val FOLLOW_VIDEO = 2
    const val VIDEO_SMALL = 3
    const val SECTION_FOOTER = 4
}
