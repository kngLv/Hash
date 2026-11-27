package com.hash.home.ui.eye.adapter.item

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.chad.library.adapter4.BaseMultiItemAdapter.OnMultiItemAdapterListener
import com.hash.home.databinding.ItemEyeSectionFooterBinding
import com.hash.home.ui.eye.model.EyeFeedItem

/** 分区底部入口，对应 `textCard/footer2`。 */
class EyeSectionFooterItem : OnMultiItemAdapterListener<EyeFeedItem, EyeSectionFooterItem.Holder> {

    override fun onCreate(context: Context, parent: ViewGroup, viewType: Int) = Holder(
        ItemEyeSectionFooterBinding.inflate(LayoutInflater.from(context), parent, false),
    )

    override fun onBind(holder: Holder, position: Int, item: EyeFeedItem?) {
        (item as? EyeFeedItem.SectionFooter)?.let(holder::bind)
    }

    class Holder(
        private val binding: ItemEyeSectionFooterBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: EyeFeedItem.SectionFooter) = with(binding) {
            titleView.text = item.text
            actionIcon.visibility = item.actionUrl.isNullOrBlank().not().toVisibility()
        }
    }
}
