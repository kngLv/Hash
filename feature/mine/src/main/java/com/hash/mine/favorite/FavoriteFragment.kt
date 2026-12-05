package com.hash.mine.favorite

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.hash.common.base.fragment.BaseBindingFragment
import com.hash.common.ui.helper.ViewPager2Helper
import com.hash.common.ui.indicator.IndicatorNavAdapter
import com.hash.mine.R
import com.hash.mine.databinding.FragmentFavoriteBinding
import net.lucode.hackware.magicindicator.buildins.commonnavigator.CommonNavigator

/** 个人中心收藏入口，内部按内容来源拆分为新闻和开眼两个 Fragment。 */
class FavoriteFragment : BaseBindingFragment<FragmentFavoriteBinding>() {
    override fun layoutId(): Int = R.layout.fragment_favorite

    override fun initView() {
        val tabs = listOf("新闻", "开眼")
        binding.favoriteIndicator.navigator = CommonNavigator(requireContext()).apply {
            isAdjustMode = false
            adapter = IndicatorNavAdapter(tabs, textSize = 16f) { binding.favoritePager.currentItem = it }
        }
        binding.favoritePager.adapter = object : FragmentStateAdapter(childFragmentManager, lifecycle) {
            override fun getItemCount() = tabs.size
            override fun createFragment(position: Int): Fragment = FavoriteListFragment.newInstance(position)
        }
        ViewPager2Helper.bind(binding.favoriteIndicator, binding.favoritePager)
    }
}
