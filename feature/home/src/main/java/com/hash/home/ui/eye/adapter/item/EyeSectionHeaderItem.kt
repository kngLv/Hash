package com.hash.home.ui.eye.adapter.item

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.chad.library.adapter4.BaseMultiItemAdapter.OnMultiItemAdapterListener
import com.hash.home.databinding.ItemEyeSectionHeaderBinding
import com.hash.home.ui.eye.model.EyeFeedItem

/** 分区标题条目，对应 `textCard/header5`。 */
class EyeSectionHeaderItem : OnMultiItemAdapterListener<EyeFeedItem, EyeSectionHeaderItem.Holder> {

    override fun onCreate(context: Context, parent: ViewGroup, viewType: Int) = Holder(
        ItemEyeSectionHeaderBinding.inflate(LayoutInflater.from(context), parent, false),
    )

    override fun onBind(holder: Holder, position: Int, item: EyeFeedItem?) {
        (item as? EyeFeedItem.SectionHeader)?.let(holder::bind)
    }

    class Holder(
        private val binding: ItemEyeSectionHeaderBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: EyeFeedItem.SectionHeader) = with(binding) {
            titleView.text = item.text
            actionIcon.visibility = item.actionUrl.isNullOrBlank().not().toVisibility()
        }
    }
}
